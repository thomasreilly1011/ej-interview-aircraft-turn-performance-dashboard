package org.treilly.ejinterviewaircraftturnperformancebackend.business.api;

import java.time.LocalDateTime;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class TurnOperation {

    EventType eventType;
    LocalDateTime startedAt;
    LocalDateTime completedAt;
    double durationMinutes;
}
