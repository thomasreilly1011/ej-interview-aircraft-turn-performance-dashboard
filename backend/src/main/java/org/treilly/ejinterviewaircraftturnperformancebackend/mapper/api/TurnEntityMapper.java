package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.Turn;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.COMPLETED_STATUS;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.IN_PROGRESS_STATUS;

@Mapper(config = SharedMapperConfig.class)
public interface TurnEntityMapper {

    @Mapping(target = "airportCode", source = "turn.airportCode")
    @Mapping(target = "flightNumber", source = "turn.flightNumber")
    @Mapping(target = "arrivalDateTime", source = "turn.arrivalDateTime")
    @Mapping(target = "departureDateTime", source = "turn.departureDateTime")
    @Mapping(target = "operations", source = "turn.operations")
    @Mapping(target = "status", constant = COMPLETED_STATUS)
    TurnEntity toCompletedEntity(EvaluatedTurn evaluatedTurn);

    @Mapping(target = "status", constant = IN_PROGRESS_STATUS)
    @Mapping(target = "totalTurnMinutes", ignore = true)
    @Mapping(target = "metSla", ignore = true)
    TurnEntity toInProgressEntity(Turn turn, Integer slaTargetMinutes);

    @Mapping(target = "turn", source = ".")
    EvaluatedTurn toEvaluatedTurn(TurnEntity turnEntity);

    Turn toTurn(TurnEntity turnEntity);

    List<EvaluatedTurn> toEvaluatedTurns(List<TurnEntity> turnEntities);
}
