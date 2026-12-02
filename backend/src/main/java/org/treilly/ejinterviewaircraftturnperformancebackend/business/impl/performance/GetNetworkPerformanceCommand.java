package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportPerformance;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.PerformanceResponseMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.NetworkPerformanceResponse;

@Component
@RequiredArgsConstructor
public class GetNetworkPerformanceCommand implements Command<DateRangeParam, NetworkPerformanceResponse> {

    private final FindEvaluatedTurnsCommand findEvaluatedTurnsCommand;
    private final SummarisePerformanceCommand summarisePerformanceCommand;
    private final PerformanceResponseMapper performanceResponseMapper;

    @Override
    public NetworkPerformanceResponse execute(final DateRangeParam dateRange) {
        final List<EvaluatedTurn> evaluatedTurns = findEvaluatedTurnsAcrossNetwork(dateRange);
        final List<AirportPerformance> airportPerformances = summariseEachAirport(evaluatedTurns);
        return performanceResponseMapper.toNetworkResponse(dateRange, airportPerformances);
    }

    private List<EvaluatedTurn> findEvaluatedTurnsAcrossNetwork(final DateRangeParam dateRange) {
        return findEvaluatedTurnsCommand.execute(AirportDateRangeParam.builder().dateRange(dateRange).build());
    }

    private List<AirportPerformance> summariseEachAirport(final List<EvaluatedTurn> evaluatedTurns) {
        return groupByAirport(evaluatedTurns).entrySet().stream()
                .map(airport -> summariseAirport(airport.getKey(), airport.getValue()))
                .toList();
    }

    private Map<String, List<EvaluatedTurn>> groupByAirport(final List<EvaluatedTurn> evaluatedTurns) {
        return evaluatedTurns.stream()
                .collect(Collectors.groupingBy(turn -> turn.getTurn().getAirportCode(), TreeMap::new, Collectors.toList()));
    }

    private AirportPerformance summariseAirport(final String airportCode, final List<EvaluatedTurn> airportTurns) {
        return AirportPerformance.builder()
                .airportCode(airportCode)
                .summary(summarisePerformanceCommand.execute(airportTurns))
                .turns(airportTurns)
                .build();
    }
}
