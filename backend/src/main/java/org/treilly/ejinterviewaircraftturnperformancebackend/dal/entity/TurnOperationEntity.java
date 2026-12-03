package org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TurnOperationEntity {

    private EventType eventType;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private double durationMinutes;
}
