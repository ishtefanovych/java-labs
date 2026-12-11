package ua.kpi.comsys.polyglot.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JavaServerLogRepositoryTest {

    private JavaServerLogRepository fastRepository() {
        return new JavaServerLogRepository(Map.of("srv", List.of("first chunk", "second chunk")), 1, 2);
    }

    @Test
    void returnsKnownChunk() {
        JavaServerLogRepository repository = fastRepository();

        assertEquals("first chunk", repository.fetchLogChunk("srv", 0));
        assertEquals("second chunk", repository.fetchLogChunk("srv", 1));
    }

    @Test
    void returnsNullForUnknownServer() {
        assertNull(fastRepository().fetchLogChunk("unknown", 0));
    }

    @Test
    void returnsNullForNegativeChunkIndex() {
        assertNull(fastRepository().fetchLogChunk("srv", -1));
    }

    @Test
    void returnsNullForChunkIndexAfterLastChunk() {
        assertNull(fastRepository().fetchLogChunk("srv", 2));
    }

    @Test
    void nullServerIdThrowsNullPointerException() {
        JavaServerLogRepository repository = fastRepository();

        assertThrows(NullPointerException.class, () -> repository.fetchLogChunk(null, 0));
    }

    @Test
    void regionIsFixed() {
        assertEquals("EU-WEST-COMSYS", fastRepository().getClusterRegion());
    }

    @Test
    void defaultRepositoryHasDemoServers() {
        JavaServerLogRepository repository = new JavaServerLogRepository();

        assertNotNull(repository.fetchLogChunk("server-alpha", 0));
        assertNotNull(repository.fetchLogChunk("server-beta", 9));
        assertNotNull(repository.fetchLogChunk("server-gamma", 5));
        assertNull(repository.fetchLogChunk("server-alpha", 10));
        assertNull(repository.fetchLogChunk("server-delta", 0));
    }

    @Test
    void defaultRepositoryWaitsAtLeast150Milliseconds() {
        JavaServerLogRepository repository = new JavaServerLogRepository();

        long start = System.nanoTime();
        repository.fetchLogChunk("server-alpha", 0);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMs >= 145, "elapsed: " + elapsedMs);
    }

    @Test
    void missingChunkAlsoWaits() {
        JavaServerLogRepository repository = new JavaServerLogRepository(Map.of(), 60, 70);

        long start = System.nanoTime();
        repository.fetchLogChunk("srv", 0);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMs >= 55, "elapsed: " + elapsedMs);
    }

    @Test
    void changingOriginalMapAfterCreationDoesNotChangeRepository() {
        Map<String, List<String>> logs = new HashMap<>();
        List<String> chunks = new ArrayList<>(List.of("original"));
        logs.put("srv", chunks);
        JavaServerLogRepository repository = new JavaServerLogRepository(logs, 1, 1);

        chunks.set(0, "changed");
        logs.clear();

        assertEquals("original", repository.fetchLogChunk("srv", 0));
    }

    @Test
    void nullLogsThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> new JavaServerLogRepository(null, 1, 2));
    }

    @Test
    void negativeMinDelayThrows() {
        assertThrows(IllegalArgumentException.class, () -> new JavaServerLogRepository(Map.of(), -1, 5));
    }

    @Test
    void maxDelayLessThanMinDelayThrows() {
        assertThrows(IllegalArgumentException.class, () -> new JavaServerLogRepository(Map.of(), 10, 5));
    }

    @Test
    void interruptedFetchThrowsAndKeepsInterruptFlag() {
        JavaServerLogRepository repository = new JavaServerLogRepository(Map.of(), 100, 100);
        Thread.currentThread().interrupt();

        try {
            assertThrows(IllegalStateException.class, () -> repository.fetchLogChunk("srv", 0));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
