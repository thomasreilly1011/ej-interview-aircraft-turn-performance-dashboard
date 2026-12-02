package org.treilly.ejinterviewaircraftturnperformancebackend.exception;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class ExceptionMessageTest {

    @Test
    @DisplayName("InvalidDateRangeException names both dates in its message")
    void describesInvalidDateRange() {
        assertThat(new InvalidDateRangeException(LocalDate.parse("2026-08-09"), LocalDate.parse("2026-08-03")))
                .hasMessage("'from' (2026-08-09) must not be after 'to' (2026-08-03)");
    }

    @Test
    @DisplayName("AirportNotFoundException names the unknown airport code in its message")
    void describesAirportNotFound() {
        assertThat(new AirportNotFoundException("XXX"))
                .hasMessage("No airport with an SLA definition exists for code 'XXX'");
    }
}
