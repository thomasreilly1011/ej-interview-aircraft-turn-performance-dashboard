package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DailySummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.PerformanceSummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnStatistics;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.PERCENTAGE_MULTIPLIER;

@Component
public class SummarisePerformanceCommand implements Command<List<EvaluatedTurn>, PerformanceSummary> {

    @Override
    public PerformanceSummary execute(final List<EvaluatedTurn> evaluatedTurns) {
        return PerformanceSummary.builder()
                .statistics(calculateStatistics(evaluatedTurns))
                .dailySummaries(summariseEachArrivalDate(evaluatedTurns))
                .build();
    }

    private List<DailySummary> summariseEachArrivalDate(final List<EvaluatedTurn> evaluatedTurns) {
        return groupByArrivalDate(evaluatedTurns).entrySet().stream()
                .map(day -> DailySummary.builder().date(day.getKey()).statistics(calculateStatistics(day.getValue())).build())
                .toList();
    }

    private Map<LocalDate, List<EvaluatedTurn>> groupByArrivalDate(final List<EvaluatedTurn> evaluatedTurns) {
        return evaluatedTurns.stream()
                .collect(Collectors.groupingBy(turn -> turn.getTurn().getArrivalDateTime().toLocalDate(), TreeMap::new, Collectors.toList()));
    }

    private TurnStatistics calculateStatistics(final List<EvaluatedTurn> evaluatedTurns) {
        final int turnCount = evaluatedTurns.size();
        final int turnsMeetingSla = countMeetingSla(evaluatedTurns);
        return TurnStatistics.builder()
                .turnCount(turnCount)
                .averageTurnMinutes(averageTurnMinutes(evaluatedTurns))
                .turnsMeetingSla(turnsMeetingSla)
                .turnsMissingSla(turnCount - turnsMeetingSla)
                .slaCompliancePercentage(compliancePercentage(turnsMeetingSla, turnCount))
                .build();
    }

    private int countMeetingSla(final List<EvaluatedTurn> evaluatedTurns) {
        return (int) evaluatedTurns.stream().filter(EvaluatedTurn::isMetSla).count();
    }

    private double averageTurnMinutes(final List<EvaluatedTurn> evaluatedTurns) {
        return evaluatedTurns.stream().mapToDouble(EvaluatedTurn::getTotalTurnMinutes).average().orElse(0);
    }

    private double compliancePercentage(final int turnsMeetingSla, final int turnCount) {
        return turnCount == 0 ? 0 : turnsMeetingSla * PERCENTAGE_MULTIPLIER / turnCount;
    }
}
