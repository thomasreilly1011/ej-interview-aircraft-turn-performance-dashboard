package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportPerformance;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DailySummary;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.AirportSummaryResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.DailyPerformanceResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.NetworkPerformanceResponse;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.ROUND_TO_SCALE;

@Mapper(config = SharedMapperConfig.class, uses = {TurnResponseMapper.class, RoundingMapper.class})
public interface PerformanceResponseMapper {

    @Mapping(target = "from", source = "dateRange.from")
    @Mapping(target = "to", source = "dateRange.to")
    @Mapping(target = "airports", source = "airportPerformances")
    NetworkPerformanceResponse toNetworkResponse(DateRangeParam dateRange, List<AirportPerformance> airportPerformances);

    @Mapping(target = "from", source = "dateRange.from")
    @Mapping(target = "to", source = "dateRange.to")
    @Mapping(target = "summary", source = "airportPerformance")
    @Mapping(target = "turns", source = "airportPerformance.turns")
    AirportPerformanceResponse toAirportResponse(DateRangeParam dateRange, AirportPerformance airportPerformance);

    @Mapping(target = "turnCount", source = "summary.statistics.turnCount")
    @Mapping(target = "averageTurnMinutes", source = "summary.statistics.averageTurnMinutes", qualifiedByName = ROUND_TO_SCALE)
    @Mapping(target = "turnsMeetingSla", source = "summary.statistics.turnsMeetingSla")
    @Mapping(target = "turnsMissingSla", source = "summary.statistics.turnsMissingSla")
    @Mapping(target = "slaCompliancePercentage", source = "summary.statistics.slaCompliancePercentage", qualifiedByName = ROUND_TO_SCALE)
    @Mapping(target = "dailyPerformance", source = "summary.dailySummaries")
    AirportSummaryResponse toSummaryResponse(AirportPerformance airportPerformance);

    @Mapping(target = "turnCount", source = "statistics.turnCount")
    @Mapping(target = "averageTurnMinutes", source = "statistics.averageTurnMinutes", qualifiedByName = ROUND_TO_SCALE)
    @Mapping(target = "slaCompliancePercentage", source = "statistics.slaCompliancePercentage", qualifiedByName = ROUND_TO_SCALE)
    DailyPerformanceResponse toDailyResponse(DailySummary dailySummary);
}
