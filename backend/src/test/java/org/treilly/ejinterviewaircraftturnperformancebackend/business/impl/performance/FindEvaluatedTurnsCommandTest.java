package org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.performance;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.AirportDateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.DateRangeParam;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.api.EvaluatedTurn;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnEntity;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.InvalidDateRangeException;
import org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api.TurnEntityMapper;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.TurnService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.TurnStatus.COMPLETED;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.date;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.evaluatedTurn;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.range;
import static org.treilly.ejinterviewaircraftturnperformancebackend.support.TestData.turnRow;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class FindEvaluatedTurnsCommandTest {

    private static final DateRangeParam WEEK = range("2026-08-03", "2026-08-09");
    private static final List<TurnEntity> ROWS = List.of(turnRow("LGW", "EZY1", "2026-08-03T06:00:00", COMPLETED));
    private static final List<EvaluatedTurn> TURNS = List.of(evaluatedTurn("LGW", "2026-08-03T06:00:00", 40.0, true));

    @Mock
    private TurnService turnService;

    @Mock
    private TurnEntityMapper turnEntityMapper;

    @InjectMocks
    private FindEvaluatedTurnsCommand command;

    @Test
    @DisplayName("execute finds completed turns across the network when no airport is given and maps them to evaluated turns")
    void findsNetworkTurns() {
        when(turnService.findByStatusArrivingBetween(COMPLETED, date("2026-08-03"), date("2026-08-09"))).thenReturn(ROWS);
        when(turnEntityMapper.toEvaluatedTurns(ROWS)).thenReturn(TURNS);

        assertThat(command.execute(param(null, WEEK))).isSameAs(TURNS);

        verify(turnService).findByStatusArrivingBetween(COMPLETED, date("2026-08-03"), date("2026-08-09"));
        verify(turnEntityMapper).toEvaluatedTurns(ROWS);
        verifyNoMoreInteractions(turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute finds only the given airport's completed turns and maps them to evaluated turns")
    void findsAirportTurns() {
        when(turnService.findByStatusAtAirportArrivingBetween(COMPLETED, "LGW", date("2026-08-03"), date("2026-08-09"))).thenReturn(ROWS);
        when(turnEntityMapper.toEvaluatedTurns(ROWS)).thenReturn(TURNS);

        assertThat(command.execute(param("LGW", WEEK))).isSameAs(TURNS);

        verify(turnService).findByStatusAtAirportArrivingBetween(COMPLETED, "LGW", date("2026-08-03"), date("2026-08-09"));
        verify(turnEntityMapper).toEvaluatedTurns(ROWS);
        verifyNoMoreInteractions(turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute accepts a single-day range where 'from' equals 'to'")
    void acceptsSingleDay() {
        when(turnService.findByStatusArrivingBetween(COMPLETED, date("2026-08-05"), date("2026-08-05"))).thenReturn(List.of());
        when(turnEntityMapper.toEvaluatedTurns(List.of())).thenReturn(List.of());

        assertThat(command.execute(param(null, range("2026-08-05", "2026-08-05")))).isEmpty();

        verify(turnService).findByStatusArrivingBetween(COMPLETED, date("2026-08-05"), date("2026-08-05"));
        verify(turnEntityMapper).toEvaluatedTurns(List.of());
        verifyNoMoreInteractions(turnService, turnEntityMapper);
    }

    @Test
    @DisplayName("execute rejects a range where 'from' is after 'to' before reading any data")
    void rejectsReversedRange() {
        assertThatThrownBy(() -> command.execute(param("LGW", range("2026-08-09", "2026-08-03"))))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessage("'from' (2026-08-09) must not be after 'to' (2026-08-03)");

        verifyNoMoreInteractions(turnService, turnEntityMapper);
    }

    private AirportDateRangeParam param(final String airportCode, final DateRangeParam dateRange) {
        return AirportDateRangeParam.builder().airportCode(airportCode).dateRange(dateRange).build();
    }
}
