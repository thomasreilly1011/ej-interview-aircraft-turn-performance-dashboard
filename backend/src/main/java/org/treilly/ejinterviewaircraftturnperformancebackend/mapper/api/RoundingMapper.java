package org.treilly.ejinterviewaircraftturnperformancebackend.mapper.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.DECIMAL_SCALE;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.ROUND_TO_SCALE;

@Mapper(config = SharedMapperConfig.class)
public interface RoundingMapper {

    @Named(ROUND_TO_SCALE)
    default double roundToScale(final double value) {
        return BigDecimal.valueOf(value).setScale(DECIMAL_SCALE, RoundingMode.HALF_UP).doubleValue();
    }
}
