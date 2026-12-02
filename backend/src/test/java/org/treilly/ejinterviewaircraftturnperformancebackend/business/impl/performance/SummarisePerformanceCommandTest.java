package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DailySummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.PerformanceSummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnStatistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.date;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.evaluatedTurn;

@Tag("unit")
class SummarisePerformanceCommandTest {

    private final SummarisePerformanceCommand command = new SummarisePerformanceCommand();

    @Test
    @DisplayName("execute calculates count, arithmetic mean, met and missed counts and compliance percentage across all turns")
    void calculatesOverallStatistics() {
        final TurnStatistics statistics = command.execute(List.of(
                evaluatedTurn("LGW", "2026-08-03T06:00:00", 30.0, true),
                evaluatedTurn("LGW", "2026-08-03T07:00:00", 40.0, true),
                evaluatedTurn("LGW", "2026-08-04T08:00:00", 41.0, false))).getStatistics();

        assertThat(statistics.getTurnCount()).isEqualTo(3);
        assertThat(statistics.getAverageTurnMinutes()).isCloseTo(37.0, within(1e-9));
        assertThat(statistics.getTurnsMeetingSla()).isEqualTo(2);
        assertThat(statistics.getTurnsMissingSla()).isEqualTo(1);
        assertThat(statistics.getSlaCompliancePercentage()).isCloseTo(66.666_666, within(1e-5));
    }

    @Test
    @DisplayName("execute groups daily summaries by local arrival date in ascending order")
    void summarisesEachArrivalDate() {
        final List<DailySummary> daily = command.execute(List.of(
                evaluatedTurn("LGW", "2026-08-04T06:00:00", 41.0, false),
                evaluatedTurn("LGW", "2026-08-03T23:50:00", 30.0, true),
                evaluatedTurn("LGW", "2026-08-03T06:00:00", 40.0, true))).getDailySummaries();

        assertThat(daily).containsExactly(
                DailySummary.builder().date(date("2026-08-03")).statistics(TurnStatistics.builder()
                        .turnCount(2).averageTurnMinutes(35.0).turnsMeetingSla(2).turnsMissingSla(0).slaCompliancePercentage(100.0).build()).build(),
                DailySummary.builder().date(date("2026-08-04")).statistics(TurnStatistics.builder()
                        .turnCount(1).averageTurnMinutes(41.0).turnsMeetingSla(0).turnsMissingSla(1).slaCompliancePercentage(0.0).build()).build());
    }

    @Test
    @DisplayName("execute returns zero statistics and no daily summaries for no turns")
    void summarisesNoTurns() {
        assertThat(command.execute(List.of()))
                .isEqualTo(PerformanceSummary.builder().statistics(TurnStatistics.builder().build()).dailySummaries(List.of()).build());
    }
}
