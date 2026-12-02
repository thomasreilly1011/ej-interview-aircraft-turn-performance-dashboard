package org.treilly.ejinterviewaircraftturnperformancebackend.model.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Value;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.DATE_PATTERN;

@Value
@Builder
@JsonPropertyOrder({"date", "turnCount", "averageTurnMinutes", "slaCompliancePercentage"})
public class DailyPerformanceResponse {

    @JsonFormat(pattern = DATE_PATTERN)
    LocalDate date;

    int turnCount;
    double averageTurnMinutes;
    double slaCompliancePercentage;
}
