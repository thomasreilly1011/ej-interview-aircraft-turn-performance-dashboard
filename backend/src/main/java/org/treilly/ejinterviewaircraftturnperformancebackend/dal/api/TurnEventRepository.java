package org.treilly.ejinterviewaircraftturnperformancebackend.dal.api;

import java.util.List;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;

public interface TurnEventRepository {

    List<TurnEventEntity> findAll();

    void saveAll(List<TurnEventEntity> turnEvents);
}
