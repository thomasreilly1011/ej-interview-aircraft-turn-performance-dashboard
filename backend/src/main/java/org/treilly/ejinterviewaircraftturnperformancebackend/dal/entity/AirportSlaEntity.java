package org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AirportSlaEntity {

    @NotBlank
    private String airportCode;

    @NotNull
    @Positive
    private Integer targetTurnMinutes;
}
