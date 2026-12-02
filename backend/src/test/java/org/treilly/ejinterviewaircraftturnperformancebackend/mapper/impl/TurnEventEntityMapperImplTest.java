package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.STARTED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_CLEANING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.event;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.row;

@Tag("unit")
class TurnEventEntityMapperImplTest {

    private final TurnEventEntityMapperImpl mapper = new TurnEventEntityMapperImpl();

    @Test
    @DisplayName("toEntities copies every field of each received event into a repository row, keeping order")
    void mapsEventsToRows() {
        assertThat(mapper.toEntities(List.of(
                event("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00"),
                event("e2", "LGW", "EZY1", AIRCRAFT_CLEANING, STARTED, "2026-08-03T06:11:00"))))
                .containsExactly(
                        row("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00"),
                        row("e2", "LGW", "EZY1", AIRCRAFT_CLEANING, STARTED, "2026-08-03T06:11:00"));
    }
}
