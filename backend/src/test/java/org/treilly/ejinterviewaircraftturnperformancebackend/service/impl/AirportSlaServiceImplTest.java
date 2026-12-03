package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.DataStoreException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.sla;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class AirportSlaServiceImplTest {

    private static final List<AirportSlaEntity> SLAS = List.of(sla("LGW", 40));

    @Mock
    private AirportSlaRepository airportSlaRepository;

    @InjectMocks
    private AirportSlaServiceImpl service;

    @Test
    @DisplayName("findAll returns every SLA row from the repository")
    void findsAll() {
        when(airportSlaRepository.findAll()).thenReturn(SLAS);

        assertThat(service.findAll()).isSameAs(SLAS);

        verify(airportSlaRepository).findAll();
        verifyNoMoreInteractions(airportSlaRepository);
    }

    @Test
    @DisplayName("findByAirportCode returns the repository's result for the airport")
    void findsByAirportCode() {
        when(airportSlaRepository.findByAirportCode("LGW")).thenReturn(Optional.of(sla("LGW", 40)));

        assertThat(service.findByAirportCode("LGW")).contains(sla("LGW", 40));

        verify(airportSlaRepository).findByAirportCode("LGW");
        verifyNoMoreInteractions(airportSlaRepository);
    }

    @Test
    @DisplayName("saveAll passes the rows to the repository")
    void savesAll() {
        service.saveAll(SLAS);

        verify(airportSlaRepository).saveAll(SLAS);
        verifyNoMoreInteractions(airportSlaRepository);
    }

    @Test
    @DisplayName("findAll wraps a repository failure in a DataStoreException naming the operation")
    void wrapsQueryFailure() {
        final IllegalStateException failure = new IllegalStateException("down");
        when(airportSlaRepository.findAll()).thenThrow(failure);

        assertThatThrownBy(service::findAll)
                .isInstanceOf(DataStoreException.class)
                .hasMessage("Data store operation 'find all airport SLAs' failed")
                .hasCause(failure);

        verify(airportSlaRepository).findAll();
        verifyNoMoreInteractions(airportSlaRepository);
    }

    @Test
    @DisplayName("saveAll wraps a repository failure in a DataStoreException naming the operation")
    void wrapsCommandFailure() {
        final IllegalStateException failure = new IllegalStateException("down");
        doThrow(failure).when(airportSlaRepository).saveAll(SLAS);

        assertThatThrownBy(() -> service.saveAll(SLAS))
                .isInstanceOf(DataStoreException.class)
                .hasMessage("Data store operation 'save airport SLAs' failed")
                .hasCause(failure);

        verify(airportSlaRepository).saveAll(SLAS);
        verifyNoMoreInteractions(airportSlaRepository);
    }
}
