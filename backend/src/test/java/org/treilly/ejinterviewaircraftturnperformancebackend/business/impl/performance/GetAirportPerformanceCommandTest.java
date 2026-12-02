package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportPerformance;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.PerformanceSummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.AirportNotFoundException;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.PerformanceResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportPerformanceResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.evaluatedTurn;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.range;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.sla;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class GetAirportPerformanceCommandTest {

    private static final DateRangeParam RANGE = range("2026-08-03", "2026-08-09");

    @Mock
    private AirportSlaRepository airportSlaRepository;

    @Mock
    private FindEvaluatedTurnsCommand findEvaluatedTurnsCommand;

    @Mock
    private SummarisePerformanceCommand summarisePerformanceCommand;

    @Mock
    private PerformanceResponseMapper performanceResponseMapper;

    @InjectMocks
    private GetAirportPerformanceCommand command;

    @Test
    @DisplayName("execute summarises only the requested airport's turns and maps them to the airport response")
    void summarisesRequestedAirport() {
        final EvaluatedTurn lgwTurn = evaluatedTurn("LGW", "2026-08-03T06:00:00", 35.0, true);
        final EvaluatedTurn amsTurn = evaluatedTurn("AMS", "2026-08-03T07:00:00", 50.0, false);
        final PerformanceSummary summary = PerformanceSummary.builder().build();
        final AirportPerformance performance = AirportPerformance.builder().airportCode("LGW").summary(summary).turns(List.of(lgwTurn)).build();
        final AirportPerformanceResponse response = AirportPerformanceResponse.builder().build();
        when(airportSlaRepository.findByAirportCode("LGW")).thenReturn(Optional.of(sla("LGW", 40)));
        when(findEvaluatedTurnsCommand.execute(RANGE)).thenReturn(List.of(lgwTurn, amsTurn));
        when(summarisePerformanceCommand.execute(List.of(lgwTurn))).thenReturn(summary);
        when(performanceResponseMapper.toAirportResponse(RANGE, performance)).thenReturn(response);

        assertThat(command.execute(param("LGW"))).isSameAs(response);

        verify(airportSlaRepository).findByAirportCode("LGW");
        verify(findEvaluatedTurnsCommand).execute(RANGE);
        verify(summarisePerformanceCommand).execute(List.of(lgwTurn));
        verify(performanceResponseMapper).toAirportResponse(RANGE, performance);
        verifyNoMoreInteractions(airportSlaRepository, findEvaluatedTurnsCommand, summarisePerformanceCommand, performanceResponseMapper);
    }

    @Test
    @DisplayName("execute throws AirportNotFoundException before finding turns when the airport has no SLA")
    void rejectsUnknownAirport() {
        when(airportSlaRepository.findByAirportCode("XXX")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> command.execute(param("XXX")))
                .isInstanceOf(AirportNotFoundException.class)
                .hasMessageContaining("'XXX'");

        verify(airportSlaRepository).findByAirportCode("XXX");
        verifyNoMoreInteractions(airportSlaRepository, findEvaluatedTurnsCommand, summarisePerformanceCommand, performanceResponseMapper);
    }

    private AirportDateRangeParam param(final String airportCode) {
        return AirportDateRangeParam.builder().airportCode(airportCode).dateRange(RANGE).build();
    }
}
