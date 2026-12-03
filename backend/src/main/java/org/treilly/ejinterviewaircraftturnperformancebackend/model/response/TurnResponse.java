package org.treilly.ejinterviewaircraftturnperformancebackend.model.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Value;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.DATE_TIME_PATTERN;

@Value
@Builder
@JsonPropertyOrder({"flightNumber", "arrivalDateTime", "departureDateTime", "totalTurnMinutes", "slaTargetMinutes",
        "metSla", "operations"})
public class TurnResponse {

    String flightNumber;

    @JsonFormat(pattern = DATE_TIME_PATTERN)
    LocalDateTime arrivalDateTime;

    @JsonFormat(pattern = DATE_TIME_PATTERN)
    LocalDateTime departureDateTime;

    double totalTurnMinutes;
    int slaTargetMinutes;
    boolean metSla;

    List<TurnOperationResponse> operations;
}
