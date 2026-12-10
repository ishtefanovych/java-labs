package ua.kpi.comsys.vthreads;

class VirtualThreadTelemetryAggregatorTest extends AbstractTelemetryAggregatorTest {

    @Override
    protected ManagedTelemetryAggregator create(ReplicaClient replicaClient) {
        return new VirtualThreadTelemetryAggregator(replicaClient);
    }
}
