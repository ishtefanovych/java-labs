package ua.kpi.comsys.vthreads;

import java.util.Set;
import java.util.regex.Pattern;

public final class QueryValidator {

    private static final Pattern DEVICE_ID_PATTERN = Pattern.compile("DEV-[A-Z0-9]{4,8}");
    private static final Set<String> METRIC_TYPES = Set.of("TEMPERATURE", "HUMIDITY", "PRESSURE", "VOLTAGE");

    private QueryValidator() {
    }

    public static void validate(SensorQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("query cannot be null");
        }

        String deviceId = query.deviceId();
        if (deviceId == null || !DEVICE_ID_PATTERN.matcher(deviceId).matches()) {
            throw new IllegalArgumentException("deviceId must match DEV-[A-Z0-9]{4,8}");
        }

        String metricType = query.metricType();
        if (metricType == null || !METRIC_TYPES.contains(metricType)) {
            throw new IllegalArgumentException("metricType must be one of " + METRIC_TYPES);
        }
    }
}
