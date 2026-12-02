package org.treilly.ejinterviewaircraftturnperformancebackend.model.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.DATE_TIME_PATTERN;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TurnEvent {

    private String eventId;
    private String flightNumber;
    private String airportCode;
    private EventType eventType;
    private EventState state;

    @JsonFormat(pattern = DATE_TIME_PATTERN)
    private LocalDateTime eventDateTime;
}
