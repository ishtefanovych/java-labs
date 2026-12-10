package ua.kpi.comsys.vthreads;

import java.util.Arrays;

public final class LatencyStatistics {

    private LatencyStatistics() {
    }

    public static double percentile(long[] valuesNanos, double percent) {
        if (valuesNanos == null || valuesNanos.length == 0) {
            throw new IllegalArgumentException("values cannot be null or empty");
        }
        if (percent <= 0 || percent > 100) {
            throw new IllegalArgumentException("percent must be in range (0, 100]");
        }

        long[] sorted = Arrays.copyOf(valuesNanos, valuesNanos.length);
        Arrays.sort(sorted);

        int index = (int) Math.ceil(percent / 100.0 * sorted.length) - 1;
        return sorted[index] / 1_000_000.0;
    }
}
