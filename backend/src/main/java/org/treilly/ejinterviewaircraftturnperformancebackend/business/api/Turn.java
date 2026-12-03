package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Value;
import org.jspecify.annotations.Nullable;

@Value
@Builder
public class Turn {

    String airportCode;
    String flightNumber;
    LocalDateTime arrivalDateTime;
    @Nullable LocalDateTime departureDateTime;
    List<TurnOperation> operations;
}
