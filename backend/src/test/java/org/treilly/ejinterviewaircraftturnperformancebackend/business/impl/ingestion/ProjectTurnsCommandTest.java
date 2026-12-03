package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.ingestion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.config.props.ProjectionProperties;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.TurnEntityMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.AirportSlaService;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventService;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.IN_PROGRESS;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.STARTED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_DEPARTURE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_UNLOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.fullTurn;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.fullTurnRows;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.row;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.sla;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.turnRow;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ProjectTurnsCommandTest {

    @Mock
    private AirportSlaService airportSlaService;

    @Mock
    private TurnEventService turnEventService;

    @Mock
    private TurnService turnService;

    @Mock
    private TurnEntityMapper turnEntityMapper;

    private ProjectTurnsCommand command;

    @BeforeEach
    void createCommand() {
        command = new ProjectTurnsCommand(new ProjectionProperties(), airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute loads the flight's events from earliest minus lookback to latest plus lookahead and stores the completed turn")
    void projectsCompletedTurn() {
        final List<TurnEventEntity> batch = fullTurnRows("LGW", "EZY1", "2026-08-03");
        givenSlas();
        givenLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:40:00", shuffled(batch));
        stubCompletedMapping();

        assertThat(command.execute(batch)).isEqualTo(1);

        verify(airportSlaService).findAll();
        verifyLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:40:00");
        verify(turnEntityMapper).toCompletedEntity(evaluated(fullTurn("LGW", "EZY1", "2026-08-03"), 40.0, true));
        verifyReplaced("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-03T06:40:00", completedRow("LGW", "EZY1", "2026-08-03T06:00:00"));
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute completes a stored turn when a later batch brings only its departure, missing an SLA one minute over")
    void completesTurnFromLateDeparture() {
        final TurnEventEntity lateDeparture = row("d", "LGW", "EZY1", AIRCRAFT_DEPARTURE, EventState.COMPLETED, "2026-08-03T06:41:00");
        final List<TurnEventEntity> loaded = new ArrayList<>(fullTurnRows("LGW", "EZY1", "2026-08-03").subList(0, 9));
        loaded.add(lateDeparture);
        givenSlas();
        givenLoaded("LGW", "EZY1", "2026-08-02T06:41:00", "2026-08-04T06:41:00", loaded);
        stubCompletedMapping();

        assertThat(command.execute(List.of(lateDeparture))).isEqualTo(1);

        final Turn onTime = fullTurn("LGW", "EZY1", "2026-08-03");
        final Turn expected = Turn.builder()
                .airportCode(onTime.getAirportCode())
                .flightNumber(onTime.getFlightNumber())
                .arrivalDateTime(onTime.getArrivalDateTime())
                .departureDateTime(dateTime("2026-08-03T06:41:00"))
                .operations(onTime.getOperations())
                .build();
        verify(airportSlaService).findAll();
        verifyLoaded("LGW", "EZY1", "2026-08-02T06:41:00", "2026-08-04T06:41:00");
        verify(turnEntityMapper).toCompletedEntity(evaluated(expected, 41.0, false));
        verifyReplaced("LGW", "EZY1", "2026-08-02T06:41:00", "2026-08-03T06:41:00", completedRow("LGW", "EZY1", "2026-08-03T06:00:00"));
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute stores an arrived turn without a departure as in progress, omitting operations that have not completed")
    void projectsInProgressTurn() {
        final List<TurnEventEntity> batch = fullTurnRows("LGW", "EZY1", "2026-08-03").subList(0, 2);
        givenSlas();
        givenLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:02:00", batch);
        when(turnEntityMapper.toInProgressEntity(any(Turn.class), anyInt()))
                .thenAnswer(call -> turnRow("LGW", "EZY1", "2026-08-03T06:00:00", IN_PROGRESS));

        assertThat(command.execute(batch)).isEqualTo(1);

        final Turn expected = Turn.builder()
                .airportCode("LGW").flightNumber("EZY1").arrivalDateTime(dateTime("2026-08-03T06:00:00")).operations(List.of()).build();
        verify(airportSlaService).findAll();
        verifyLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:02:00");
        verify(turnEntityMapper).toInProgressEntity(expected, 40);
        verifyReplaced("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-03T06:02:00", turnRow("LGW", "EZY1", "2026-08-03T06:00:00", IN_PROGRESS));
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute closes a turn at its departure and drops later events that follow no arrival")
    void dropsEventsAfterDepartureWithoutArrival() {
        final List<TurnEventEntity> orphans = List.of(
                row("o1", "LGW", "EZY1", AIRCRAFT_UNLOADING, STARTED, "2026-08-03T07:00:00"),
                row("o2", "LGW", "EZY1", AIRCRAFT_DEPARTURE, EventState.COMPLETED, "2026-08-03T07:30:00"));
        final List<TurnEventEntity> loaded = new ArrayList<>(fullTurnRows("LGW", "EZY1", "2026-08-03"));
        loaded.addAll(orphans);
        givenSlas();
        givenLoaded("LGW", "EZY1", "2026-08-02T07:00:00", "2026-08-04T07:30:00", loaded);
        stubCompletedMapping();

        assertThat(command.execute(orphans)).isEqualTo(1);

        verify(airportSlaService).findAll();
        verifyLoaded("LGW", "EZY1", "2026-08-02T07:00:00", "2026-08-04T07:30:00");
        verify(turnEntityMapper).toCompletedEntity(evaluated(fullTurn("LGW", "EZY1", "2026-08-03"), 40.0, true));
        verifyReplaced("LGW", "EZY1", "2026-08-02T07:00:00", "2026-08-03T07:30:00", completedRow("LGW", "EZY1", "2026-08-03T06:00:00"));
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute replaces only turns arriving from the window start to the latest batch event, ignoring earlier tails and later arrivals")
    void limitsReplacementToArrivalsInRange() {
        final List<TurnEventEntity> batch = fullTurnRows("LGW", "EZY1", "2026-08-04");
        final List<TurnEventEntity> loaded = new ArrayList<>();
        loaded.add(row("tail", "LGW", "EZY1", AIRCRAFT_DEPARTURE, EventState.COMPLETED, "2026-08-03T06:20:00"));
        loaded.addAll(batch);
        loaded.add(row("next", "LGW", "EZY1", AIRCRAFT_ARRIVAL, EventState.COMPLETED, "2026-08-05T06:00:00"));
        givenSlas();
        givenLoaded("LGW", "EZY1", "2026-08-03T06:00:00", "2026-08-05T06:40:00", loaded);
        stubCompletedMapping();

        assertThat(command.execute(batch)).isEqualTo(1);

        verify(airportSlaService).findAll();
        verifyLoaded("LGW", "EZY1", "2026-08-03T06:00:00", "2026-08-05T06:40:00");
        verify(turnEntityMapper).toCompletedEntity(evaluated(fullTurn("LGW", "EZY1", "2026-08-04"), 40.0, true));
        verifyReplaced("LGW", "EZY1", "2026-08-03T06:00:00", "2026-08-04T06:40:00", completedRow("LGW", "EZY1", "2026-08-04T06:00:00"));
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute separates a flight number reused on consecutive days into one turn per arrival")
    void splitsReusedFlightNumber() {
        final List<TurnEventEntity> batch = new ArrayList<>(fullTurnRows("LGW", "EZY1", "2026-08-04"));
        batch.addAll(fullTurnRows("LGW", "EZY1", "2026-08-03"));
        givenSlas();
        givenLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-05T06:40:00", shuffled(batch));
        stubCompletedMapping();

        assertThat(command.execute(batch)).isEqualTo(2);

        verify(airportSlaService).findAll();
        verifyLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-05T06:40:00");
        verify(turnEntityMapper).toCompletedEntity(evaluated(fullTurn("LGW", "EZY1", "2026-08-03"), 40.0, true));
        verify(turnEntityMapper).toCompletedEntity(evaluated(fullTurn("LGW", "EZY1", "2026-08-04"), 40.0, true));
        verifyReplaced("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:40:00",
                completedRow("LGW", "EZY1", "2026-08-03T06:00:00"), completedRow("LGW", "EZY1", "2026-08-04T06:00:00"));
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute projects the same flight number at different airports in separate windows against each airport's SLA")
    void separatesAirports() {
        final List<TurnEventEntity> lgw = fullTurnRows("LGW", "EZY1", "2026-08-03");
        final List<TurnEventEntity> ams = fullTurnRows("AMS", "EZY1", "2026-08-03");
        final List<TurnEventEntity> batch = new ArrayList<>(lgw);
        batch.addAll(ams);
        givenSlas();
        givenLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:40:00", lgw);
        givenLoaded("AMS", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:40:00", ams);
        stubCompletedMapping();

        assertThat(command.execute(batch)).isEqualTo(2);

        verify(airportSlaService).findAll();
        verifyLoaded("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:40:00");
        verifyLoaded("AMS", "EZY1", "2026-08-02T06:00:00", "2026-08-04T06:40:00");
        verify(turnEntityMapper).toCompletedEntity(evaluated(fullTurn("LGW", "EZY1", "2026-08-03"), 40.0, true, 40));
        verify(turnEntityMapper).toCompletedEntity(evaluated(fullTurn("AMS", "EZY1", "2026-08-03"), 40.0, true, 45));
        verifyReplaced("LGW", "EZY1", "2026-08-02T06:00:00", "2026-08-03T06:40:00", completedRow("LGW", "EZY1", "2026-08-03T06:00:00"));
        verifyReplaced("AMS", "EZY1", "2026-08-02T06:00:00", "2026-08-03T06:40:00", completedRow("AMS", "EZY1", "2026-08-03T06:00:00"));
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute skips flights at airports without an SLA definition without loading or storing anything")
    void skipsAirportsWithoutSla() {
        givenSlas();

        assertThat(command.execute(fullTurnRows("XXX", "EZY1", "2026-08-03"))).isZero();

        verify(airportSlaService).findAll();
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute projects nothing for an empty batch")
    void projectsNothingForEmptyBatch() {
        givenSlas();

        assertThat(command.execute(List.of())).isZero();

        verify(airportSlaService).findAll();
        verifyNoMoreInteractions(airportSlaService, turnEventService, turnService, turnEntityMapper);
    }

    private void givenSlas() {
        when(airportSlaService.findAll()).thenReturn(List.of(sla("LGW", 40), sla("AMS", 45)));
    }

    private void givenLoaded(final String airport, final String flight, final String from, final String to,
                             final List<TurnEventEntity> events) {
        when(turnEventService.findFlightEventsBetween(airport, flight, dateTime(from), dateTime(to))).thenReturn(events);
    }

    private void stubCompletedMapping() {
        when(turnEntityMapper.toCompletedEntity(any(EvaluatedTurn.class))).thenAnswer(call -> {
            final Turn turn = call.<EvaluatedTurn>getArgument(0).getTurn();
            return completedRow(turn.getAirportCode(), turn.getFlightNumber(), turn.getArrivalDateTime().toString() + ":00");
        });
    }

    private void verifyLoaded(final String airport, final String flight, final String from, final String to) {
        verify(turnEventService).findFlightEventsBetween(airport, flight, dateTime(from), dateTime(to));
    }

    private void verifyReplaced(final String airport, final String flight, final String from, final String to,
                                final TurnEntity... turns) {
        verify(turnService).replaceFlightTurnsArrivingBetween(airport, flight, dateTime(from), dateTime(to), List.of(turns));
    }

    private TurnEntity completedRow(final String airport, final String flight, final String arrival) {
        return turnRow(airport, flight, arrival, COMPLETED);
    }

    private EvaluatedTurn evaluated(final Turn turn, final double totalMinutes, final boolean metSla) {
        return evaluated(turn, totalMinutes, metSla, 40);
    }

    private EvaluatedTurn evaluated(final Turn turn, final double totalMinutes, final boolean metSla, final int target) {
        return EvaluatedTurn.builder().turn(turn).totalTurnMinutes(totalMinutes).slaTargetMinutes(target).metSla(metSla).build();
    }

    private List<TurnEventEntity> shuffled(final List<TurnEventEntity> events) {
        final List<TurnEventEntity> copy = new ArrayList<>(events);
        Collections.shuffle(copy, new Random(42));
        return copy;
    }
}
