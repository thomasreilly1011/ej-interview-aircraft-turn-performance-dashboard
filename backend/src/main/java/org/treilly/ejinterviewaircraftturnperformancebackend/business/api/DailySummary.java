package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import java.time.LocalDate;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class DailySummary {

    LocalDate date;
    TurnStatistics statistics;
}
