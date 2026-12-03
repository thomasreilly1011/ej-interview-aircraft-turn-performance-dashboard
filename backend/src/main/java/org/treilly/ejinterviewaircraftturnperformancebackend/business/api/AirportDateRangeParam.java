package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AirportDateRangeParam {

    String airportCode;
    DateRangeParam dateRange;
}
