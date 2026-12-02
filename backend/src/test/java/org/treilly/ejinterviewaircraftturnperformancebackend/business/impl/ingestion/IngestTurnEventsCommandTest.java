package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnEventRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.TurnEventEntityMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.model.service.TurnEvent;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnEventSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_DEPARTURE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.event;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.row;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class IngestTurnEventsCommandTest {

    private static final TurnEvent ARRIVAL = event("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00");
    private static final TurnEvent DEPARTURE = event("e2", "LGW", "EZY1", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T06:40:00");
    private static final List<TurnEventEntity> ROWS = List.of(
            row("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00"),
            row("e2", "LGW", "EZY1", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T06:40:00"));

    @Mock
    private TurnEventSource turnEventSource;

    @Mock
    private TurnEventEntityMapper turnEventEntityMapper;

    @Mock
    private TurnEventRepository turnEventRepository;

    @InjectMocks
    private IngestTurnEventsCommand command;

    @Test
    @DisplayName("execute stores each fetched event once, discarding repeats of an eventId, and returns the stored count")
    void ingestsDistinctEvents() {
        when(turnEventSource.fetchEvents()).thenReturn(List.of(ARRIVAL, DEPARTURE, ARRIVAL));
        when(turnEventEntityMapper.toEntities(List.of(ARRIVAL, DEPARTURE))).thenReturn(ROWS);

        assertThat(command.execute(null)).isEqualTo(2);

        verify(turnEventSource).fetchEvents();
        verify(turnEventEntityMapper).toEntities(List.of(ARRIVAL, DEPARTURE));
        verify(turnEventRepository).saveAll(ROWS);
        verifyNoMoreInteractions(turnEventSource, turnEventEntityMapper, turnEventRepository);
    }

    @Test
    @DisplayName("execute stores nothing and returns zero when the source has no events")
    void ingestsNothing() {
        when(turnEventSource.fetchEvents()).thenReturn(List.of());
        when(turnEventEntityMapper.toEntities(List.of())).thenReturn(List.of());

        assertThat(command.execute(null)).isZero();

        verify(turnEventSource).fetchEvents();
        verify(turnEventEntityMapper).toEntities(List.of());
        verify(turnEventRepository).saveAll(List.of());
        verifyNoMoreInteractions(turnEventSource, turnEventEntityMapper, turnEventRepository);
    }
}
