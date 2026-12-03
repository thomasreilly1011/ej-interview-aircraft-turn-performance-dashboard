package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.AirportSlaService;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.AirportSlaResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSlaResponse;

@Component
@RequiredArgsConstructor
public class GetAirportSlasCommand implements Command<Void, List<AirportSlaResponse>> {

    private final AirportSlaService airportSlaService;
    private final AirportSlaResponseMapper airportSlaResponseMapper;

    @Override
    public List<AirportSlaResponse> execute(final Void param) {
        return airportSlaResponseMapper.toResponses(airportSlaService.findAll());
    }
}
