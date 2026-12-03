package org.treilly.ejinterviewaircraftturnperformancebackend.model.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Value;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.DATE_PATTERN;

@Value
@Builder
@JsonPropertyOrder({"from", "to", "airports"})
public class NetworkPerformanceResponse {

    @JsonFormat(pattern = DATE_PATTERN)
    LocalDate from;

    @JsonFormat(pattern = DATE_PATTERN)
    LocalDate to;

    List<AirportSummaryResponse> airports;
}
