package org.treilly.ejinterviewaircraftturnperformancebackend.support;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnOperation;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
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
}
