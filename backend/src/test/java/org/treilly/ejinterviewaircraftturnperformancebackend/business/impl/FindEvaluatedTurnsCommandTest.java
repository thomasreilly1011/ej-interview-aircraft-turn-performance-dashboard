package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnEventRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.InvalidDateRangeException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.STARTED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_CLEANING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_DEPARTURE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_LOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_UNLOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.DEPARTURE_PREPARATION;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.operation;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.range;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.row;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.sla;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class FindEvaluatedTurnsCommandTest {

    private static final DateRangeParam WEEK = range("2026-08-03", "2026-08-09");

    @Mock
    private TurnEventRepository turnEventRepository;

    @Mock
    private AirportSlaRepository airportSlaRepository;

    @InjectMocks
    private FindEvaluatedTurnsCommand command;

    @Test
    @DisplayName("execute reconstructs a shuffled turn with operations in lifecycle order and counts a turn equal to its SLA as met")
    void reconstructsAndEvaluatesTurn() {
        givenEvents(shuffled(fullTurn("LGW", "EZY8101", "2026-08-03")));

        final List<EvaluatedTurn> turns = command.execute(WEEK);

        assertThat(turns).containsExactly(EvaluatedTurn.builder()
                .turn(Turn.builder()
                        .airportCode("LGW")
                        .flightNumber("EZY8101")
                        .arrivalDateTime(dateTime("2026-08-03T06:00:00"))
                        .departureDateTime(dateTime("2026-08-03T06:40:00"))
                        .operations(List.of(
                                operation(AIRCRAFT_UNLOADING, "2026-08-03T06:02:00", "2026-08-03T06:10:00", 8.0),
                                operation(AIRCRAFT_CLEANING, "2026-08-03T06:11:00", "2026-08-03T06:18:00", 7.0),
                                operation(AIRCRAFT_LOADING, "2026-08-03T06:19:00", "2026-08-03T06:30:00", 11.0),
                                operation(DEPARTURE_PREPARATION, "2026-08-03T06:31:00", "2026-08-03T06:38:00", 7.0)))
                        .build())
                .totalTurnMinutes(40.0)
                .slaTargetMinutes(40)
                .metSla(true)
                .build());
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute marks a turn one minute over its SLA target as missed and keeps partial minutes")
    void missesSlaByPartialMinute() {
        givenEvents(List.of(
                row("a", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00"),
                row("d", "LGW", "EZY1", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T06:40:30")));

        final EvaluatedTurn turn = command.execute(WEEK).getFirst();

        assertThat(turn.getTotalTurnMinutes()).isEqualTo(40.5);
        assertThat(turn.isMetSla()).isFalse();
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute splits a flight number reused on consecutive days into separate turns ordered by arrival")
    void splitsReusedFlightNumber() {
        final List<TurnEventEntity> events = new ArrayList<>(fullTurn("LGW", "EZY1", "2026-08-04"));
        events.addAll(fullTurn("LGW", "EZY1", "2026-08-03"));
        givenEvents(shuffled(events));

        assertThat(command.execute(WEEK))
                .extracting(turn -> turn.getTurn().getArrivalDateTime())
                .containsExactly(dateTime("2026-08-03T06:00:00"), dateTime("2026-08-04T06:00:00"));
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute keeps the same flight number at different airports as separate turns")
    void separatesAirports() {
        final List<TurnEventEntity> events = new ArrayList<>(fullTurn("LGW", "EZY1", "2026-08-03"));
        events.addAll(fullTurn("AMS", "EZY1", "2026-08-03"));
        givenEvents(events);

        assertThat(command.execute(WEEK)).extracting(turn -> turn.getTurn().getAirportCode()).containsExactlyInAnyOrder("LGW", "AMS");
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute includes turns arriving on the 'from' and 'to' dates and excludes those arriving just outside")
    void appliesInclusiveRange() {
        givenEvents(List.of(
                row("1a", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-02T23:59:00"),
                row("1d", "LGW", "EZY1", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T00:30:00"),
                row("2a", "LGW", "EZY2", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T00:00:00"),
                row("2d", "LGW", "EZY2", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T00:30:00"),
                row("3a", "LGW", "EZY3", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-09T23:59:00"),
                row("3d", "LGW", "EZY3", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-10T00:30:00"),
                row("4a", "LGW", "EZY4", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-10T00:00:00"),
                row("4d", "LGW", "EZY4", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-10T00:30:00")));

        assertThat(command.execute(WEEK)).extracting(turn -> turn.getTurn().getFlightNumber()).containsExactly("EZY2", "EZY3");
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute measures a turn crossing midnight as one turn")
    void measuresAcrossMidnight() {
        givenEvents(List.of(
                row("a", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-05T23:50:00"),
                row("d", "LGW", "EZY1", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-06T00:20:00")));

        assertThat(command.execute(range("2026-08-05", "2026-08-05")))
                .extracting(EvaluatedTurn::getTotalTurnMinutes)
                .containsExactly(30.0);
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute skips turns missing a completed arrival or departure")
    void skipsIncompleteTurns() {
        givenEvents(List.of(
                row("1a", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00"),
                row("1u", "LGW", "EZY1", AIRCRAFT_UNLOADING, STARTED, "2026-08-03T06:02:00"),
                row("2u", "LGW", "EZY2", AIRCRAFT_UNLOADING, STARTED, "2026-08-03T07:02:00"),
                row("2d", "LGW", "EZY2", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T07:30:00")));

        assertThat(command.execute(WEEK)).isEmpty();
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute leaves out an operation without a COMPLETED event but keeps the turn")
    void omitsUnfinishedOperation() {
        givenEvents(fullTurn("LGW", "EZY1", "2026-08-03").stream()
                .filter(event -> !(event.getEventType() == AIRCRAFT_CLEANING && event.getState() == COMPLETED))
                .toList());

        assertThat(command.execute(WEEK).getFirst().getTurn().getOperations())
                .extracting("eventType")
                .containsExactly(AIRCRAFT_UNLOADING, AIRCRAFT_LOADING, DEPARTURE_PREPARATION);
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute skips turns at airports without an SLA definition")
    void skipsAirportsWithoutSla() {
        givenEvents(fullTurn("XXX", "EZY1", "2026-08-03"));

        assertThat(command.execute(WEEK)).isEmpty();
        verifyRepositoriesRead();
    }

    @Test
    @DisplayName("execute rejects a range where 'from' is after 'to' before reading any data")
    void rejectsReversedRange() {
        assertThatThrownBy(() -> command.execute(range("2026-08-09", "2026-08-03")))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessage("'from' (2026-08-09) must not be after 'to' (2026-08-03)");

        verifyNoMoreInteractions(turnEventRepository, airportSlaRepository);
    }

    private void givenEvents(final List<TurnEventEntity> events) {
        when(turnEventRepository.findAll()).thenReturn(events);
        when(airportSlaRepository.findAll()).thenReturn(List.of(sla("LGW", 40), sla("AMS", 45)));
    }

    private void verifyRepositoriesRead() {
        verify(turnEventRepository).findAll();
        verify(airportSlaRepository).findAll();
        verifyNoMoreInteractions(turnEventRepository, airportSlaRepository);
    }

    private List<TurnEventEntity> fullTurn(final String airportCode, final String flightNumber, final String date) {
        final String id = airportCode + flightNumber + date;
        return List.of(
                row(id + 1, airportCode, flightNumber, AIRCRAFT_ARRIVAL, COMPLETED, date + "T06:00:00"),
                row(id + 2, airportCode, flightNumber, AIRCRAFT_UNLOADING, STARTED, date + "T06:02:00"),
                row(id + 3, airportCode, flightNumber, AIRCRAFT_UNLOADING, COMPLETED, date + "T06:10:00"),
                row(id + 4, airportCode, flightNumber, AIRCRAFT_CLEANING, STARTED, date + "T06:11:00"),
                row(id + 5, airportCode, flightNumber, AIRCRAFT_CLEANING, COMPLETED, date + "T06:18:00"),
                row(id + 6, airportCode, flightNumber, AIRCRAFT_LOADING, STARTED, date + "T06:19:00"),
                row(id + 7, airportCode, flightNumber, AIRCRAFT_LOADING, COMPLETED, date + "T06:30:00"),
                row(id + 8, airportCode, flightNumber, DEPARTURE_PREPARATION, STARTED, date + "T06:31:00"),
                row(id + 9, airportCode, flightNumber, DEPARTURE_PREPARATION, COMPLETED, date + "T06:38:00"),
                row(id + 10, airportCode, flightNumber, AIRCRAFT_DEPARTURE, COMPLETED, date + "T06:40:00"));
    }

    private List<TurnEventEntity> shuffled(final List<TurnEventEntity> events) {
        final List<TurnEventEntity> copy = new ArrayList<>(events);
        Collections.shuffle(copy, new Random(42));
        return copy;
    }
}
