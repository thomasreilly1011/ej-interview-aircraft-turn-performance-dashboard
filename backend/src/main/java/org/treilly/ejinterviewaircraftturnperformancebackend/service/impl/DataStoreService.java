package org.treilly.ejinterviewaircraftturnperformancebackend.service.impl;

import java.util.function.Supplier;
import org.treilly.ejinterviewaircraftturnperformancebackend.exception.DataStoreException;

public abstract class DataStoreService {

    protected <T> T query(final String operation, final Supplier<T> call) {
        try {
            return call.get();
        } catch (final RuntimeException exception) {
            throw new DataStoreException(operation, exception);
        }
    }

    protected void command(final String operation, final Runnable call) {
        query(operation, () -> {
            call.run();
            return null;
        });
    }
}
