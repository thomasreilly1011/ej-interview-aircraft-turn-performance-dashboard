package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class EvaluatedTurn {

    Turn turn;
    double totalTurnMinutes;
    int slaTargetMinutes;
    boolean metSla;
}
