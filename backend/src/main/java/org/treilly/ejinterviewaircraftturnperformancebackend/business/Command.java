package org.treilly.ejinterviewaircraftturnperformancebackend.business;

import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface Command<P, R> {

    R execute(final @Nullable P param);
}
