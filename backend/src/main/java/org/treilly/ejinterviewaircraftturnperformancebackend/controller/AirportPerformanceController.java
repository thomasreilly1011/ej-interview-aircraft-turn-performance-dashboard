package org.treilly.ejinterviewaircraftturnperformancebackend.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance.GetAirportPerformanceCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance.GetAirportSlasCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance.GetNetworkPerformanceCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.request.PerformanceRequest;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSlaResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.NetworkPerformanceResponse;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.AIRPORTS_PATH;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.AIRPORT_PERFORMANCE_PATH;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.NETWORK_PERFORMANCE_PATH;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.SLAS_PATH;

@RestController
@RequestMapping(AIRPORTS_PATH)
@RequiredArgsConstructor
public class AirportPerformanceController {

    private final GetAirportSlasCommand getAirportSlasCommand;
    private final GetNetworkPerformanceCommand getNetworkPerformanceCommand;
    private final GetAirportPerformanceCommand getAirportPerformanceCommand;

    @GetMapping(SLAS_PATH)
    public List<AirportSlaResponse> getAirportSlas() {
        return getAirportSlasCommand.execute(null);
    }

    @GetMapping(NETWORK_PERFORMANCE_PATH)
    public NetworkPerformanceResponse getNetworkPerformance(@Valid @ModelAttribute final PerformanceRequest request) {
        return getNetworkPerformanceCommand.execute(toDateRange(request));
    }

    @GetMapping(AIRPORT_PERFORMANCE_PATH)
    public AirportPerformanceResponse getAirportPerformance(@PathVariable final String airportCode,
                                                            @Valid @ModelAttribute final PerformanceRequest request) {
        return getAirportPerformanceCommand.execute(AirportDateRangeParam.builder()
                .airportCode(airportCode)
                .dateRange(toDateRange(request))
                .build());
    }

    private DateRangeParam toDateRange(final PerformanceRequest request) {
        return DateRangeParam.builder().from(request.getFrom()).to(request.getTo()).build();
    }
}
