package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportPerformance;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.AirportNotFoundException;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.PerformanceResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportPerformanceResponse;

@Component
@RequiredArgsConstructor
public class GetAirportPerformanceCommand implements Command<AirportDateRangeParam, AirportPerformanceResponse> {

    private final AirportSlaRepository airportSlaRepository;
    private final FindEvaluatedTurnsCommand findEvaluatedTurnsCommand;
    private final SummarisePerformanceCommand summarisePerformanceCommand;
    private final PerformanceResponseMapper performanceResponseMapper;

    @Override
    public AirportPerformanceResponse execute(final AirportDateRangeParam param) {
        requireKnownAirport(param.getAirportCode());
        final List<EvaluatedTurn> airportTurns = findTurnsAtAirport(param);
        final AirportPerformance airportPerformance = summariseAirport(param.getAirportCode(), airportTurns);
        return performanceResponseMapper.toAirportResponse(param.getDateRange(), airportPerformance);
    }

    private void requireKnownAirport(final String airportCode) {
        airportSlaRepository.findByAirportCode(airportCode).orElseThrow(() -> new AirportNotFoundException(airportCode));
    }

    private List<EvaluatedTurn> findTurnsAtAirport(final AirportDateRangeParam param) {
        return findEvaluatedTurnsCommand.execute(param.getDateRange()).stream()
                .filter(turn -> turn.getTurn().getAirportCode().equals(param.getAirportCode()))
                .toList();
    }

    private AirportPerformance summariseAirport(final String airportCode, final List<EvaluatedTurn> airportTurns) {
        return AirportPerformance.builder()
                .airportCode(airportCode)
                .summary(summarisePerformanceCommand.execute(airportTurns))
                .turns(airportTurns)
                .build();
    }
}
