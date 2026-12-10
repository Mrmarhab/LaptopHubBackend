package com.laptophub.laptophub_backend.constant;

public final class ApiConstants {

    private ApiConstants() {
    }

    public static final String API_VERSION = "/api/v1";

    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    public static final String TRACE_ID_KEY = "traceId";

    public static final String HEALTH_PATH =
            API_VERSION + "/health";
}