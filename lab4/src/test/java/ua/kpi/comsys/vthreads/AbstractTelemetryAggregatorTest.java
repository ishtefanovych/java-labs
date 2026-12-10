package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

abstract class AbstractTelemetryAggregatorTest {

    private final List<ManagedTelemetryAggregator> createdAggregators = new ArrayList<>();
    private final SensorQuery validQuery = new SensorQuery("DEV-IOT01", "TEMPERATURE");

    protected abstract ManagedTelemetryAggregator create(ReplicaClient replicaClient);

    private ManagedTelemetryAggregator aggregator(ReplicaClient replicaClient) {
        ManagedTelemetryAggregator aggregator = create(replicaClient);
        createdAggregators.add(aggregator);
        return aggregator;
    }

    private ManagedTelemetryAggregator fastAggregator() {
        return aggregator(new ReplicaClient(1, 5));
    }

    @AfterEach
    void closeAggregators() {
        for (ManagedTelemetryAggregator aggregator : createdAggregators) {
            aggregator.close();
        }
        createdAggregators.clear();
    }

    @Test
    @Timeout(5)
    void returnsReportWithQueryAndPing() {
        TelemetryReport report = fastAggregator().fetchFastestMetric(validQuery);

        assertSame(validQuery, report.query());
        assertNotNull(report.fastestPing());
        assertEquals("DEV-IOT01", report.fastestPing().deviceId());
        assertNotNull(report.fastestPing().timestamp());
        assertTrue(report.totalLatencyMs() >= 0);
    }

    @Test
    @Timeout(5)
    void traceIdHasCorrectPrefixAndUuid() {
        TelemetryReport report = fastAggregator().fetchFastestMetric(validQuery);

        assertTrue(report.traceId().startsWith("TRACE-IOT-"));
        UUID.fromString(report.traceId().substring("TRACE-IOT-".length()));
    }

    @Test
    @Timeout(5)
    void replicaNodeIsOneOfKnownReplicas() {
        TelemetryReport report = fastAggregator().fetchFastestMetric(validQuery);

        assertTrue(ReplicaClient.REPLICA_NAMES.contains(report.fastestPing().replicaNode()));
    }

    @Test
    @Timeout(5)
    void metricValueIsInsideRangeForEveryMetricType() {
        ManagedTelemetryAggregator aggregator = fastAggregator();
        String[] types = {"TEMPERATURE", "HUMIDITY", "PRESSURE", "VOLTAGE"};
        double[] mins = {-40.0, 0.0, 900.0, 3.0};
        double[] maxs = {85.0, 100.0, 1100.0, 24.0};

        for (int i = 0; i < types.length; i++) {
            for (int attempt = 0; attempt < 20; attempt++) {
                TelemetryReport report = aggregator.fetchFastestMetric(new SensorQuery("DEV-IOT01", types[i]));
                double value = report.fastestPing().metricValue();
                assertTrue(value >= mins[i] && value <= maxs[i], types[i] + " out of range: " + value);
            }
        }
    }

    @Test
    @Timeout(5)
    void fastestReplicaWins() {
        ReplicaClient client = new ReplicaClient(1, 1) {
            @Override
            public SensorPing fetch(String replicaName, SensorQuery query) {
                sleepQuietly(replicaName.equals("Replica-B") ? 20 : 3000);
                return new SensorPing(query.deviceId(), replicaName, 1.0, Instant.now());
            }
        };

        TelemetryReport report = aggregator(client).fetchFastestMetric(validQuery);

        assertEquals("Replica-B", report.fastestPing().replicaNode());
        assertTrue(report.totalLatencyMs() < 1500);
    }

    @Test
    @Timeout(5)
    void slowReplicasAreCancelled() throws InterruptedException {
        CountDownLatch cancelledReplicas = new CountDownLatch(2);
        ReplicaClient client = new ReplicaClient(1, 1) {
            @Override
            public SensorPing fetch(String replicaName, SensorQuery query) {
                try {
                    Thread.sleep(replicaName.equals("Replica-A") ? 20 : 3000);
                } catch (InterruptedException e) {
                    cancelledReplicas.countDown();
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("cancelled", e);
                }
                return new SensorPing(query.deviceId(), replicaName, 1.0, Instant.now());
            }
        };

        TelemetryReport report = aggregator(client).fetchFastestMetric(validQuery);

        assertEquals("Replica-A", report.fastestPing().replicaNode());
        assertTrue(cancelledReplicas.await(2, TimeUnit.SECONDS));
    }

    @Test
    @Timeout(5)
    void allThreeReplicasAreQueried() throws InterruptedException {
        CountDownLatch allStarted = new CountDownLatch(3);
        Set<String> queriedReplicas = ConcurrentHashMap.newKeySet();
        ReplicaClient client = new ReplicaClient(1, 1) {
            @Override
            public SensorPing fetch(String replicaName, SensorQuery query) {
                queriedReplicas.add(replicaName);
                allStarted.countDown();
                try {
                    allStarted.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("cancelled", e);
                }
                return new SensorPing(query.deviceId(), replicaName, 1.0, Instant.now());
            }
        };

        aggregator(client).fetchFastestMetric(validQuery);

        assertTrue(allStarted.await(2, TimeUnit.SECONDS));
        assertEquals(new HashSet<>(ReplicaClient.REPLICA_NAMES), queriedReplicas);
    }

    @Test
    @Timeout(5)
    void oneFailingReplicaDoesNotBreakTheRequest() {
        ReplicaClient client = new ReplicaClient(1, 1) {
            @Override
            public SensorPing fetch(String replicaName, SensorQuery query) {
                if (replicaName.equals("Replica-A")) {
                    throw new IllegalStateException("Replica-A is down");
                }
                sleepQuietly(30);
                return new SensorPing(query.deviceId(), replicaName, 1.0, Instant.now());
            }
        };

        TelemetryReport report = aggregator(client).fetchFastestMetric(validQuery);

        assertNotEquals("Replica-A", report.fastestPing().replicaNode());
    }

    @Test
    @Timeout(5)
    void throwsWhenAllReplicasFail() {
        ReplicaClient client = new ReplicaClient(1, 1) {
            @Override
            public SensorPing fetch(String replicaName, SensorQuery query) {
                throw new IllegalStateException(replicaName + " is down");
            }
        };
        ManagedTelemetryAggregator aggregator = aggregator(client);

        assertThrows(IllegalStateException.class, () -> aggregator.fetchFastestMetric(validQuery));
    }

    @Test
    @Timeout(10)
    void handlesManyParallelRequests() throws Exception {
        ManagedTelemetryAggregator aggregator = fastAggregator();
        Set<String> traceIds = new HashSet<>();

        try (ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<TelemetryReport>> futures = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                futures.add(clients.submit(() -> aggregator.fetchFastestMetric(validQuery)));
            }
            for (Future<TelemetryReport> future : futures) {
                traceIds.add(future.get().traceId());
            }
        }

        assertEquals(200, traceIds.size());
    }

    @Test
    void nullQueryThrows() {
        ManagedTelemetryAggregator aggregator = fastAggregator();

        assertThrows(IllegalArgumentException.class, () -> aggregator.fetchFastestMetric(null));
    }

    @Test
    void invalidDeviceIdThrows() {
        ManagedTelemetryAggregator aggregator = fastAggregator();

        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery("BAD-ID", "TEMPERATURE")));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery(null, "TEMPERATURE")));
    }

    @Test
    void invalidMetricTypeThrows() {
        ManagedTelemetryAggregator aggregator = fastAggregator();

        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery("DEV-IOT01", "SPEED")));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery("DEV-IOT01", null)));
    }

    @Test
    void nullReplicaClientThrows() {
        assertThrows(IllegalArgumentException.class, () -> create(null));
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("cancelled", e);
        }
    }
}
