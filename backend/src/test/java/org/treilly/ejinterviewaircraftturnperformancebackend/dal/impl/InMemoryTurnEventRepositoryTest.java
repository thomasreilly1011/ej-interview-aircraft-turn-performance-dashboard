package org.treilly.ejinterviewaircraftturnperformancebackend.dal.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEventEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.STARTED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_DEPARTURE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_UNLOADING;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.row;

@Tag("unit")
class InMemoryTurnEventRepositoryTest {

    private static final TurnEventEntity ARRIVAL = row("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00");
    private static final TurnEventEntity UNLOADING = row("e2", "LGW", "EZY1", AIRCRAFT_UNLOADING, STARTED, "2026-08-03T06:02:00");
    private static final TurnEventEntity DEPARTURE = row("e3", "LGW", "EZY1", AIRCRAFT_DEPARTURE, COMPLETED, "2026-08-03T06:40:00");

    private final InMemoryTurnEventRepository repository = new InMemoryTurnEventRepository();

    @Test
    @DisplayName("findByAirportCodeAndFlightNumberAndEventDateTimeBetween returns the flight's rows in time order, both bounds inclusive")
    void findsFlightRowsInclusivelyInTimeOrder() {
        repository.saveAll(List.of(DEPARTURE, ARRIVAL, UNLOADING));

        assertThat(find("LGW", "EZY1", "2026-08-03T06:00:00", "2026-08-03T06:40:00")).containsExactly(ARRIVAL, UNLOADING, DEPARTURE);
        assertThat(find("LGW", "EZY1", "2026-08-03T06:00:01", "2026-08-03T06:39:59")).containsExactly(UNLOADING);
    }

    @Test
    @DisplayName("findByAirportCodeAndFlightNumberAndEventDateTimeBetween ignores other flights and other airports")
    void filtersByAirportAndFlight() {
        final TurnEventEntity otherFlight = row("e4", "LGW", "EZY2", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00");
        final TurnEventEntity otherAirport = row("e5", "AMS", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00");
        repository.saveAll(List.of(ARRIVAL, otherFlight, otherAirport));

        assertThat(find("LGW", "EZY1", "2026-08-03T00:00:00", "2026-08-03T23:59:59")).containsExactly(ARRIVAL);
        assertThat(find("XXX", "EZY1", "2026-08-03T00:00:00", "2026-08-03T23:59:59")).isEmpty();
    }

    @Test
    @DisplayName("findByAirportCodeAndFlightNumberAndEventDateTimeBetween keeps every row sharing one timestamp")
    void keepsRowsAtSameTime() {
        final TurnEventEntity unloadingCompleted = row("e4", "LGW", "EZY1", AIRCRAFT_UNLOADING, COMPLETED, "2026-08-03T06:02:00");
        repository.saveAll(List.of(UNLOADING, unloadingCompleted));

        assertThat(find("LGW", "EZY1", "2026-08-03T06:02:00", "2026-08-03T06:02:00")).containsExactly(UNLOADING, unloadingCompleted);
    }

    @Test
    @DisplayName("saveAll keeps one row per eventId and re-indexes a replaced row under its new time")
    void upsertsAndReindexesByEventId() {
        final TurnEventEntity movedArrival = row("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T07:00:00");
        repository.saveAll(List.of(ARRIVAL, DEPARTURE));
        repository.saveAll(List.of(movedArrival));

        assertThat(find("LGW", "EZY1", "2026-08-03T00:00:00", "2026-08-03T23:59:59")).containsExactly(DEPARTURE, movedArrival);
        assertThat(find("LGW", "EZY1", "2026-08-03T06:00:00", "2026-08-03T06:00:00")).isEmpty();
    }

    private List<TurnEventEntity> find(final String airport, final String flight, final String from, final String to) {
        return repository.findByAirportCodeAndFlightNumberAndEventDateTimeBetween(airport, flight, dateTime(from), dateTime(to));
    }
}
