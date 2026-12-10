package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class PerformanceBenchmarkMain {

    private static final int WARM_UP_REQUESTS = 1_000;
    private static final int TEST_REQUESTS = 10_000;
    private static final int PLATFORM_POOL_SIZE = 200;
    private static final SensorQuery QUERY = new SensorQuery("DEV-IOT01", "TEMPERATURE");

    public static void main(String[] args) {
        System.out.println("Java: " + System.getProperty("java.version"));
        System.out.println("CPU cores: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Warm-up requests: " + WARM_UP_REQUESTS);
        System.out.println("Test requests: " + TEST_REQUESTS);
        System.out.println("Platform pool size: " + PLATFORM_POOL_SIZE);
        System.out.println();

        List<BenchmarkResult> results = new ArrayList<>();

        try (ThreadPoolTelemetryAggregator aggregator = new ThreadPoolTelemetryAggregator(PLATFORM_POOL_SIZE)) {
            results.add(measure("ThreadPool", aggregator));
        }

        try (CompletableFutureTelemetryAggregator aggregator =
                     new CompletableFutureTelemetryAggregator(PLATFORM_POOL_SIZE)) {
            results.add(measure("CompletableFuture", aggregator));
        }

        try (VirtualThreadTelemetryAggregator aggregator = new VirtualThreadTelemetryAggregator()) {
            results.add(measure("VirtualThreads", aggregator));
        }

        printResults(results);
    }

    private static BenchmarkResult measure(String name, NetworkTelemetryAggregator aggregator) {
        System.out.println("Running " + name + "...");

        runRequests(aggregator, WARM_UP_REQUESTS);

        System.gc();
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        threadBean.resetPeakThreadCount();

        long startNanos = System.nanoTime();
        RunOutcome outcome = runRequests(aggregator, TEST_REQUESTS);
        long totalNanos = System.nanoTime() - startNanos;

        int peakThreads = threadBean.getPeakThreadCount();
        Runtime runtime = Runtime.getRuntime();
        long heapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);

        double totalSeconds = totalNanos / 1_000_000_000.0;
        double throughput = TEST_REQUESTS / totalSeconds;

        return new BenchmarkResult(
                name,
                totalSeconds,
                throughput,
                LatencyStatistics.percentile(outcome.latenciesNanos(), 50),
                LatencyStatistics.percentile(outcome.latenciesNanos(), 95),
                LatencyStatistics.percentile(outcome.latenciesNanos(), 99),
                peakThreads,
                heapMb,
                outcome.failedRequests());
    }

    private static RunOutcome runRequests(NetworkTelemetryAggregator aggregator, int count) {
        long[] latencies = new long[count];
        AtomicInteger failed = new AtomicInteger();

        try (ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < count; i++) {
                int index = i;
                clients.submit(() -> {
                    long start = System.nanoTime();
                    try {
                        aggregator.fetchFastestMetric(QUERY);
                    } catch (RuntimeException e) {
                        failed.incrementAndGet();
                    }
                    latencies[index] = System.nanoTime() - start;
                });
            }
        }

        return new RunOutcome(latencies, failed.get());
    }

    private static void printResults(List<BenchmarkResult> results) {
        System.out.println();
        System.out.printf("%-18s %10s %12s %9s %9s %9s %12s %10s %8s%n",
                "Approach", "Total (s)", "Ops/sec", "p50 (ms)", "p95 (ms)", "p99 (ms)",
                "Peak threads", "Heap (MB)", "Failed");

        for (BenchmarkResult result : results) {
            System.out.printf("%-18s %10.2f %12.1f %9.1f %9.1f %9.1f %12d %10d %8d%n",
                    result.name(),
                    result.totalTimeSeconds(),
                    result.throughput(),
                    result.p50Ms(),
                    result.p95Ms(),
                    result.p99Ms(),
                    result.peakThreads(),
                    result.heapMb(),
                    result.failedRequests());
        }
    }

    private record RunOutcome(long[] latenciesNanos, int failedRequests) {
    }
}
