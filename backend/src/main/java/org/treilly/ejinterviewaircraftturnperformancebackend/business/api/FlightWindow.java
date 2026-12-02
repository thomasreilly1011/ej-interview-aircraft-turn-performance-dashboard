package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class FlightWindow {

    String airportCode;
    String flightNumber;
    LocalDateTime loadFrom;
    LocalDateTime loadTo;
    LocalDateTime replaceTo;
}
