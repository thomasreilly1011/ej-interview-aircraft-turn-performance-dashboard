package org.treilly.ejinterviewaircraftturnperformancebackend.config.props;

import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.PROJECTION_PROPERTY_PREFIX;

@Data
@Validated
@ConfigurationProperties(PROJECTION_PROPERTY_PREFIX)
public class ProjectionProperties {

    @NotNull
    @DurationMin(nanos = 1)
    private Duration lookback = Duration.ofHours(24);

    @NotNull
    @DurationMin(nanos = 1)
    private Duration lookahead = Duration.ofHours(24);
}
