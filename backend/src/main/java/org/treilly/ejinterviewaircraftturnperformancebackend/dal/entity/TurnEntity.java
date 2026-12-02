package org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TurnEntity {

    private String airportCode;
    private String flightNumber;
    private LocalDateTime arrivalDateTime;
    private @Nullable LocalDateTime departureDateTime;
    private TurnStatus status;
    private @Nullable Double totalTurnMinutes;
    private Integer slaTargetMinutes;
    private @Nullable Boolean metSla;
    private List<TurnOperationEntity> operations;
}
