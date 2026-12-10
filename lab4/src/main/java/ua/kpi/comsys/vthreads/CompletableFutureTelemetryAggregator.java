package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class CompletableFutureTelemetryAggregator implements ManagedTelemetryAggregator {

    private final ThreadPoolExecutor executor;
    private final ReplicaClient replicaClient;

    public CompletableFutureTelemetryAggregator(int poolSize) {
        this(poolSize, new ReplicaClient());
    }

    public CompletableFutureTelemetryAggregator(int poolSize, ReplicaClient replicaClient) {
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

        List<CompletableFuture<SensorPing>> replicaFutures = new ArrayList<>();
        for (String replicaName : ReplicaClient.REPLICA_NAMES) {
            replicaFutures.add(startReplica(replicaName, query));
        }

        CompletableFuture<SensorPing> firstSuccess = new CompletableFuture<>();
        AtomicInteger failedReplicas = new AtomicInteger();

        for (CompletableFuture<SensorPing> replicaFuture : replicaFutures) {
            replicaFuture.whenComplete((ping, error) -> {
                if (error == null) {
                    firstSuccess.complete(ping);
                } else if (failedReplicas.incrementAndGet() == replicaFutures.size()) {
                    firstSuccess.completeExceptionally(new IllegalStateException("All replicas failed"));
                }
            });
        }

        SensorPing fastestPing;
        try {
            fastestPing = firstSuccess.join();
        } catch (CompletionException e) {
            throw new IllegalStateException("All replicas failed", e);
        } finally {
            for (CompletableFuture<SensorPing> replicaFuture : replicaFutures) {
                replicaFuture.cancel(true);
            }
        }

        return TelemetryReportFactory.create(query, fastestPing, startNanos);
    }

    private CompletableFuture<SensorPing> startReplica(String replicaName, SensorQuery query) {
        AtomicReference<Thread> workerThread = new AtomicReference<>();

        CompletableFuture<SensorPing> future = CompletableFuture.supplyAsync(() -> {
            workerThread.set(Thread.currentThread());
            try {
                return replicaClient.fetch(replicaName, query);
            } finally {
                workerThread.set(null);
            }
        }, executor);

        future.whenComplete((ping, error) -> {
            Thread thread = workerThread.get();
            if (future.isCancelled() && thread != null) {
                thread.interrupt();
            }
        });

        return future;
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
