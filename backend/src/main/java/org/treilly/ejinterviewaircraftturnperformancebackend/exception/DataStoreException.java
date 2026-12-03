package org.treilly.ejinterviewaircraftturnperformancebackend.exception;

public class DataStoreException extends RuntimeException {

    private static final String MESSAGE = "Data store operation '%s' failed";

    public DataStoreException(final String operation, final Throwable cause) {
        super(MESSAGE.formatted(operation), cause);
    }
}
