package ua.kpi.comsys.polyglot.java;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LogChunkRequestTest {

    @Test
    void validRequestKeepsValues() {
        LogChunkRequest request = new LogChunkRequest("server-alpha", 2, 7);

        assertEquals("server-alpha", request.serverId());
        assertEquals(2, request.startChunk());
        assertEquals(7, request.endChunk());
    }

    @Test
    void sameStartAndEndIsAllowed() {
        assertDoesNotThrow(() -> new LogChunkRequest("server-alpha", 3, 3));
    }

    @Test
    void zeroStartIsAllowed() {
        assertDoesNotThrow(() -> new LogChunkRequest("server-alpha", 0, 0));
    }

    @Test
    void nullServerIdThrowsNullPointerException() {
        NullPointerException ex =
                assertThrows(NullPointerException.class, () -> new LogChunkRequest(null, 0, 1));

        assertEquals("Server ID required", ex.getMessage());
    }

    @Test
    void negativeStartThrows() {
        IllegalArgumentException ex =
                assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("s", -1, 5));

        assertEquals("Invalid chunk boundaries", ex.getMessage());
    }

    @Test
    void endBeforeStartThrows() {
        assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("s", 5, 4));
    }

    @Test
    void recordsWithSameValuesAreEqual() {
        LogChunkRequest first = new LogChunkRequest("s", 1, 2);
        LogChunkRequest second = new LogChunkRequest("s", 1, 2);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
