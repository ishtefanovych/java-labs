package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReplicaClientTest {

    @Test
    void replicaNamesAreAbc() {
        assertEquals(List.of("Replica-A", "Replica-B", "Replica-C"), ReplicaClient.REPLICA_NAMES);
    }

    @Test
    void defaultConstructorWorks() {
        assertNotNull(new ReplicaClient());
    }

    @Test
    void negativeMinDelayThrows() {
        assertThrows(IllegalArgumentException.class, () -> new ReplicaClient(-1, 10));
    }

    @Test
    void maxDelayLessThanMinDelayThrows() {
        assertThrows(IllegalArgumentException.class, () -> new ReplicaClient(10, 5));
    }

    @Test
    void fetchReturnsPingForRequestedDeviceAndReplica() {
        ReplicaClient client = new ReplicaClient(1, 2);

        SensorPing ping = client.fetch("Replica-C", new SensorQuery("DEV-IOT01", "VOLTAGE"));

        assertEquals("DEV-IOT01", ping.deviceId());
        assertEquals("Replica-C", ping.replicaNode());
        assertNotNull(ping.timestamp());
        assertTrue(ping.metricValue() >= 3.0 && ping.metricValue() <= 24.0);
    }

    @Test
    void fetchWaitsAtLeastMinimalDelay() {
        ReplicaClient client = new ReplicaClient(50, 60);

        long start = System.nanoTime();
        client.fetch("Replica-A", new SensorQuery("DEV-IOT01", "HUMIDITY"));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMs >= 45, "elapsed: " + elapsedMs);
    }

    @Test
    void fetchWithUnknownMetricTypeThrows() {
        ReplicaClient client = new ReplicaClient(1, 2);

        assertThrows(IllegalArgumentException.class,
                () -> client.fetch("Replica-A", new SensorQuery("DEV-IOT01", "SPEED")));
    }

    @Test
    void interruptedFetchThrowsAndKeepsInterruptFlag() {
        ReplicaClient client = new ReplicaClient(100, 100);
        Thread.currentThread().interrupt();

        try {
            assertThrows(IllegalStateException.class,
                    () -> client.fetch("Replica-A", new SensorQuery("DEV-IOT01", "PRESSURE")));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
