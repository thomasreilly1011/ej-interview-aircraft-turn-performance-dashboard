package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.AirportSlaResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSlaResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.AirportSlaService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.sla;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class GetAirportSlasCommandTest {

    @Mock
    private AirportSlaService airportSlaService;

    @Mock
    private AirportSlaResponseMapper airportSlaResponseMapper;

    @InjectMocks
    private GetAirportSlasCommand command;

    @Test
    @DisplayName("execute returns every SLA held by the SLA service mapped to responses")
    void returnsMappedSlas() {
        final List<AirportSlaEntity> slas = List.of(sla("LGW", 40), sla("LTN", 35));
        final List<AirportSlaResponse> responses = List.of(AirportSlaResponse.builder().airportCode("LGW").targetTurnMinutes(40).build());
        when(airportSlaService.findAll()).thenReturn(slas);
        when(airportSlaResponseMapper.toResponses(slas)).thenReturn(responses);

        assertThat(command.execute(null)).isSameAs(responses);

        verify(airportSlaService).findAll();
        verify(airportSlaResponseMapper).toResponses(slas);
        verifyNoMoreInteractions(airportSlaService, airportSlaResponseMapper);
    }
}
