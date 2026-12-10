package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadPoolTelemetryAggregator implements ManagedTelemetryAggregator {

    private final ThreadPoolExecutor executor;
    private final ReplicaClient replicaClient;

    public ThreadPoolTelemetryAggregator(int poolSize) {
        this(poolSize, new ReplicaClient());
    }

    public ThreadPoolTelemetryAggregator(int poolSize, ReplicaClient replicaClient) {
        if (poolSize <= 0) {
            throw new IllegalArgumentException("poolSize must be greater than 0");
        }
        if (replicaClient == null) {
            throw new IllegalArgumentException("replicaClient cannot be null");
        }
        this.replicaClient = replicaClient;
        this.executor = new ThreadPoolExecutor(
                poolSize, poolSize, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
    }

    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        QueryValidator.validate(query);
        long startNanos = System.nanoTime();

        CompletionService<SensorPing> completionService = new ExecutorCompletionService<>(executor);
        List<Future<SensorPing>> futures = new ArrayList<>();
        for (String replicaName : ReplicaClient.REPLICA_NAMES) {
            futures.add(completionService.submit(() -> replicaClient.fetch(replicaName, query)));
        }

        SensorPing fastestPing = null;
        int failedReplicas = 0;

        try {
            while (fastestPing == null && failedReplicas < futures.size()) {
                try {
                    fastestPing = completionService.take().get();
                } catch (ExecutionException e) {
                    failedReplicas++;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Request was interrupted", e);
        } finally {
            for (Future<SensorPing> future : futures) {
                future.cancel(true);
            }
        }

        if (fastestPing == null) {
            throw new IllegalStateException("All replicas failed");
        }

        return TelemetryReportFactory.create(query, fastestPing, startNanos);
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
