package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import lombok.Builder;
import lombok.Value;
import org.jspecify.annotations.Nullable;

@Value
@Builder
public class AirportDateRangeParam {

    @Nullable String airportCode;
    DateRangeParam dateRange;
}
