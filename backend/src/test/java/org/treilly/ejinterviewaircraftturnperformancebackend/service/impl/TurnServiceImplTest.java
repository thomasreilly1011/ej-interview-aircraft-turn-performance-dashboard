package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.TurnRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.DataStoreException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.date;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.turnRow;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class TurnServiceImplTest {

    private static final List<TurnEntity> ROWS = List.of(turnRow("LGW", "EZY1", "2026-08-03T06:00:00", COMPLETED));

    @Mock
    private TurnRepository turnRepository;

    @InjectMocks
    private TurnServiceImpl service;

    @Test
    @DisplayName("findByStatusArrivingBetween returns the repository's rows for the status and dates")
    void findsByStatus() {
        when(turnRepository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-03"), date("2026-08-09"))).thenReturn(ROWS);

        assertThat(service.findByStatusArrivingBetween(COMPLETED, date("2026-08-03"), date("2026-08-09"))).isSameAs(ROWS);

        verify(turnRepository).findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-03"), date("2026-08-09"));
        verifyNoMoreInteractions(turnRepository);
    }

    @Test
    @DisplayName("findByStatusAtAirportArrivingBetween returns the repository's rows for the status, airport and dates")
    void findsByStatusAndAirport() {
        when(turnRepository.findByStatusAndAirportCodeAndArrivalDateBetween(COMPLETED, "LGW", date("2026-08-03"), date("2026-08-09")))
                .thenReturn(ROWS);

        assertThat(service.findByStatusAtAirportArrivingBetween(COMPLETED, "LGW", date("2026-08-03"), date("2026-08-09"))).isSameAs(ROWS);

        verify(turnRepository).findByStatusAndAirportCodeAndArrivalDateBetween(COMPLETED, "LGW", date("2026-08-03"), date("2026-08-09"));
        verifyNoMoreInteractions(turnRepository);
    }

    @Test
    @DisplayName("replaceFlightTurnsArrivingBetween passes the flight, times and rows to the repository")
    void replacesFlightTurns() {
        service.replaceFlightTurnsArrivingBetween("LGW", "EZY1", dateTime("2026-08-02T06:00:00"), dateTime("2026-08-03T06:40:00"), ROWS);

        verify(turnRepository).replaceByAirportCodeAndFlightNumberAndArrivalDateTimeBetween(
                "LGW", "EZY1", dateTime("2026-08-02T06:00:00"), dateTime("2026-08-03T06:40:00"), ROWS);
        verifyNoMoreInteractions(turnRepository);
    }

    @Test
    @DisplayName("findByStatusArrivingBetween wraps a repository failure in a DataStoreException naming the operation")
    void wrapsFailure() {
        final IllegalStateException failure = new IllegalStateException("down");
        when(turnRepository.findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-03"), date("2026-08-09"))).thenThrow(failure);

        assertThatThrownBy(() -> service.findByStatusArrivingBetween(COMPLETED, date("2026-08-03"), date("2026-08-09")))
                .isInstanceOf(DataStoreException.class)
                .hasMessage("Data store operation 'find turns by status arriving between dates' failed")
                .hasCause(failure);

        verify(turnRepository).findByStatusAndArrivalDateBetween(COMPLETED, date("2026-08-03"), date("2026-08-09"));
        verifyNoMoreInteractions(turnRepository);
    }
}
