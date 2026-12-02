package org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TurnEventEntity {

    private String eventId;
    private String flightNumber;
    private String airportCode;
    private EventType eventType;
    private EventState state;
    private LocalDateTime eventDateTime;
}
