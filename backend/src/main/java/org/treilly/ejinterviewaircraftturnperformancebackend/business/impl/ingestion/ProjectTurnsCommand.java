package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.ingestion;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.FlightWindow;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnOperation;
import org.treilly.ejinterviewaircraftturnperformancebackend.config.props.ProjectionProperties;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.TurnEntityMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.AirportSlaService;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventService;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnService;

import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.STARTED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_DEPARTURE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_UNLOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.DEPARTURE_PREPARATION;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.SECONDS_PER_MINUTE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.UNATTRIBUTED_EVENTS_DROPPED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.UNKNOWN_AIRPORT_FLIGHT_SKIPPED;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectTurnsCommand implements Command<List<TurnEventEntity>, Integer> {

    private static final Set<EventType> OPERATION_TYPES = EnumSet.range(AIRCRAFT_UNLOADING, DEPARTURE_PREPARATION);
    private static final Comparator<TurnEventEntity> LIFECYCLE_ORDER =
            Comparator.comparing(TurnEventEntity::getEventDateTime).thenComparing(TurnEventEntity::getEventType);

    private final ProjectionProperties projectionProperties;
    private final AirportSlaService airportSlaService;
    private final TurnEventService turnEventService;
    private final TurnService turnService;
    private final TurnEntityMapper turnEntityMapper;

    @Override
    public Integer execute(final List<TurnEventEntity> newEvents) {
        final Map<String, Integer> slaTargets = slaTargetsByAirport();
        return groupByAirportAndFlight(newEvents).stream()
                .filter(flightEvents -> hasSlaTarget(flightEvents.getFirst(), slaTargets))
                .map(this::windowAround)
                .mapToInt(window -> reprojectFlight(window, slaTargets.get(window.getAirportCode())))
                .sum();
    }

    private Map<String, Integer> slaTargetsByAirport() {
        return airportSlaService.findAll().stream()
                .collect(Collectors.toMap(AirportSlaEntity::getAirportCode, AirportSlaEntity::getTargetTurnMinutes));
    }

    private Collection<List<TurnEventEntity>> groupByAirportAndFlight(final List<TurnEventEntity> turnEvents) {
        return turnEvents.stream()
                .collect(Collectors.groupingBy(event -> List.of(event.getAirportCode(), event.getFlightNumber()),
                        LinkedHashMap::new, Collectors.toList()))
                .values();
    }

    private boolean hasSlaTarget(final TurnEventEntity flightEvent, final Map<String, Integer> slaTargets) {
        final boolean known = slaTargets.containsKey(flightEvent.getAirportCode());
        if (!known) {
            log.warn(UNKNOWN_AIRPORT_FLIGHT_SKIPPED, flightEvent.getFlightNumber(), flightEvent.getAirportCode());
        }
        return known;
    }

    private FlightWindow windowAround(final List<TurnEventEntity> flightEvents) {
        final LocalDateTime earliest = flightEvents.stream().map(TurnEventEntity::getEventDateTime).min(Comparator.naturalOrder()).orElseThrow();
        final LocalDateTime latest = flightEvents.stream().map(TurnEventEntity::getEventDateTime).max(Comparator.naturalOrder()).orElseThrow();
        return FlightWindow.builder()
                .airportCode(flightEvents.getFirst().getAirportCode())
                .flightNumber(flightEvents.getFirst().getFlightNumber())
                .loadFrom(earliest.minus(projectionProperties.getLookback()))
                .loadTo(latest.plus(projectionProperties.getLookahead()))
                .replaceTo(latest)
                .build();
    }

    private int reprojectFlight(final FlightWindow window, final int slaTargetMinutes) {
        final List<TurnEntity> turns = reconstructTurns(loadEventsWithin(window)).stream()
                .filter(turn -> arrivesWithinReplacementRange(turn, window))
                .map(turn -> toTurnEntity(turn, slaTargetMinutes))
                .toList();
        turnService.replaceFlightTurnsArrivingBetween(window.getAirportCode(), window.getFlightNumber(),
                window.getLoadFrom(), window.getReplaceTo(), turns);
        return turns.size();
    }

    private List<TurnEventEntity> loadEventsWithin(final FlightWindow window) {
        return turnEventService.findFlightEventsBetween(window.getAirportCode(), window.getFlightNumber(),
                window.getLoadFrom(), window.getLoadTo());
    }

    private List<Turn> reconstructTurns(final List<TurnEventEntity> flightEvents) {
        return splitIntoTurnGroups(flightEvents.stream().sorted(LIFECYCLE_ORDER).toList()).stream()
                .map(this::assembleTurn)
                .flatMap(Optional::stream)
                .toList();
    }

    private List<List<TurnEventEntity>> splitIntoTurnGroups(final List<TurnEventEntity> orderedEvents) {
        final List<List<TurnEventEntity>> groups = new ArrayList<>();
        orderedEvents.forEach(event -> groupFor(groups, event).add(event));
        return groups;
    }

    private List<TurnEventEntity> groupFor(final List<List<TurnEventEntity>> groups, final TurnEventEntity event) {
        if (groups.isEmpty() || event.getEventType() == AIRCRAFT_ARRIVAL || endsWithDeparture(groups.getLast())) {
            groups.add(new ArrayList<>());
        }
        return groups.getLast();
    }

    private boolean endsWithDeparture(final List<TurnEventEntity> group) {
        return group.getLast().getEventType() == AIRCRAFT_DEPARTURE;
    }

    private Optional<Turn> assembleTurn(final List<TurnEventEntity> group) {
        final TurnEventEntity firstEvent = group.getFirst();
        if (firstEvent.getEventType() != AIRCRAFT_ARRIVAL) {
            return dropUnattributed(group);
        }
        return Optional.of(Turn.builder()
                .airportCode(firstEvent.getAirportCode())
                .flightNumber(firstEvent.getFlightNumber())
                .arrivalDateTime(firstEvent.getEventDateTime())
                .departureDateTime(timeOf(group, AIRCRAFT_DEPARTURE, COMPLETED).orElse(null))
                .operations(operationsOf(group))
                .build());
    }

    private Optional<Turn> dropUnattributed(final List<TurnEventEntity> group) {
        final TurnEventEntity firstEvent = group.getFirst();
        log.debug(UNATTRIBUTED_EVENTS_DROPPED, group.size(), firstEvent.getFlightNumber(), firstEvent.getAirportCode());
        return Optional.empty();
    }

    private Optional<LocalDateTime> timeOf(final List<TurnEventEntity> group, final EventType type, final EventState state) {
        return group.stream()
                .filter(event -> event.getEventType() == type && event.getState() == state)
                .map(TurnEventEntity::getEventDateTime)
                .findFirst();
    }

    private List<TurnOperation> operationsOf(final List<TurnEventEntity> group) {
        return OPERATION_TYPES.stream()
                .map(type -> operationOf(group, type))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<TurnOperation> operationOf(final List<TurnEventEntity> group, final EventType type) {
        final Optional<LocalDateTime> started = timeOf(group, type, STARTED);
        final Optional<LocalDateTime> completed = timeOf(group, type, COMPLETED);
        return started.flatMap(start -> completed.map(end -> TurnOperation.builder()
                .eventType(type)
                .startedAt(start)
                .completedAt(end)
                .durationMinutes(minutesBetween(start, end))
                .build()));
    }

    private boolean arrivesWithinReplacementRange(final Turn turn, final FlightWindow window) {
        return !turn.getArrivalDateTime().isBefore(window.getLoadFrom()) && !turn.getArrivalDateTime().isAfter(window.getReplaceTo());
    }

    private TurnEntity toTurnEntity(final Turn turn, final int slaTargetMinutes) {
        return turn.getDepartureDateTime() == null
                ? turnEntityMapper.toInProgressEntity(turn, slaTargetMinutes)
                : turnEntityMapper.toCompletedEntity(evaluateAgainstSla(turn, turn.getDepartureDateTime(), slaTargetMinutes));
    }

    private EvaluatedTurn evaluateAgainstSla(final Turn turn, final LocalDateTime departure, final int slaTargetMinutes) {
        final double totalTurnMinutes = minutesBetween(turn.getArrivalDateTime(), departure);
        return EvaluatedTurn.builder()
                .turn(turn)
                .totalTurnMinutes(totalTurnMinutes)
                .slaTargetMinutes(slaTargetMinutes)
                .metSla(totalTurnMinutes <= slaTargetMinutes)
                .build();
    }

    private double minutesBetween(final LocalDateTime start, final LocalDateTime end) {
        return Duration.between(start, end).toSeconds() / SECONDS_PER_MINUTE;
    }
}
