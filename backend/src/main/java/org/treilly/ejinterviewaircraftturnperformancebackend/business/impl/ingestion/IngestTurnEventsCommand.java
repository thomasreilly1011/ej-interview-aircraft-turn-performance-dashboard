package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.ingestion;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.Command;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.TurnEventEntityMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.TurnEvent;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventService;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventSource;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.EVENTS_INGESTED;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestTurnEventsCommand implements Command<Void, Integer> {

    private final TurnEventSource turnEventSource;
    private final TurnEventEntityMapper turnEventEntityMapper;
    private final TurnEventService turnEventService;
    private final ProjectTurnsCommand projectTurnsCommand;

    @Override
    public Integer execute(final Void param) {
        final List<TurnEvent> receivedEvents = turnEventSource.fetchEvents();
        final List<TurnEventEntity> newEvents = turnEventEntityMapper.toEntities(discardDuplicates(receivedEvents));
        turnEventService.saveAll(newEvents);
        final int projectedTurns = projectTurnsCommand.execute(newEvents);
        return reportIngested(newEvents.size(), receivedEvents.size(), projectedTurns);
    }

    private List<TurnEvent> discardDuplicates(final List<TurnEvent> turnEvents) {
        return List.copyOf(turnEvents.stream()
                .collect(Collectors.toMap(TurnEvent::getEventId, Function.identity(), (first, duplicate) -> first, LinkedHashMap::new))
                .values());
    }

    private int reportIngested(final int ingestedCount, final int receivedCount, final int projectedTurns) {
        log.info(EVENTS_INGESTED, ingestedCount, receivedCount - ingestedCount, projectedTurns);
        return ingestedCount;
    }
}
