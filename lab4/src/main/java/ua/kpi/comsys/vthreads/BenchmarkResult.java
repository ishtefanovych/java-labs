package ua.kpi.comsys.vthreads;

public record BenchmarkResult(
        String name,
        double totalTimeSeconds,
        double throughput,
        double p50Ms,
        double p95Ms,
        double p99Ms,
        int peakThreads,
        long heapMb,
        int failedRequests
) {
}
