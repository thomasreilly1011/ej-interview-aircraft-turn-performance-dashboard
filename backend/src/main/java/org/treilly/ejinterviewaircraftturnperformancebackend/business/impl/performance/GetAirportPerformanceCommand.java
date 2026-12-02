package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportPerformance;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.AirportNotFoundException;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.PerformanceResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.AirportSlaService;

@Component
@RequiredArgsConstructor
public class GetAirportPerformanceCommand implements Command<AirportDateRangeParam, AirportPerformanceResponse> {

    private final AirportSlaService airportSlaService;
    private final FindEvaluatedTurnsCommand findEvaluatedTurnsCommand;
    private final SummarisePerformanceCommand summarisePerformanceCommand;
    private final PerformanceResponseMapper performanceResponseMapper;

    @Override
    public AirportPerformanceResponse execute(final AirportDateRangeParam param) {
        requireKnownAirport(param.getAirportCode());
        final List<EvaluatedTurn> airportTurns = findEvaluatedTurnsCommand.execute(param);
        final AirportPerformance airportPerformance = summariseAirport(param.getAirportCode(), airportTurns);
        return performanceResponseMapper.toAirportResponse(param.getDateRange(), airportPerformance);
    }

    private void requireKnownAirport(final String airportCode) {
        airportSlaService.findByAirportCode(airportCode).orElseThrow(() -> new AirportNotFoundException(airportCode));
    }

    private AirportPerformance summariseAirport(final String airportCode, final List<EvaluatedTurn> airportTurns) {
        return AirportPerformance.builder()
                .airportCode(airportCode)
                .summary(summarisePerformanceCommand.execute(airportTurns))
                .turns(airportTurns)
                .build();
    }
}
