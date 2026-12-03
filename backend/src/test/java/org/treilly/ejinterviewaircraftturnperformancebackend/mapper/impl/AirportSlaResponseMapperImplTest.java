package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSlaResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.sla;

@Tag("unit")
class AirportSlaResponseMapperImplTest {

    private final AirportSlaResponseMapperImpl mapper = new AirportSlaResponseMapperImpl();

    @Test
    @DisplayName("toResponses maps each SLA's airport code and target minutes, keeping order")
    void mapsSlas() {
        assertThat(mapper.toResponses(List.of(sla("LGW", 40), sla("AMS", 45)))).containsExactly(
                AirportSlaResponse.builder().airportCode("LGW").targetTurnMinutes(40).build(),
                AirportSlaResponse.builder().airportCode("AMS").targetTurnMinutes(45).build());
    }
}
