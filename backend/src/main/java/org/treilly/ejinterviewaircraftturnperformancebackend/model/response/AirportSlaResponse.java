package org.treilly.ejinterviewaircraftturnperformancebackend.model.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@JsonPropertyOrder({"airportCode", "targetTurnMinutes"})
public class AirportSlaResponse {

    String airportCode;
    int targetTurnMinutes;
}
