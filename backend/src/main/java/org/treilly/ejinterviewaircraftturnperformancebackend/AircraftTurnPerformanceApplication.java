package org.treilly.ejinterviewaircraftturnperformancebackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AircraftTurnPerformanceApplication {

    public static void main(final String[] args) {
        SpringApplication.run(AircraftTurnPerformanceApplication.class, args);
    }
}
