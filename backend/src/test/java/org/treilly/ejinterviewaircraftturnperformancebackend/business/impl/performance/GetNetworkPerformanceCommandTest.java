package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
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
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnStatistics;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.InvalidDateRangeException;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.PerformanceResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.NetworkPerformanceResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.evaluatedTurn;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.range;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class GetNetworkPerformanceCommandTest {

    private static final DateRangeParam RANGE = range("2026-08-03", "2026-08-09");

    @Mock
    private FindEvaluatedTurnsCommand findEvaluatedTurnsCommand;

    @Mock
    private SummarisePerformanceCommand summarisePerformanceCommand;

    @Mock
    private PerformanceResponseMapper performanceResponseMapper;

    @InjectMocks
    private GetNetworkPerformanceCommand command;

    @Test
    @DisplayName("execute summarises turns per airport in airport code order and maps them to the network response")
    void summarisesEachAirport() {
        final EvaluatedTurn lgwTurn = evaluatedTurn("LGW", "2026-08-03T06:00:00", 35.0, true);
        final EvaluatedTurn amsTurn = evaluatedTurn("AMS", "2026-08-03T07:00:00", 50.0, false);
        final PerformanceSummary amsSummary = summaryOf(1);
        final PerformanceSummary lgwSummary = summaryOf(2);
        final List<AirportPerformance> airportPerformances = List.of(
                AirportPerformance.builder().airportCode("AMS").summary(amsSummary).turns(List.of(amsTurn)).build(),
                AirportPerformance.builder().airportCode("LGW").summary(lgwSummary).turns(List.of(lgwTurn)).build());
        final NetworkPerformanceResponse response = NetworkPerformanceResponse.builder().build();
        when(findEvaluatedTurnsCommand.execute(network(RANGE))).thenReturn(List.of(lgwTurn, amsTurn));
        when(summarisePerformanceCommand.execute(List.of(amsTurn))).thenReturn(amsSummary);
        when(summarisePerformanceCommand.execute(List.of(lgwTurn))).thenReturn(lgwSummary);
        when(performanceResponseMapper.toNetworkResponse(RANGE, airportPerformances)).thenReturn(response);

        assertThat(command.execute(RANGE)).isSameAs(response);

        verify(findEvaluatedTurnsCommand).execute(network(RANGE));
        verify(summarisePerformanceCommand).execute(List.of(amsTurn));
        verify(summarisePerformanceCommand).execute(List.of(lgwTurn));
        verify(performanceResponseMapper).toNetworkResponse(RANGE, airportPerformances);
        verifyNoMoreInteractions(findEvaluatedTurnsCommand, summarisePerformanceCommand, performanceResponseMapper);
    }

    @Test
    @DisplayName("execute maps an empty airport list when no turns fall in the range")
    void mapsEmptyNetwork() {
        final NetworkPerformanceResponse response = NetworkPerformanceResponse.builder().airports(List.of()).build();
        when(findEvaluatedTurnsCommand.execute(network(RANGE))).thenReturn(List.of());
        when(performanceResponseMapper.toNetworkResponse(RANGE, List.of())).thenReturn(response);

        assertThat(command.execute(RANGE)).isSameAs(response);

        verify(findEvaluatedTurnsCommand).execute(network(RANGE));
        verify(performanceResponseMapper).toNetworkResponse(RANGE, List.of());
        verifyNoMoreInteractions(findEvaluatedTurnsCommand, summarisePerformanceCommand, performanceResponseMapper);
    }

    @Test
    @DisplayName("execute propagates an invalid date range without summarising or mapping")
    void propagatesInvalidRange() {
        final DateRangeParam reversed = range("2026-08-09", "2026-08-03");
        when(findEvaluatedTurnsCommand.execute(network(reversed))).thenThrow(new InvalidDateRangeException(reversed.getFrom(), reversed.getTo()));

        assertThatThrownBy(() -> command.execute(reversed)).isInstanceOf(InvalidDateRangeException.class);

        verify(findEvaluatedTurnsCommand).execute(network(reversed));
        verifyNoMoreInteractions(findEvaluatedTurnsCommand, summarisePerformanceCommand, performanceResponseMapper);
    }

    private AirportDateRangeParam network(final DateRangeParam dateRange) {
        return AirportDateRangeParam.builder().dateRange(dateRange).build();
    }

    private PerformanceSummary summaryOf(final int turnCount) {
        return PerformanceSummary.builder().statistics(TurnStatistics.builder().turnCount(turnCount).build()).build();
    }
}
