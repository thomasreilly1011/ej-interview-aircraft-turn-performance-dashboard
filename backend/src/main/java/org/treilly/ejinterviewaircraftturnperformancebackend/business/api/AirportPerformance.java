package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AirportPerformance {

    String airportCode;
    PerformanceSummary summary;
    List<EvaluatedTurn> turns;
}
