package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnOperationEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.IN_PROGRESS;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_UNLOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.fullTurn;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.operation;

@Tag("unit")
class TurnEntityMapperImplTest {

    private static final Turn TURN = Turn.builder()
            .airportCode("LGW")
            .flightNumber("EZY1")
            .arrivalDateTime(dateTime("2026-08-03T06:00:00"))
            .departureDateTime(dateTime("2026-08-03T06:40:30"))
            .operations(List.of(operation(AIRCRAFT_UNLOADING, "2026-08-03T06:02:00", "2026-08-03T06:10:00", 8.0)))
            .build();
    private static final EvaluatedTurn EVALUATED = EvaluatedTurn.builder()
            .turn(TURN).totalTurnMinutes(40.5).slaTargetMinutes(40).metSla(false).build();
    private static final TurnEntity COMPLETED_ROW = TurnEntity.builder()
            .airportCode("LGW")
            .flightNumber("EZY1")
            .arrivalDateTime(dateTime("2026-08-03T06:00:00"))
            .departureDateTime(dateTime("2026-08-03T06:40:30"))
            .status(COMPLETED)
            .totalTurnMinutes(40.5)
            .slaTargetMinutes(40)
            .metSla(false)
            .operations(List.of(TurnOperationEntity.builder()
                    .eventType(AIRCRAFT_UNLOADING)
                    .startedAt(dateTime("2026-08-03T06:02:00"))
                    .completedAt(dateTime("2026-08-03T06:10:00"))
                    .durationMinutes(8.0)
                    .build()))
            .build();

    private final TurnEntityMapperImpl mapper = new TurnEntityMapperImpl();

    @Test
    @DisplayName("toCompletedEntity flattens an evaluated turn and its operations into a COMPLETED row")
    void mapsEvaluatedTurnToCompletedRow() {
        assertThat(mapper.toCompletedEntity(EVALUATED)).isEqualTo(COMPLETED_ROW);
    }

    @Test
    @DisplayName("toInProgressEntity keeps the SLA target in force but leaves the total and verdict empty")
    void mapsTurnToInProgressRow() {
        final Turn arrived = Turn.builder()
                .airportCode("LGW").flightNumber("EZY1").arrivalDateTime(dateTime("2026-08-03T06:00:00")).operations(List.of()).build();

        assertThat(mapper.toInProgressEntity(arrived, 40)).isEqualTo(TurnEntity.builder()
                .airportCode("LGW")
                .flightNumber("EZY1")
                .arrivalDateTime(dateTime("2026-08-03T06:00:00"))
                .status(IN_PROGRESS)
                .slaTargetMinutes(40)
                .operations(List.of())
                .build());
    }

    @Test
    @DisplayName("toEvaluatedTurns rebuilds the evaluated turns from completed rows, keeping order")
    void mapsRowsToEvaluatedTurns() {
        final EvaluatedTurn second = EvaluatedTurn.builder()
                .turn(fullTurn("AMS", "EZY2", "2026-08-04")).totalTurnMinutes(40.0).slaTargetMinutes(45).metSla(true).build();

        assertThat(mapper.toEvaluatedTurns(List.of(COMPLETED_ROW, mapper.toCompletedEntity(second))))
                .containsExactly(EVALUATED, second);
    }
}
