package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PerformanceSummary {

    TurnStatistics statistics;
    List<DailySummary> dailySummaries;
}
