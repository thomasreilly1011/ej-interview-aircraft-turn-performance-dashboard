package org.treilly.ejinterviewaircraftturnperformancebackend.dal.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;

@Repository
public class InMemoryTurnEventRepository implements TurnEventRepository {

    private final Map<String, TurnEventEntity> rowsByEventId = new LinkedHashMap<>();

    @Override
    public synchronized List<TurnEventEntity> findAll() {
        return List.copyOf(rowsByEventId.values());
    }

    @Override
    public synchronized void saveAll(final List<TurnEventEntity> turnEvents) {
        turnEvents.forEach(row -> rowsByEventId.put(row.getEventId(), row));
    }
}
