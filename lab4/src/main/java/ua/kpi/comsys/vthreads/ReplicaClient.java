package ua.kpi.comsys.vthreads;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ReplicaClient {

    public static final List<String> REPLICA_NAMES = List.of("Replica-A", "Replica-B", "Replica-C");

    private final int minDelayMs;
    private final int maxDelayMs;

    public ReplicaClient() {
        this(100, 600);
    }

    public ReplicaClient(int minDelayMs, int maxDelayMs) {
        if (minDelayMs < 0) {
            throw new IllegalArgumentException("minDelayMs cannot be negative");
        }
        if (maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("maxDelayMs cannot be less than minDelayMs");
        }
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
    }

    public SensorPing fetch(String replicaName, SensorQuery query) {
        int delay = ThreadLocalRandom.current().nextInt(minDelayMs, maxDelayMs + 1);

        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(replicaName + " was cancelled", e);
        }

        double value = generateValue(query.metricType());
        return new SensorPing(query.deviceId(), replicaName, value, Instant.now());
    }

    private double generateValue(String metricType) {
        double value = switch (metricType) {
            case "TEMPERATURE" -> randomBetween(-40.0, 85.0);
            case "HUMIDITY" -> randomBetween(0.0, 100.0);
            case "PRESSURE" -> randomBetween(900.0, 1100.0);
            case "VOLTAGE" -> randomBetween(3.0, 24.0);
            default -> throw new IllegalArgumentException("Unknown metricType: " + metricType);
        };
        return Math.round(value * 100.0) / 100.0;
    }

    private double randomBetween(double min, double max) {
        return ThreadLocalRandom.current().nextDouble(min, max);
    }
}
