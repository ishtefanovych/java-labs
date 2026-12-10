package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VirtualThreadTelemetryAggregator implements ManagedTelemetryAggregator {

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final ReplicaClient replicaClient;

    public VirtualThreadTelemetryAggregator() {
        this(new ReplicaClient());
    }

    public VirtualThreadTelemetryAggregator(ReplicaClient replicaClient) {
        if (replicaClient == null) {
            throw new IllegalArgumentException("replicaClient cannot be null");
        }
        this.replicaClient = replicaClient;
    }

    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        QueryValidator.validate(query);
        long startNanos = System.nanoTime();

        List<Callable<SensorPing>> tasks = new ArrayList<>();
        for (String replicaName : ReplicaClient.REPLICA_NAMES) {
            tasks.add(() -> replicaClient.fetch(replicaName, query));
        }

        SensorPing fastestPing;
        try {
            fastestPing = executor.invokeAny(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Request was interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("All replicas failed", e);
        }

        return TelemetryReportFactory.create(query, fastestPing, startNanos);
    }

    @Override
    public void close() {
        executor.close();
    }
}
