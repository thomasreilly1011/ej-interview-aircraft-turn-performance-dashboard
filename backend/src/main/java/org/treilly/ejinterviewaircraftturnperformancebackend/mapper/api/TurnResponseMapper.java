package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.TurnOperation;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.TurnOperationResponse;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.response.TurnResponse;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.ROUND_TO_SCALE;

@Mapper(config = SharedMapperConfig.class, uses = RoundingMapper.class)
public interface TurnResponseMapper {

    @Mapping(target = "flightNumber", source = "turn.flightNumber")
    @Mapping(target = "arrivalDateTime", source = "turn.arrivalDateTime")
    @Mapping(target = "departureDateTime", source = "turn.departureDateTime")
    @Mapping(target = "operations", source = "turn.operations")
    @Mapping(target = "totalTurnMinutes", qualifiedByName = ROUND_TO_SCALE)
    TurnResponse toResponse(EvaluatedTurn evaluatedTurn);

    List<TurnResponse> toResponses(List<EvaluatedTurn> evaluatedTurns);

    @Mapping(target = "durationMinutes", qualifiedByName = ROUND_TO_SCALE)
    TurnOperationResponse toResponse(TurnOperation turnOperation);
}
