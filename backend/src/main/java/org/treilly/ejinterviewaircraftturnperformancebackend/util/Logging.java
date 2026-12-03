package org.treilly.ejinterviewaircraftturnperformancebackend.util;

public final class Logging {

    public static final String EVENTS_FETCHED = "Fetched {} turn events from {}";
    public static final String EVENTS_INGESTED = "Ingested {} turn events into the event repository, discarding {} duplicates";
    public static final String SLAS_SEEDED = "Seeded {} airport SLAs into the SLA repository";
    public static final String INCOMPLETE_TURN_SKIPPED = "Skipping incomplete turn for flight {} at {} starting {}";
    public static final String UNKNOWN_AIRPORT_TURN_SKIPPED = "Skipping turn for flight {} at airport {} with no SLA";
    public static final String CLIENT_ERROR = "{} {} -> {}: {}";
    public static final String SERVER_ERROR = "{} {} -> {}";

    private Logging() {
    }
}
