package org.treilly.ejinterviewaircraftturnperformancebackend.exception;

import java.time.LocalDate;

public class InvalidDateRangeException extends RuntimeException {

    private static final String MESSAGE = "'from' (%s) must not be after 'to' (%s)";

    public InvalidDateRangeException(final LocalDate from, final LocalDate to) {
        super(MESSAGE.formatted(from, to));
    }
}
