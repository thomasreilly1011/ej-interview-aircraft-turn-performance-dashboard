package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.RoundingMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.TurnOperationResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.TurnResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_UNLOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.operation;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class TurnResponseMapperImplTest {

    @Mock
    private RoundingMapper roundingMapper;

    @InjectMocks
    private TurnResponseMapperImpl mapper;

    @Test
    @DisplayName("toResponses flattens each evaluated turn and rounds total and operation minutes")
    void mapsEvaluatedTurns() {
        final EvaluatedTurn evaluatedTurn = EvaluatedTurn.builder()
                .turn(Turn.builder()
                        .airportCode("LGW")
                        .flightNumber("EZY8101")
                        .arrivalDateTime(dateTime("2026-08-03T06:02:00"))
                        .departureDateTime(dateTime("2026-08-03T06:36:20"))
                        .operations(List.of(operation(AIRCRAFT_UNLOADING, "2026-08-03T06:04:00", "2026-08-03T06:10:10", 6.1666)))
                        .build())
                .totalTurnMinutes(34.3333)
                .slaTargetMinutes(40)
                .metSla(true)
                .build();
        when(roundingMapper.roundToScale(34.3333)).thenReturn(34.3);
        when(roundingMapper.roundToScale(6.1666)).thenReturn(6.2);

        assertThat(mapper.toResponses(List.of(evaluatedTurn))).containsExactly(TurnResponse.builder()
                .flightNumber("EZY8101")
                .arrivalDateTime(dateTime("2026-08-03T06:02:00"))
                .departureDateTime(dateTime("2026-08-03T06:36:20"))
                .totalTurnMinutes(34.3)
                .slaTargetMinutes(40)
                .metSla(true)
                .operations(List.of(TurnOperationResponse.builder()
                        .eventType(AIRCRAFT_UNLOADING)
                        .startedAt(dateTime("2026-08-03T06:04:00"))
                        .completedAt(dateTime("2026-08-03T06:10:10"))
                        .durationMinutes(6.2)
                        .build()))
                .build());
        verify(roundingMapper).roundToScale(34.3333);
        verify(roundingMapper).roundToScale(6.1666);
        verifyNoMoreInteractions(roundingMapper);
    }
}
