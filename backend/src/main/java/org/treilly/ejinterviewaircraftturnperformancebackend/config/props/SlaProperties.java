package org.treilly.ejinterviewaircraftturnperformancebackend.config.props;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.entity.AirportSlaEntity;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.SLA_PROPERTY_PREFIX;

@Data
@Validated
@ConfigurationProperties(SLA_PROPERTY_PREFIX)
public class SlaProperties {

    @NotEmpty
    private List<@Valid AirportSlaEntity> airports = new ArrayList<>();
}
