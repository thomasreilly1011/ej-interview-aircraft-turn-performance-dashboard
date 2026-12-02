package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Turn {

    String airportCode;
    String flightNumber;
    LocalDateTime arrivalDateTime;
    LocalDateTime departureDateTime;
    List<TurnOperation> operations;
}
