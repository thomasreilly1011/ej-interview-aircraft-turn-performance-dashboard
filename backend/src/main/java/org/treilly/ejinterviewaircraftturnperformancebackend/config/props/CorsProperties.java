package org.treilly.ejinterviewaircraftturnperformancebackend.config.props;

import jakarta.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.CORS_PROPERTY_PREFIX;

@Data
@Validated
@ConfigurationProperties(CORS_PROPERTY_PREFIX)
public class CorsProperties {

    @NotEmpty
    private List<String> allowedOrigins = new ArrayList<>();
}
