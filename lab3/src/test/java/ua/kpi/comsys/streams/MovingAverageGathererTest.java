package ua.kpi.comsys.streams;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class MovingAverageGathererTest {

    @Test
    void averagesGrowUntilWindowIsFull() {
        List<Double> result = Stream.of(2.0, 4.0, 6.0, 8.0)
                .gather(MovingAverageGatherer.create(3))
                .toList();

        assertEquals(List.of(2.0, 3.0, 4.0, 6.0), result);
    }

    @Test
    void emptyStreamGivesEmptyResult() {
        List<Double> result = Stream.<Double>empty()
                .gather(MovingAverageGatherer.create(3))
                .toList();

        assertTrue(result.isEmpty());
    }

    @Test
    void windowBiggerThanStreamUsesAllValues() {
        List<Double> result = Stream.of(10.0, 20.0)
                .gather(MovingAverageGatherer.create(100))
                .toList();

        assertEquals(List.of(10.0, 15.0), result);
    }

    @Test
    void negativeValuesAreSupported() {
        List<Double> result = Stream.of(-2.0, 2.0)
                .gather(MovingAverageGatherer.create(2))
                .toList();

        assertEquals(List.of(-2.0, 0.0), result);
    }

    @Test
    @Timeout(2)
    void worksWithLimitOnInfiniteStream() {
        List<Double> result = Stream.iterate(1.0, number -> number + 1)
                .gather(MovingAverageGatherer.create(2))
                .limit(4)
                .toList();

        assertEquals(List.of(1.0, 1.5, 2.5, 3.5), result);
    }

    @Test
    void createThrowsForWrongWindowSize() {
        assertThrows(IllegalArgumentException.class, () -> MovingAverageGatherer.create(0));
        assertThrows(IllegalArgumentException.class, () -> MovingAverageGatherer.create(-3));
    }
}
