package org.treilly.ejinterviewaircraftturnperformancebackend.dal.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.sla;

@Tag("unit")
class InMemoryAirportSlaRepositoryTest {

    private final InMemoryAirportSlaRepository repository = new InMemoryAirportSlaRepository();

    @Test
    @DisplayName("findAll returns saved rows in the order they were saved")
    void returnsSavedRowsInOrder() {
        repository.saveAll(List.of(sla("LGW", 40), sla("AMS", 45)));

        assertThat(repository.findAll()).containsExactly(sla("LGW", 40), sla("AMS", 45));
    }

    @Test
    @DisplayName("findAll returns an empty list before anything is saved")
    void returnsEmptyWhenNothingSaved() {
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("findByAirportCode returns the row for a saved airport code")
    void findsSavedAirport() {
        repository.saveAll(List.of(sla("LGW", 40)));

        assertThat(repository.findByAirportCode("LGW")).contains(sla("LGW", 40));
    }

    @Test
    @DisplayName("findByAirportCode is case-sensitive and empty for codes that were never saved")
    void doesNotFindUnknownAirport() {
        repository.saveAll(List.of(sla("LGW", 40)));

        assertThat(repository.findByAirportCode("lgw")).isEmpty();
        assertThat(repository.findByAirportCode("XXX")).isEmpty();
    }

    @Test
    @DisplayName("saveAll replaces the row with the same airport code, like a primary key upsert")
    void upsertsByAirportCode() {
        repository.saveAll(List.of(sla("LGW", 40)));
        repository.saveAll(List.of(sla("LGW", 42)));

        assertThat(repository.findAll()).containsExactly(sla("LGW", 42));
    }
}
