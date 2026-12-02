package org.treilly.ejinterviewaircraftturnperformancebackend.model.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Value;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.DATE_TIME_PATTERN;

@Value
@Builder
@JsonPropertyOrder({"eventType", "startedAt", "completedAt", "durationMinutes"})
public class TurnOperationResponse {

    EventType eventType;

    @JsonFormat(pattern = DATE_TIME_PATTERN)
    LocalDateTime startedAt;

    @JsonFormat(pattern = DATE_TIME_PATTERN)
    LocalDateTime completedAt;

    double durationMinutes;
}
