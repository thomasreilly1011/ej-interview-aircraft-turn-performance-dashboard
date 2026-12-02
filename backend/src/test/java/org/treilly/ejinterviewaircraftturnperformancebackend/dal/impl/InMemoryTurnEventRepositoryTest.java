package org.treilly.ejinterviewaircraftturnperformancebackend.dal.api;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_DEPARTURE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.row;

@Tag("unit")
class InMemoryTurnEventRepositoryTest {

    private static final TurnEventEntity ARRIVAL = row("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00");
    private static final TurnEventEntity DEPARTURE = row("e2", "LGW", "EZY1", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T06:40:00");

    private final InMemoryTurnEventRepository repository = new InMemoryTurnEventRepository();

    @Test
    @DisplayName("findAll returns saved rows in the order they were saved")
    void returnsSavedRowsInOrder() {
        repository.saveAll(List.of(ARRIVAL, DEPARTURE));

        assertThat(repository.findAll()).containsExactly(ARRIVAL, DEPARTURE);
    }

    @Test
    @DisplayName("saveAll keeps one row per eventId, like a primary key upsert")
    void upsertsByEventId() {
        final TurnEventEntity correctedArrival = row("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:01:00");
        repository.saveAll(List.of(ARRIVAL, DEPARTURE));
        repository.saveAll(List.of(correctedArrival));

        assertThat(repository.findAll()).containsExactly(correctedArrival, DEPARTURE);
    }

    @Test
    @DisplayName("findAll returns an unmodifiable snapshot of the table")
    void returnsUnmodifiableSnapshot() {
        repository.saveAll(List.of(ARRIVAL));

        assertThatThrownBy(() -> repository.findAll().add(DEPARTURE)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(repository.findAll()).containsExactly(ARRIVAL);
    }
}
