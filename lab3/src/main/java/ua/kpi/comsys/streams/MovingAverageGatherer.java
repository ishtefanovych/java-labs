package ua.kpi.comsys.streams;

import java.util.ArrayDeque;
import java.util.stream.Gatherer;

public final class MovingAverageGatherer {

    private MovingAverageGatherer() {
    }

    public static Gatherer<Double, ?, Double> create(int windowSize) {
        if (windowSize <= 0) {
            throw new IllegalArgumentException("windowSize must be greater than 0");
        }

        return Gatherer.<Double, ArrayDeque<Double>, Double>ofSequential(
                ArrayDeque::new,
                (window, value, downstream) -> {
                    window.addLast(value);

                    if (window.size() > windowSize) {
                        window.removeFirst();
                    }

                    double sum = 0;
                    for (double number : window) {
                        sum += number;
                    }

                    double average = sum / window.size();
                    return downstream.push(average);
                });
    }
}
