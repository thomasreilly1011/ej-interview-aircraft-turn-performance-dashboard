package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl;

import java.time.Duration;
import java.time.LocalDate;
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
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnOperation;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnEventRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.InvalidDateRangeException;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType;

import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.STARTED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_DEPARTURE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_UNLOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.DEPARTURE_PREPARATION;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.SECONDS_PER_MINUTE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.INCOMPLETE_TURN_SKIPPED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.UNKNOWN_AIRPORT_TURN_SKIPPED;

@Slf4j
@Component
@RequiredArgsConstructor
public class FindEvaluatedTurnsCommand implements Command<DateRangeParam, List<EvaluatedTurn>> {

    private static final Set<EventType> OPERATION_TYPES = EnumSet.range(AIRCRAFT_UNLOADING, DEPARTURE_PREPARATION);
    private static final Comparator<TurnEventEntity> LIFECYCLE_ORDER =
            Comparator.comparing(TurnEventEntity::getEventDateTime).thenComparing(TurnEventEntity::getEventType);
    private static final Comparator<EvaluatedTurn> ARRIVAL_ORDER =
            Comparator.comparing(evaluatedTurn -> evaluatedTurn.getTurn().getArrivalDateTime());

    private final TurnEventRepository turnEventRepository;
    private final AirportSlaRepository airportSlaRepository;

    @Override
    public List<EvaluatedTurn> execute(final DateRangeParam dateRange) {
        requireChronological(dateRange);
        final Map<String, Integer> slaTargets = slaTargetsByAirport();
        return reconstructTurns(turnEventRepository.findAll()).stream()
                .filter(turn -> arrivesWithin(turn, dateRange))
                .filter(turn -> hasSlaTarget(turn, slaTargets))
                .map(turn -> evaluateAgainstSla(turn, slaTargets.get(turn.getAirportCode())))
                .sorted(ARRIVAL_ORDER)
                .toList();
    }

    private void requireChronological(final DateRangeParam dateRange) {
        if (dateRange.getFrom().isAfter(dateRange.getTo())) {
            throw new InvalidDateRangeException(dateRange.getFrom(), dateRange.getTo());
        }
    }

    private Map<String, Integer> slaTargetsByAirport() {
        return airportSlaRepository.findAll().stream()
                .collect(Collectors.toMap(AirportSlaEntity::getAirportCode, AirportSlaEntity::getTargetTurnMinutes));
    }

    private List<Turn> reconstructTurns(final List<TurnEventEntity> turnEvents) {
        return groupByAirportAndFlight(turnEvents).stream()
                .flatMap(this::splitAtArrivals)
                .map(this::assembleTurn)
                .flatMap(Optional::stream)
                .toList();
    }

    private Collection<List<TurnEventEntity>> groupByAirportAndFlight(final List<TurnEventEntity> turnEvents) {
        return turnEvents.stream()
                .sorted(LIFECYCLE_ORDER)
                .collect(Collectors.groupingBy(event -> List.of(event.getAirportCode(), event.getFlightNumber()),
                        LinkedHashMap::new, Collectors.toList()))
                .values();
    }

    private Stream<List<TurnEventEntity>> splitAtArrivals(final List<TurnEventEntity> flightEvents) {
        final List<List<TurnEventEntity>> turns = new ArrayList<>();
        flightEvents.forEach(event -> currentTurn(turns, event).add(event));
        return turns.stream();
    }

    private List<TurnEventEntity> currentTurn(final List<List<TurnEventEntity>> turns, final TurnEventEntity event) {
        if (turns.isEmpty() || event.getEventType() == AIRCRAFT_ARRIVAL) {
            turns.add(new ArrayList<>());
        }
        return turns.getLast();
    }

    private Optional<Turn> assembleTurn(final List<TurnEventEntity> turnEvents) {
        final Optional<LocalDateTime> arrival = timeOf(turnEvents, AIRCRAFT_ARRIVAL, COMPLETED);
        final Optional<LocalDateTime> departure = timeOf(turnEvents, AIRCRAFT_DEPARTURE, COMPLETED);
        if (arrival.isEmpty() || departure.isEmpty()) {
            return skipIncomplete(turnEvents.getFirst());
        }
        return Optional.of(toTurn(turnEvents, arrival.get(), departure.get()));
    }

    private Optional<LocalDateTime> timeOf(final List<TurnEventEntity> turnEvents, final EventType type, final EventState state) {
        return turnEvents.stream()
                .filter(event -> event.getEventType() == type && event.getState() == state)
                .map(TurnEventEntity::getEventDateTime)
                .findFirst();
    }

    private Optional<Turn> skipIncomplete(final TurnEventEntity firstEvent) {
        log.warn(INCOMPLETE_TURN_SKIPPED, firstEvent.getFlightNumber(), firstEvent.getAirportCode(), firstEvent.getEventDateTime());
        return Optional.empty();
    }

    private Turn toTurn(final List<TurnEventEntity> turnEvents, final LocalDateTime arrival, final LocalDateTime departure) {
        final TurnEventEntity firstEvent = turnEvents.getFirst();
        return Turn.builder()
                .airportCode(firstEvent.getAirportCode())
                .flightNumber(firstEvent.getFlightNumber())
                .arrivalDateTime(arrival)
                .departureDateTime(departure)
                .operations(operationsOf(turnEvents))
                .build();
    }

    private List<TurnOperation> operationsOf(final List<TurnEventEntity> turnEvents) {
        return OPERATION_TYPES.stream()
                .map(type -> operationOf(turnEvents, type))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<TurnOperation> operationOf(final List<TurnEventEntity> turnEvents, final EventType type) {
        final Optional<LocalDateTime> started = timeOf(turnEvents, type, STARTED);
        final Optional<LocalDateTime> completed = timeOf(turnEvents, type, COMPLETED);
        return started.flatMap(start -> completed.map(end -> toOperation(type, start, end)));
    }

    private TurnOperation toOperation(final EventType type, final LocalDateTime start, final LocalDateTime end) {
        return TurnOperation.builder()
                .eventType(type)
                .startedAt(start)
                .completedAt(end)
                .durationMinutes(minutesBetween(start, end))
                .build();
    }

    private boolean arrivesWithin(final Turn turn, final DateRangeParam dateRange) {
        final LocalDate arrivalDate = turn.getArrivalDateTime().toLocalDate();
        return !arrivalDate.isBefore(dateRange.getFrom()) && !arrivalDate.isAfter(dateRange.getTo());
    }

    private boolean hasSlaTarget(final Turn turn, final Map<String, Integer> slaTargets) {
        final boolean known = slaTargets.containsKey(turn.getAirportCode());
        if (!known) {
            log.warn(UNKNOWN_AIRPORT_TURN_SKIPPED, turn.getFlightNumber(), turn.getAirportCode());
        }
        return known;
    }

    private EvaluatedTurn evaluateAgainstSla(final Turn turn, final int slaTargetMinutes) {
        final double totalTurnMinutes = minutesBetween(turn.getArrivalDateTime(), turn.getDepartureDateTime());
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
