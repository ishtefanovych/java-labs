package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LatencyStatisticsTest {

    private long[] oneToHundredMs() {
        long[] values = new long[100];
        for (int i = 0; i < 100; i++) {
            values[i] = (100 - i) * 1_000_000L;
        }
        return values;
    }

    @Test
    void percentilesAreCalculatedFromSortedValues() {
        long[] values = oneToHundredMs();

        assertEquals(50.0, LatencyStatistics.percentile(values, 50));
        assertEquals(95.0, LatencyStatistics.percentile(values, 95));
        assertEquals(99.0, LatencyStatistics.percentile(values, 99));
        assertEquals(100.0, LatencyStatistics.percentile(values, 100));
    }

    @Test
    void singleValueIsReturnedForAnyPercentile() {
        long[] values = {7_000_000L};

        assertEquals(7.0, LatencyStatistics.percentile(values, 1));
        assertEquals(7.0, LatencyStatistics.percentile(values, 99));
    }

    @Test
    void originalArrayIsNotChanged() {
        long[] values = {3_000_000L, 1_000_000L, 2_000_000L};

        LatencyStatistics.percentile(values, 50);

        assertEquals(3_000_000L, values[0]);
    }

    @Test
    void emptyOrNullArrayThrows() {
        assertThrows(IllegalArgumentException.class, () -> LatencyStatistics.percentile(new long[0], 50));
        assertThrows(IllegalArgumentException.class, () -> LatencyStatistics.percentile(null, 50));
    }

    @Test
    void wrongPercentThrows() {
        long[] values = {1_000_000L};

        assertThrows(IllegalArgumentException.class, () -> LatencyStatistics.percentile(values, 0));
        assertThrows(IllegalArgumentException.class, () -> LatencyStatistics.percentile(values, -5));
        assertThrows(IllegalArgumentException.class, () -> LatencyStatistics.percentile(values, 100.5));
    }
}
