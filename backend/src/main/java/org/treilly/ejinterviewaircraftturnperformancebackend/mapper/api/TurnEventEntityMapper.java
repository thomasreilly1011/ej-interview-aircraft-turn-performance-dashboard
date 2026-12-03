package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api;

import java.util.List;
import org.mapstruct.Mapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.TurnEvent;

@Mapper(config = SharedMapperConfig.class)
public interface TurnEventEntityMapper {

    TurnEventEntity toEntity(TurnEvent turnEvent);

    List<TurnEventEntity> toEntities(List<TurnEvent> turnEvents);
}
