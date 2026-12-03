package org.treilly.ejinterviewaircraftturnperformancebackend.dal.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.IN_PROGRESS;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.date;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.turnRow;

@Tag("unit")
class InMemoryTurnRepositoryTest {

    private static final TurnEntity LGW_DAY_ONE = turnRow("LGW", "EZY1", "2026-08-03T06:00:00", COMPLETED);
    private static final TurnEntity AMS_DAY_ONE = turnRow("AMS", "EZY1", "2026-08-03T06:00:00", COMPLETED);
    private static final TurnEntity LGW_DAY_TWO = turnRow("LGW", "EZY1", "2026-08-04T06:00:00", COMPLETED);
    private static final TurnEntity LGW_IN_PROGRESS = turnRow("LGW", "EZY2", "2026-08-04T05:00:00", IN_PROGRESS);

    private final InMemoryTurnRepository repository = new InMemoryTurnRepository();

    @Test
    @DisplayName("findByStatusAndArrivalDateBetween returns rows of the status arriving on inclusive dates, ordered by arrival, airport and flight")
    void findsByStatusAndDatesInArrivalOrder() {
        replaceAll(LGW_DAY_TWO, LGW_IN_PROGRESS, LGW_DAY_ONE, AMS_DAY_ONE);

        assertThat(repository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-03"), date("2026-08-04")))
                .containsExactly(AMS_DAY_ONE, LGW_DAY_ONE, LGW_DAY_TWO);
        assertThat(repository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-04"), date("2026-08-04")))
                .containsExactly(LGW_DAY_TWO);
        assertThat(repository.findByStatusAndArrivalDateBetween(IN_PROGRESS, date("2026-08-03"), date("2026-08-04")))
                .containsExactly(LGW_IN_PROGRESS);
        assertThat(repository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-05"), date("2026-08-09"))).isEmpty();
    }

    @Test
    @DisplayName("findByStatusAndAirportCodeAndArrivalDateBetween returns only the airport's rows of the status")
    void findsByAirport() {
        replaceAll(LGW_DAY_ONE, AMS_DAY_ONE, LGW_IN_PROGRESS);

        assertThat(repository.findByStatusAndAirportCodeAndArrivalDateBetween(COMPLETED, "LGW", date("2026-08-03"), date("2026-08-04")))
                .containsExactly(LGW_DAY_ONE);
        assertThat(repository.findByStatusAndAirportCodeAndArrivalDateBetween(COMPLETED, "lgw", date("2026-08-03"), date("2026-08-04")))
                .isEmpty();
    }

    @Test
    @DisplayName("replace deletes the flight's rows arriving within the inclusive times and inserts the new rows")
    void replacesFlightRowsInRange() {
        final TurnEntity completedDayTwo = turnRow("LGW", "EZY2", "2026-08-04T05:00:00", COMPLETED);
        replaceAll(LGW_IN_PROGRESS, LGW_DAY_TWO);

        repository.replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween("LGW", "EZY2",
                dateTime("2026-08-04T05:00:00"), dateTime("2026-08-04T05:00:00"), List.of(completedDayTwo));

        assertThat(repository.findByStatusAndArrivalDateBetween(IN_PROGRESS, date("2026-08-04"), date("2026-08-04"))).isEmpty();
        assertThat(repository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-04"), date("2026-08-04")))
                .containsExactly(completedDayTwo, LGW_DAY_TWO);
    }

    @Test
    @DisplayName("replace keeps rows of other flights, other airports and arrivals outside the times")
    void keepsRowsOutsideReplacement() {
        replaceAll(LGW_DAY_ONE, AMS_DAY_ONE, LGW_DAY_TWO, LGW_IN_PROGRESS);

        repository.replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween("LGW", "EZY1",
                dateTime("2026-08-03T06:00:01"), dateTime("2026-08-04T05:59:59"), List.of());

        assertThat(repository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-03"), date("2026-08-04")))
                .containsExactly(AMS_DAY_ONE, LGW_DAY_ONE, LGW_DAY_TWO);
        assertThat(repository.findByStatusAndArrivalDateBetween(IN_PROGRESS, date("2026-08-04"), date("2026-08-04")))
                .containsExactly(LGW_IN_PROGRESS);
    }

    @Test
    @DisplayName("replace upserts a row by airport, flight and arrival even when the replaced range misses it")
    void upsertsByTurnKey() {
        final TurnEntity completedDayOne = turnRow("LGW", "EZY1", "2026-08-03T06:00:00", COMPLETED);
        completedDayOne.setTotalTurnMinutes(41.0);
        replaceAll(LGW_DAY_ONE);

        repository.replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween("LGW", "EZY1",
                dateTime("2026-08-09T00:00:00"), dateTime("2026-08-09T00:00:00"), List.of(completedDayOne));

        assertThat(repository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-03"), date("2026-08-03")))
                .containsExactly(completedDayOne);
    }

    private void replaceAll(final TurnEntity... rows) {
        for (final TurnEntity row : rows) {
            repository.replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween(row.getAirportCode(), row.getFlightNumber(),
                    row.getArrivalDateTime(), row.getArrivalDateTime(), List.of(row));
        }
    }
}
