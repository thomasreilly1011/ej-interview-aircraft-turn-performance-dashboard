package org.treilly.ejinterviewaircraftturnperformancebackend.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.treilly.ejinterviewaircraftturnperformancebackend.config.props.SlaProperties;
import org.treilly.ejinterviewaircraftturnperformancebackend.service.api.AirportSlaService;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.SLA_SEED_ORDER;
import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.SLAS_SEEDED;

@Slf4j
@Configuration
public class SlaSeedConfig {

    @Bean
    @Order(SLA_SEED_ORDER)
    public ApplicationRunner seedAirportSlas(final SlaProperties slaProperties, final AirportSlaService airportSlaService) {
        return arguments -> {
            airportSlaService.saveAll(slaProperties.getAirports());
            log.info(SLAS_SEEDED, slaProperties.getAirports().size());
        };
    }
}
