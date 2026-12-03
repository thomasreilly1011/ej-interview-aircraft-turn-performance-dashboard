package org.treilly.ejinterviewaircraftturnperformancebackend.model.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@JsonPropertyOrder({"airportCode", "turnCount", "averageTurnMinutes", "turnsMeetingSla", "turnsMissingSla",
        "slaCompliancePercentage", "dailyPerformance"})
public class AirportSummaryResponse {

    String airportCode;
    int turnCount;
    double averageTurnMinutes;
    int turnsMeetingSla;
    int turnsMissingSla;
    double slaCompliancePercentage;

    List<DailyPerformanceResponse> dailyPerformance;
}
