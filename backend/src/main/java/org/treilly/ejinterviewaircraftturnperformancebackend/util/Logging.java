package org.treilly.ejinterviewaircraftturnperformancebackend.util;

public final class Logging {

    public static final String EVENTS_FETCHED = "Fetched {} turn events from {}";
    public static final String EVENTS_INGESTED = "Ingested {} turn events, discarding {} duplicates, and projected {} turns";
    public static final String SLAS_SEEDED = "Seeded {} airport SLAs into the SLA repository";
    public static final String UNATTRIBUTED_EVENTS_DROPPED = "Dropping {} events for flight {} at {} that follow no arrival in the projection window";
    public static final String UNKNOWN_AIRPORT_FLIGHT_SKIPPED = "Skipping turns for flight {} at airport {} with no SLA";
    public static final String CLIENT_ERROR = "{} {} -> {}: {}";
    public static final String SERVER_ERROR = "{} {} -> {}";

    private Logging() {
    }
}
