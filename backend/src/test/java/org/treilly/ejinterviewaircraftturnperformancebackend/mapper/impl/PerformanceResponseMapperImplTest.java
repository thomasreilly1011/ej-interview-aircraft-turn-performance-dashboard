package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportPerformance;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DailySummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.PerformanceSummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnStatistics;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.RoundingMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.TurnResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSummaryResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.DailyPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.NetworkPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.TurnResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.date;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.evaluatedTurn;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.range;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PerformanceResponseMapperImplTest {

    private static final DateRangeParam RANGE = range("2026-08-03", "2026-08-09");
    private static final List<EvaluatedTurn> TURNS = List.of(evaluatedTurn("LGW", "2026-08-03T06:00:00", 35.0, true));
    private static final AirportPerformance PERFORMANCE = AirportPerformance.builder()
            .airportCode("LGW")
            .summary(PerformanceSummary.builder()
                    .statistics(statistics(7, 35.4444, 6, 1, 85.7142))
                    .dailySummaries(List.of(DailySummary.builder().date(date("2026-08-03")).statistics(statistics(3, 36.6666, 2, 1, 66.6666)).build()))
                    .build())
            .turns(TURNS)
            .build();
    private static final AirportSummaryResponse SUMMARY_RESPONSE = AirportSummaryResponse.builder()
            .airportCode("LGW")
            .turnCount(7)
            .averageTurnMinutes(35.4)
            .turnsMeetingSla(6)
            .turnsMissingSla(1)
            .slaCompliancePercentage(85.7)
            .dailyPerformance(List.of(DailyPerformanceResponse.builder()
                    .date(date("2026-08-03"))
                    .turnCount(3)
                    .averageTurnMinutes(36.7)
                    .slaCompliancePercentage(66.7)
                    .build()))
            .build();

    @Mock
    private TurnResponseMapper turnResponseMapper;

    @Mock
    private RoundingMapper roundingMapper;

    @InjectMocks
    private PerformanceResponseMapperImpl mapper;

    @Test
    @DisplayName("toNetworkResponse maps the range and each airport summary with rounded averages and percentages")
    void mapsNetworkResponse() {
        stubRounding();

        assertThat(mapper.toNetworkResponse(RANGE, List.of(PERFORMANCE))).isEqualTo(NetworkPerformanceResponse.builder()
                .from(RANGE.getFrom())
                .to(RANGE.getTo())
                .airports(List.of(SUMMARY_RESPONSE))
                .build());
        verifyRounding();
        verifyNoMoreInteractions(turnResponseMapper, roundingMapper);
    }

    @Test
    @DisplayName("toNetworkResponse maps an empty airport list for a range with no turns")
    void mapsEmptyNetworkResponse() {
        assertThat(mapper.toNetworkResponse(RANGE, List.of())).isEqualTo(NetworkPerformanceResponse.builder()
                .from(RANGE.getFrom())
                .to(RANGE.getTo())
                .airports(List.of())
                .build());
        verifyNoMoreInteractions(turnResponseMapper, roundingMapper);
    }

    @Test
    @DisplayName("toAirportResponse maps the range, the summary and every turn of the airport")
    void mapsAirportResponse() {
        final List<TurnResponse> turnResponses = List.of(TurnResponse.builder().flightNumber("EZY1").build());
        stubRounding();
        when(turnResponseMapper.toResponses(TURNS)).thenReturn(turnResponses);

        assertThat(mapper.toAirportResponse(RANGE, PERFORMANCE)).isEqualTo(AirportPerformanceResponse.builder()
                .from(RANGE.getFrom())
                .to(RANGE.getTo())
                .summary(SUMMARY_RESPONSE)
                .turns(turnResponses)
                .build());
        verifyRounding();
        verify(turnResponseMapper).toResponses(TURNS);
        verifyNoMoreInteractions(turnResponseMapper, roundingMapper);
    }

    private static TurnStatistics statistics(final int count, final double average, final int meeting, final int missing,
                                             final double compliance) {
        return TurnStatistics.builder()
                .turnCount(count)
                .averageTurnMinutes(average)
                .turnsMeetingSla(meeting)
                .turnsMissingSla(missing)
                .slaCompliancePercentage(compliance)
                .build();
    }

    private void stubRounding() {
        when(roundingMapper.roundToScale(35.4444)).thenReturn(35.4);
        when(roundingMapper.roundToScale(85.7142)).thenReturn(85.7);
        when(roundingMapper.roundToScale(36.6666)).thenReturn(36.7);
        when(roundingMapper.roundToScale(66.6666)).thenReturn(66.7);
    }

    private void verifyRounding() {
        verify(roundingMapper).roundToScale(35.4444);
        verify(roundingMapper).roundToScale(85.7142);
        verify(roundingMapper).roundToScale(36.6666);
        verify(roundingMapper).roundToScale(66.6666);
    }
}
