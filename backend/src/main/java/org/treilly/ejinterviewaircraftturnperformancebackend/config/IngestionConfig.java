package org.treilly.ejinterviewaircraftturnperformancebackend.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.treilly.ejinterviewaircraftturnperformancebackend.business.impl.ingestion.IngestTurnEventsCommand;

import static org.treilly.ejinterviewaircraftturnperformancebackend.util.Constants.INGESTION_ORDER;

@Configuration
public class IngestionConfig {

    @Bean
    @Order(INGESTION_ORDER)
    public ApplicationRunner ingestTurnEvents(final IngestTurnEventsCommand ingestTurnEventsCommand) {
        return arguments -> ingestTurnEventsCommand.execute(null);
    }
}
