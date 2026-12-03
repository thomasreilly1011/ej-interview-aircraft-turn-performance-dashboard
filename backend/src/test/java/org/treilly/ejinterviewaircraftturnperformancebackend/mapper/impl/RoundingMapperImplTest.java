package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class RoundingMapperImplTest {

    private final RoundingMapperImpl mapper = new RoundingMapperImpl();

    @DisplayName("roundToScale rounds half up to one decimal place")
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"35.45, 35.5", "35.44, 35.4", "85.71428571, 85.7", "66.66666667, 66.7", "34.0, 34.0", "0.0, 0.0"})
    void roundsHalfUpToOneDecimal(final double value, final double expected) {
        assertThat(mapper.roundToScale(value)).isEqualTo(expected);
    }
}
