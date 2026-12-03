package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class TurnStatistics {

    int turnCount;
    double averageTurnMinutes;
    int turnsMeetingSla;
    int turnsMissingSla;
    double slaCompliancePercentage;
}
