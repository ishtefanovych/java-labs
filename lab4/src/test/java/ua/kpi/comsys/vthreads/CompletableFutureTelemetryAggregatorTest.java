package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CompletableFutureTelemetryAggregatorTest extends AbstractTelemetryAggregatorTest {

    @Override
    protected ManagedTelemetryAggregator create(ReplicaClient replicaClient) {
        return new CompletableFutureTelemetryAggregator(20, replicaClient);
    }

    @Test
    void zeroPoolSizeThrows() {
        assertThrows(IllegalArgumentException.class, () -> new CompletableFutureTelemetryAggregator(0));
    }

    @Test
    void negativePoolSizeThrows() {
        assertThrows(IllegalArgumentException.class, () -> new CompletableFutureTelemetryAggregator(-1));
    }
}
