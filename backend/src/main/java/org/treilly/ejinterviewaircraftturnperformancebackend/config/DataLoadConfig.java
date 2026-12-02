package org.treilly.ejinterviewaircraftturnperformancebackend.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.IngestTurnEventsCommand;
import org.treilly.ejinterviewaircraftturnperformancebackend.config.props.SlaProperties;
import org.treilly.ejinterviewaircraftturnperformancebackend.dal.api.AirportSlaRepository;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Logging.SLAS_SEEDED;

@Slf4j
@Configuration
public class DataLoadConfig {

    @Bean
    public ApplicationRunner seedAirportSlas(final SlaProperties slaProperties, final AirportSlaRepository airportSlaRepository) {
        return arguments -> {
            airportSlaRepository.saveAll(slaProperties.getAirports());
            log.info(SLAS_SEEDED, slaProperties.getAirports().size());
        };
    }

    @Bean
    public ApplicationRunner ingestTurnEvents(final IngestTurnEventsCommand ingestTurnEventsCommand) {
        return arguments -> ingestTurnEventsCommand.execute(null);
    }
}
