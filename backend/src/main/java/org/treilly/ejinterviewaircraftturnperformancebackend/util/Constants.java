package org.treilly.ejinterviewaircraftturnperformancebackend.util;

public final class Constants {

    public static final String PROPERTY_PREFIX = "turn-performance";
    public static final String EVENTS_PROPERTY_PREFIX = PROPERTY_PREFIX + ".events";
    public static final String SLA_PROPERTY_PREFIX = PROPERTY_PREFIX + ".sla";
    public static final String CORS_PROPERTY_PREFIX = PROPERTY_PREFIX + ".cors";
    public static final String PROJECTION_PROPERTY_PREFIX = PROPERTY_PREFIX + ".projection";

    public static final int SLA_SEED_ORDER = 1;
    public static final int INGESTION_ORDER = 2;

    public static final String API_PATH_PATTERN = "/api/**";
    public static final String AIRPORTS_PATH = "/api/airports";
    public static final String SLAS_PATH = "/slas";
    public static final String NETWORK_PERFORMANCE_PATH = "/performance";
    public static final String AIRPORT_PERFORMANCE_PATH = "/{airportCode}/performance";

    public static final String DATE_PATTERN = "yyyy-MM-dd";
    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";

    public static final String MAPPER_IMPL_PACKAGE = "org.treilly.ejinterviewaircraftturnperformancebackend.mapper.impl";
    public static final String ROUND_TO_SCALE = "roundToScale";
    public static final int DECIMAL_SCALE = 1;
    public static final String COMPLETED_STATUS = "COMPLETED";
    public static final String IN_PROGRESS_STATUS = "IN_PROGRESS";

    public static final double SECONDS_PER_MINUTE = 60.0;
    public static final double PERCENTAGE_MULTIPLIER = 100.0;

    private Constants() {
    }
}
