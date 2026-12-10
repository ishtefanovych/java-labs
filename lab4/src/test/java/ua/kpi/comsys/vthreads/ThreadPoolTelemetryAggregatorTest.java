package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ThreadPoolTelemetryAggregatorTest extends AbstractTelemetryAggregatorTest {

    @Override
    protected ManagedTelemetryAggregator create(ReplicaClient replicaClient) {
        return new ThreadPoolTelemetryAggregator(20, replicaClient);
    }

    @Test
    void zeroPoolSizeThrows() {
        assertThrows(IllegalArgumentException.class, () -> new ThreadPoolTelemetryAggregator(0));
    }

    @Test
    void negativePoolSizeThrows() {
        assertThrows(IllegalArgumentException.class, () -> new ThreadPoolTelemetryAggregator(-1));
    }
}
