package org.treilly.ejinterviewaircraftturnperformancebackend.exception;

public class AirportNotFoundException extends RuntimeException {

    private static final String MESSAGE = "No airport with an SLA definition exists for code '%s'";

    public AirportNotFoundException(final String airportCode) {
        super(MESSAGE.formatted(airportCode));
    }
}
