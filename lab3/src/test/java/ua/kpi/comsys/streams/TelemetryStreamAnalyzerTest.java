package ua.kpi.comsys.streams;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class TelemetryStreamAnalyzerTest {

    private final TelemetryStreamAnalyzer analyzer = new TelemetryStreamAnalyzer();

    private SensorMetric metric(String deviceId, String type, double value) {
        return new SensorMetric(deviceId, type, value, Instant.EPOCH);
    }

    private Stream<SensorMetric> infiniteValues(String deviceId, String type) {
        return Stream.iterate(1, number -> number + 1)
                .map(number -> metric(deviceId, type, number));
    }

    @Test
    void findFirstAnomalyReturnsFirstMatchingMetric() {
        SensorMetric first = metric("d1", "temp", 120);
        SensorMetric second = metric("d1", "temp", 150);

        Optional<SensorMetric> result =
                analyzer.findFirstAnomaly(Stream.of(metric("d1", "temp", 20), first, second), "d1", 100);

        assertEquals(Optional.of(first), result);
    }

    @Test
    void findFirstAnomalyIgnoresOtherDevices() {
        SensorMetric expected = metric("d2", "temp", 200);

        Optional<SensorMetric> result =
                analyzer.findFirstAnomaly(Stream.of(metric("d1", "temp", 500), expected), "d2", 100);

        assertEquals(Optional.of(expected), result);
    }

    @Test
    void findFirstAnomalyDoesNotCountValueEqualToThreshold() {
        Optional<SensorMetric> result =
                analyzer.findFirstAnomaly(Stream.of(metric("d1", "temp", 100)), "d1", 100);

        assertTrue(result.isEmpty());
    }

    @Test
    void findFirstAnomalyReturnsEmptyForFiniteStreamWithoutAnomaly() {
        Optional<SensorMetric> result =
                analyzer.findFirstAnomaly(Stream.of(metric("d1", "temp", 10), metric("d1", "temp", 20)), "d1", 100);

        assertTrue(result.isEmpty());
    }

    @Test
    void findFirstAnomalyReturnsEmptyForEmptyStream() {
        Optional<SensorMetric> result = analyzer.findFirstAnomaly(Stream.empty(), "d1", 100);

        assertTrue(result.isEmpty());
    }

    @Test
    @Timeout(2)
    void findFirstAnomalyWorksOnInfiniteStream() {
        Optional<SensorMetric> result = analyzer.findFirstAnomaly(infiniteValues("d1", "temp"), "d1", 1000);

        assertEquals(1001.0, result.orElseThrow().value());
    }

    @Test
    @Timeout(2)
    void findFirstAnomalyWorksOnInfiniteStreamWithMixedDevices() {
        Stream<SensorMetric> stream = Stream.iterate(1, number -> number + 1)
                .map(number -> metric(number % 2 == 0 ? "even" : "odd", "temp", number));

        Optional<SensorMetric> result = analyzer.findFirstAnomaly(stream, "even", 50);

        assertEquals(52.0, result.orElseThrow().value());
    }

    @Test
    void findFirstAnomalyThrowsForNullStream() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.findFirstAnomaly(null, "d1", 10));
    }

    @Test
    void findFirstAnomalyThrowsForNullDeviceId() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.findFirstAnomaly(Stream.empty(), null, 10));
    }

    @Test
    void streamActiveMetricsSkipsStableMetricsAtTheStart() {
        Stream<SensorMetric> stream = Stream.of(
                metric("d1", "temp", 1),
                metric("d1", "temp", 2),
                metric("d1", "temp", 8),
                metric("d1", "temp", 9));

        List<SensorMetric> result = analyzer.streamActiveMetrics(stream, 5, 10);

        assertEquals(List.of(8.0, 9.0), result.stream().map(SensorMetric::value).toList());
    }

    @Test
    void streamActiveMetricsSkipsValueEqualToThreshold() {
        Stream<SensorMetric> stream = Stream.of(metric("d1", "temp", 5), metric("d1", "temp", 6));

        List<SensorMetric> result = analyzer.streamActiveMetrics(stream, 5, 10);

        assertEquals(1, result.size());
        assertEquals(6.0, result.get(0).value());
    }

    @Test
    void streamActiveMetricsKeepsStableMetricsAfterTheFirstActiveOne() {
        Stream<SensorMetric> stream = Stream.of(
                metric("d1", "temp", 10),
                metric("d1", "temp", 1),
                metric("d1", "temp", 2));

        List<SensorMetric> result = analyzer.streamActiveMetrics(stream, 5, 10);

        assertEquals(List.of(10.0, 1.0, 2.0), result.stream().map(SensorMetric::value).toList());
    }

    @Test
    void streamActiveMetricsReturnsEmptyListWhenAllMetricsAreStable() {
        Stream<SensorMetric> stream = Stream.of(metric("d1", "temp", 1), metric("d1", "temp", 2));

        assertTrue(analyzer.streamActiveMetrics(stream, 5, 10).isEmpty());
    }

    @Test
    void streamActiveMetricsReturnsEmptyListForMaxCountZero() {
        Stream<SensorMetric> stream = Stream.of(metric("d1", "temp", 10));

        assertTrue(analyzer.streamActiveMetrics(stream, 5, 0).isEmpty());
    }

    @Test
    void streamActiveMetricsReturnsLessThanMaxCountWhenStreamIsShort() {
        Stream<SensorMetric> stream = Stream.of(metric("d1", "temp", 10), metric("d1", "temp", 11));

        assertEquals(2, analyzer.streamActiveMetrics(stream, 5, 100).size());
    }

    @Test
    @Timeout(2)
    void streamActiveMetricsWorksOnInfiniteStream() {
        List<SensorMetric> result = analyzer.streamActiveMetrics(infiniteValues("d1", "temp"), 5, 3);

        assertEquals(List.of(6.0, 7.0, 8.0), result.stream().map(SensorMetric::value).toList());
    }

    @Test
    void streamActiveMetricsThrowsForNullStream() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.streamActiveMetrics(null, 5, 3));
    }

    @Test
    void streamActiveMetricsThrowsForNegativeMaxCount() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.streamActiveMetrics(Stream.empty(), 5, -1));
    }

    @Test
    void calculateMovingAveragesUsesWindowOfLastValues() {
        Stream<SensorMetric> stream = Stream.of(
                metric("d1", "temp", 1),
                metric("d1", "temp", 2),
                metric("d1", "temp", 3),
                metric("d1", "temp", 4),
                metric("d1", "temp", 5));

        List<Double> result = analyzer.calculateMovingAverages(stream, "temp", 3, 10);

        assertEquals(List.of(1.0, 1.5, 2.0, 3.0, 4.0), result);
    }

    @Test
    void calculateMovingAveragesIgnoresOtherMetricTypes() {
        Stream<SensorMetric> stream = Stream.of(
                metric("d1", "temp", 10),
                metric("d1", "humidity", 1000),
                metric("d1", "temp", 20));

        List<Double> result = analyzer.calculateMovingAverages(stream, "temp", 2, 10);

        assertEquals(List.of(10.0, 15.0), result);
    }

    @Test
    void calculateMovingAveragesWithWindowOneReturnsOriginalValues() {
        Stream<SensorMetric> stream = Stream.of(metric("d1", "temp", 4), metric("d1", "temp", 8));

        assertEquals(List.of(4.0, 8.0), analyzer.calculateMovingAverages(stream, "temp", 1, 10));
    }

    @Test
    void calculateMovingAveragesStopsAtOutputLimit() {
        Stream<SensorMetric> stream = Stream.of(
                metric("d1", "temp", 1),
                metric("d1", "temp", 2),
                metric("d1", "temp", 3));

        assertEquals(List.of(1.0, 1.5), analyzer.calculateMovingAverages(stream, "temp", 2, 2));
    }

    @Test
    void calculateMovingAveragesReturnsEmptyListForOutputLimitZero() {
        Stream<SensorMetric> stream = Stream.of(metric("d1", "temp", 1));

        assertTrue(analyzer.calculateMovingAverages(stream, "temp", 2, 0).isEmpty());
    }

    @Test
    void calculateMovingAveragesReturnsEmptyListWhenNoMetricMatches() {
        Stream<SensorMetric> stream = Stream.of(metric("d1", "humidity", 1));

        assertTrue(analyzer.calculateMovingAverages(stream, "temp", 2, 5).isEmpty());
    }

    @Test
    @Timeout(2)
    void calculateMovingAveragesWorksOnInfiniteStream() {
        List<Double> result = analyzer.calculateMovingAverages(infiniteValues("d1", "temp"), "temp", 3, 5);

        assertEquals(List.of(1.0, 1.5, 2.0, 3.0, 4.0), result);
    }

    @Test
    @Timeout(2)
    void calculateMovingAveragesWorksOnInfiniteStreamWithMixedTypes() {
        Stream<SensorMetric> stream = Stream.iterate(1, number -> number + 1)
                .map(number -> metric("d1", number % 2 == 0 ? "temp" : "humidity", number));

        List<Double> result = analyzer.calculateMovingAverages(stream, "temp", 2, 3);

        assertEquals(List.of(2.0, 3.0, 5.0), result);
    }

    @Test
    void calculateMovingAveragesThrowsForNullStream() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.calculateMovingAverages(null, "temp", 2, 5));
    }

    @Test
    void calculateMovingAveragesThrowsForNullMetricType() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.calculateMovingAverages(Stream.empty(), null, 2, 5));
    }

    @Test
    void calculateMovingAveragesThrowsForWrongWindowSize() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.calculateMovingAverages(Stream.empty(), "temp", 0, 5));
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.calculateMovingAverages(Stream.empty(), "temp", -1, 5));
    }

    @Test
    void calculateMovingAveragesThrowsForNegativeOutputLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.calculateMovingAverages(Stream.empty(), "temp", 2, -1));
    }
}
