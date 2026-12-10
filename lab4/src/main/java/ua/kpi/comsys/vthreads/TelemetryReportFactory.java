package ua.kpi.comsys.vthreads;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

final class TelemetryReportFactory {

    private TelemetryReportFactory() {
    }

    static TelemetryReport create(SensorQuery query, SensorPing fastestPing, long startNanos) {
        long elapsedNanos = System.nanoTime() - startNanos;
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(elapsedNanos);
        String traceId = "TRACE-IOT-" + UUID.randomUUID();
        return new TelemetryReport(traceId, query, fastestPing, elapsedMs);
    }
}
