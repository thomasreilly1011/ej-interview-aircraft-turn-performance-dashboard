package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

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
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.DataStoreException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventState.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.model.service.EventType.AIRCRAFT_ARRIVAL;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.dateTime;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.row;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class TurnEventServiceImplTest {

    private static final List<TurnEventEntity> ROWS = List.of(row("e1", "LGW", "EZY1", AIRCRAFT_ARRIVAL, COMPLETED, "2026-08-03T06:00:00"));

    @Mock
    private TurnEventRepository turnEventRepository;

    @InjectMocks
    private TurnEventServiceImpl service;

    @Test
    @DisplayName("findFlightEventsBetween returns the repository's rows for the flight and times")
    void findsFlightEvents() {
        when(turnEventRepository.findByAirportCodeAndFlightNumberAndEventDateTimeBetween(
                "LGW", "EZY1", dateTime("2026-08-02T06:00:00"), dateTime("2026-08-04T06:00:00"))).thenReturn(ROWS);

        assertThat(service.findFlightEventsBetween("LGW", "EZY1", dateTime("2026-08-02T06:00:00"), dateTime("2026-08-04T06:00:00")))
                .isSameAs(ROWS);

        verify(turnEventRepository).findByAirportCodeAndFlightNumberAndEventDateTimeBetween(
                "LGW", "EZY1", dateTime("2026-08-02T06:00:00"), dateTime("2026-08-04T06:00:00"));
        verifyNoMoreInteractions(turnEventRepository);
    }

    @Test
    @DisplayName("saveAll passes the rows to the repository")
    void savesAll() {
        service.saveAll(ROWS);

        verify(turnEventRepository).saveAll(ROWS);
        verifyNoMoreInteractions(turnEventRepository);
    }

    @Test
    @DisplayName("saveAll wraps a repository failure in a DataStoreException naming the operation")
    void wrapsFailure() {
        final IllegalStateException failure = new IllegalStateException("down");
        doThrow(failure).when(turnEventRepository).saveAll(ROWS);

        assertThatThrownBy(() -> service.saveAll(ROWS))
                .isInstanceOf(DataStoreException.class)
                .hasMessage("Data store operation 'save turn events' failed")
                .hasCause(failure);

        verify(turnEventRepository).saveAll(ROWS);
        verifyNoMoreInteractions(turnEventRepository);
    }
}
