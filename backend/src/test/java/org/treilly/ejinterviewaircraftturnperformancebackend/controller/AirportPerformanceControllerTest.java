package org.treilly.ejinterviewaircraftturnperformancebackend.controller;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance.GetAirportPerformanceCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance.GetAirportSlasCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance.GetNetworkPerformanceCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.request.PerformanceRequest;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSlaResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.NetworkPerformanceResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.date;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.range;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class AirportPerformanceControllerTest {

    private static final PerformanceRequest REQUEST = PerformanceRequest.builder().from(date("2026-08-03")).to(date("2026-08-09")).build();
    private static final DateRangeParam RANGE = range("2026-08-03", "2026-08-09");

    @Mock
    private GetAirportSlasCommand getAirportSlasCommand;

    @Mock
    private GetNetworkPerformanceCommand getNetworkPerformanceCommand;

    @Mock
    private GetAirportPerformanceCommand getAirportPerformanceCommand;

    @InjectMocks
    private AirportPerformanceController controller;

    @Test
    @DisplayName("getAirportSlas returns the SLA definitions from the SLA command")
    void returnsSlas() {
        final List<AirportSlaResponse> slas = List.of(AirportSlaResponse.builder().airportCode("LGW").targetTurnMinutes(40).build());
        when(getAirportSlasCommand.execute(null)).thenReturn(slas);

        assertThat(controller.getAirportSlas()).isSameAs(slas);

        verify(getAirportSlasCommand).execute(null);
        verifyNoMoreInteractions(getAirportSlasCommand, getNetworkPerformanceCommand, getAirportPerformanceCommand);
    }

    @Test
    @DisplayName("getNetworkPerformance passes the requested date range to the network command")
    void returnsNetworkPerformance() {
        final NetworkPerformanceResponse response = NetworkPerformanceResponse.builder().build();
        when(getNetworkPerformanceCommand.execute(RANGE)).thenReturn(response);

        assertThat(controller.getNetworkPerformance(REQUEST)).isSameAs(response);

        verify(getNetworkPerformanceCommand).execute(RANGE);
        verifyNoMoreInteractions(getAirportSlasCommand, getNetworkPerformanceCommand, getAirportPerformanceCommand);
    }

    @Test
    @DisplayName("getAirportPerformance passes the airport code and date range to the airport command")
    void returnsAirportPerformance() {
        final AirportDateRangeParam param = AirportDateRangeParam.builder().airportCode("LGW").dateRange(RANGE).build();
        final AirportPerformanceResponse response = AirportPerformanceResponse.builder().build();
        when(getAirportPerformanceCommand.execute(param)).thenReturn(response);

        assertThat(controller.getAirportPerformance("LGW", REQUEST)).isSameAs(response);

        verify(getAirportPerformanceCommand).execute(param);
        verifyNoMoreInteractions(getAirportSlasCommand, getNetworkPerformanceCommand, getAirportPerformanceCommand);
    }
}
