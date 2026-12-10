package ua.kpi.comsys.streams;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class TelemetryStreamAnalyzer {

    public Optional<SensorMetric> findFirstAnomaly(Stream<SensorMetric> stream,
                                                   String targetDeviceId,
                                                   double criticalThreshold) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (targetDeviceId == null) {
            throw new IllegalArgumentException("targetDeviceId cannot be null");
        }

        return stream
                .filter(metric -> targetDeviceId.equals(metric.deviceId()))
                .filter(metric -> metric.value() > criticalThreshold)
                .findFirst();
    }

    public List<SensorMetric> streamActiveMetrics(Stream<SensorMetric> stream,
                                                  double normalThreshold,
                                                  int maxCount) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (maxCount < 0) {
            throw new IllegalArgumentException("maxCount cannot be negative");
        }

        return stream
                .dropWhile(metric -> metric.value() <= normalThreshold)
                .limit(maxCount)
                .toList();
    }

    public List<Double> calculateMovingAverages(Stream<SensorMetric> stream,
                                                String metricType,
                                                int windowSize,
                                                int outputLimit) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (metricType == null) {
            throw new IllegalArgumentException("metricType cannot be null");
        }
        if (windowSize <= 0) {
            throw new IllegalArgumentException("windowSize must be greater than 0");
        }
        if (outputLimit < 0) {
            throw new IllegalArgumentException("outputLimit cannot be negative");
        }

        return stream
                .filter(metric -> metricType.equals(metric.metricType()))
                .map(SensorMetric::value)
                .gather(MovingAverageGatherer.create(windowSize))
                .limit(outputLimit)
                .toList();
    }
}
