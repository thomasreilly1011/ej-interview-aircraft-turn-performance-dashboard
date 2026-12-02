package org.treilly.ejinterviewaircraftturnperformancebackend.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnOperation;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.TurnEvent;

public final class TestData {

    private TestData() {
    }

    public static LocalDate date(final String isoDate) {
        return LocalDate.parse(isoDate);
    }

    public static LocalDateTime dateTime(final String isoDateTime) {
        return LocalDateTime.parse(isoDateTime);
    }

    public static DateRangeParam range(final String from, final String to) {
        return DateRangeParam.builder().from(date(from)).to(date(to)).build();
    }

    public static AirportSlaEntity sla(final String airportCode, final int targetTurnMinutes) {
        return AirportSlaEntity.builder().airportCode(airportCode).targetTurnMinutes(targetTurnMinutes).build();
    }

    public static TurnEvent event(final String eventId, final String airportCode, final String flightNumber,
                                  final EventType eventType, final EventState state, final String dateTime) {
        return TurnEvent.builder()
                .eventId(eventId)
                .airportCode(airportCode)
                .flightNumber(flightNumber)
                .eventType(eventType)
                .state(state)
                .eventDateTime(dateTime(dateTime))
                .build();
    }

    public static TurnEventEntity row(final String eventId, final String airportCode, final String flightNumber,
                                      final EventType eventType, final EventState state, final String dateTime) {
        return TurnEventEntity.builder()
                .eventId(eventId)
                .airportCode(airportCode)
                .flightNumber(flightNumber)
                .eventType(eventType)
                .state(state)
                .eventDateTime(dateTime(dateTime))
                .build();
    }

    public static Turn turn(final String airportCode, final String flightNumber, final String arrival, final String departure) {
        return Turn.builder()
                .airportCode(airportCode)
                .flightNumber(flightNumber)
                .arrivalDateTime(dateTime(arrival))
                .departureDateTime(dateTime(departure))
                .operations(List.of())
                .build();
    }

    public static TurnOperation operation(final EventType eventType, final String startedAt, final String completedAt,
                                          final double durationMinutes) {
        return TurnOperation.builder()
                .eventType(eventType)
                .startedAt(dateTime(startedAt))
                .completedAt(dateTime(completedAt))
                .durationMinutes(durationMinutes)
                .build();
    }

    public static EvaluatedTurn evaluatedTurn(final String airportCode, final String arrival, final double totalTurnMinutes,
                                              final boolean metSla) {
        return EvaluatedTurn.builder()
                .turn(turn(airportCode, "EZY1", arrival, arrival))
                .totalTurnMinutes(totalTurnMinutes)
                .slaTargetMinutes(40)
                .metSla(metSla)
                .build();
    }

    public static TurnEntity turnRow(final String airportCode, final String flightNumber, final String arrival,
                                     final TurnStatus status) {
        return TurnEntity.builder()
                .airportCode(airportCode)
                .flightNumber(flightNumber)
                .arrivalDateTime(dateTime(arrival))
                .status(status)
                .operations(List.of())
                .build();
    }

    public static List<TurnEventEntity> fullTurnRows(final String airportCode, final String flightNumber, final String date) {
        final String id = airportCode + flightNumber + date + "-";
        return List.of(
                row(id + 1, airportCode, flightNumber, EventType.AIRCRAFT_ARRIVAL, EventState.COMPLETED, date + "T06:00:00"),
                row(id + 2, airportCode, flightNumber, EventType.AIRCRAFT_UNLOADING, EventState.STARTED, date + "T06:02:00"),
                row(id + 3, airportCode, flightNumber, EventType.AIRCRAFT_UNLOADING, EventState.COMPLETED, date + "T06:10:00"),
                row(id + 4, airportCode, flightNumber, EventType.AIRCRAFT_CLEANING, EventState.STARTED, date + "T06:11:00"),
                row(id + 5, airportCode, flightNumber, EventType.AIRCRAFT_CLEANING, EventState.COMPLETED, date + "T06:18:00"),
                row(id + 6, airportCode, flightNumber, EventType.AIRCRAFT_LOADING, EventState.STARTED, date + "T06:19:00"),
                row(id + 7, airportCode, flightNumber, EventType.AIRCRAFT_LOADING, EventState.COMPLETED, date + "T06:30:00"),
                row(id + 8, airportCode, flightNumber, EventType.DEPARTURE_PREPARATION, EventState.STARTED, date + "T06:31:00"),
                row(id + 9, airportCode, flightNumber, EventType.DEPARTURE_PREPARATION, EventState.COMPLETED, date + "T06:38:00"),
                row(id + 10, airportCode, flightNumber, EventType.AIRCRAFT_DEPARTURE, EventState.COMPLETED, date + "T06:40:00"));
    }

    public static Turn fullTurn(final String airportCode, final String flightNumber, final String date) {
        return Turn.builder()
                .airportCode(airportCode)
                .flightNumber(flightNumber)
                .arrivalDateTime(dateTime(date + "T06:00:00"))
                .departureDateTime(dateTime(date + "T06:40:00"))
                .operations(List.of(
                        operation(EventType.AIRCRAFT_UNLOADING, date + "T06:02:00", date + "T06:10:00", 8.0),
                        operation(EventType.AIRCRAFT_CLEANING, date + "T06:11:00", date + "T06:18:00", 7.0),
                        operation(EventType.AIRCRAFT_LOADING, date + "T06:19:00", date + "T06:30:00", 11.0),
                        operation(EventType.DEPARTURE_PREPARATION, date + "T06:31:00", date + "T06:38:00", 7.0)))
                .build();
    }
}
