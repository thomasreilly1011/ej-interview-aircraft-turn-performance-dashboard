package org.treilly.ejinterviewaircraftturnperformancebackend.config.props;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.validation.annotation.Validated;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.EVENTS_PROPERTY_PREFIX;

@Data
@Validated
@ConfigurationProperties(EVENTS_PROPERTY_PREFIX)
public class EventSourceProperties {

    @NotNull
    private Resource location;
}
