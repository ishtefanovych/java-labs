package ua.kpi.comsys.polyglot.kotlin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;
import ua.kpi.comsys.polyglot.java.LogAnalysisReport;

class ServerTelemetryProcessorTest {

    private final List<ServerTelemetryProcessor> createdProcessors = new ArrayList<>();

    private ServerTelemetryProcessor processorFor(Map<String, List<String>> logs) {
        return processorFor(new JavaServerLogRepository(logs, 1, 3));
    }

    private ServerTelemetryProcessor processorFor(JavaServerLogRepository repository) {
        ServerTelemetryProcessor processor = new ServerTelemetryProcessor(repository);
        createdProcessors.add(processor);
        return processor;
    }

    @AfterEach
    void closeProcessors() {
        for (ServerTelemetryProcessor processor : createdProcessors) {
            processor.close();
        }
        createdProcessors.clear();
    }

    @Test
    @Timeout(5)
    void countsErrorsAndWarningsInAllChunks() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of(
                "INFO ok\nERROR boom\nERROR again",
                "WARN slow",
                "ERROR x WARN y")));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 0, 2).join();

        assertEquals("srv", report.serverId());
        assertEquals(3, report.totalErrors());
        assertEquals(2, report.totalWarnings());
    }

    @Test
    @Timeout(5)
    void wordsAreCountedIgnoringCase() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of("error Error ERROR warn")));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 0, 0).join();

        assertEquals(3, report.totalErrors());
        assertEquals(1, report.totalWarnings());
    }

    @Test
    @Timeout(5)
    void partOfAnotherWordIsNotCounted() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of("ERRORS WARNING NOERROR")));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 0, 0).join();

        assertEquals(0, report.totalErrors());
        assertEquals(0, report.totalWarnings());
    }

    @Test
    @Timeout(5)
    void missingChunksAreTreatedAsEmptyText() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of("ERROR one", "WARN two")));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 0, 4).join();

        assertEquals(1, report.totalErrors());
        assertEquals(1, report.totalWarnings());
    }

    @Test
    @Timeout(5)
    void unknownServerGivesZeroCounts() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of("ERROR one")));

        LogAnalysisReport report = processor.analyzeLogsAsync("unknown", 0, 3).join();

        assertEquals("unknown", report.serverId());
        assertEquals(0, report.totalErrors());
        assertEquals(0, report.totalWarnings());
    }

    @Test
    @Timeout(5)
    void singleChunkRangeWorks() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of("ERROR a", "ERROR b ERROR c")));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 1, 1).join();

        assertEquals(2, report.totalErrors());
    }

    @Test
    @Timeout(5)
    void defaultArgumentsReadChunksFromZeroToFive() throws IOException {
        List<String> chunks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            chunks.add("ERROR");
        }
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", chunks));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv").join();

        assertEquals(6, report.totalErrors());
    }

    @Test
    @Timeout(5)
    void overloadWithStartChunkUsesDefaultEndChunk() throws IOException {
        List<String> chunks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            chunks.add("ERROR");
        }
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", chunks));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 2).join();

        assertEquals(4, report.totalErrors());
    }

    @Test
    @Timeout(5)
    void reportDurationIsNotNegative() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of("ERROR")));

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 0, 0).join();

        assertTrue(report.durationMs() >= 0);
    }

    @Test
    @Timeout(5)
    void chunksAreReadInParallel() throws IOException {
        List<String> chunks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            chunks.add("ERROR");
        }
        ServerTelemetryProcessor processor =
                processorFor(new JavaServerLogRepository(Map.of("srv", chunks), 200, 200));

        long start = System.nanoTime();
        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 0, 9).join();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertEquals(10, report.totalErrors());
        assertTrue(elapsedMs < 1200, "sequential reading would take about 2000 ms, but took " + elapsedMs);
    }

    @Test
    @Timeout(5)
    void chunksAreReadOnVirtualThreads() throws IOException {
        List<Boolean> virtualFlags = new CopyOnWriteArrayList<>();
        JavaServerLogRepository repository = new JavaServerLogRepository(Map.of("srv", List.of("a", "b", "c")), 1, 2) {
            @Override
            public String fetchLogChunk(String serverId, int chunkIndex) {
                virtualFlags.add(Thread.currentThread().isVirtual());
                return super.fetchLogChunk(serverId, chunkIndex);
            }
        };
        ServerTelemetryProcessor processor = processorFor(repository);

        processor.analyzeLogsAsync("srv", 0, 2).join();

        assertEquals(3, virtualFlags.size());
        assertTrue(!virtualFlags.contains(false));
    }

    @Test
    void endChunkBeforeStartChunkThrowsImmediately() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of());

        assertThrows(IllegalArgumentException.class, () -> processor.analyzeLogsAsync("srv", 5, 2));
    }

    @Test
    void negativeStartChunkThrowsImmediately() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of());

        assertThrows(IllegalArgumentException.class, () -> processor.analyzeLogsAsync("srv", -1, 2));
    }

    @Test
    void nullServerIdThrowsNullPointerException() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of());

        assertThrows(NullPointerException.class, () -> processor.analyzeLogsAsync(null));
    }

    @Test
    @Timeout(5)
    void javaCallerCanCatchDeclaredIoException() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of("srv", List.of("ERROR")));

        try {
            CompletableFuture<LogAnalysisReport> future = processor.analyzeLogsAsync("srv");
            assertNotNull(future.join());
        } catch (IOException e) {
            fail("No I/O error expected: " + e.getMessage());
        }
    }

    @Test
    @Timeout(5)
    void staticFactoryIsAvailableWithoutCompanion() throws IOException {
        JavaServerLogRepository repository = new JavaServerLogRepository(Map.of("srv", List.of("WARN")), 1, 2);
        ServerTelemetryProcessor processor = ServerTelemetryProcessor.create(repository);
        createdProcessors.add(processor);

        LogAnalysisReport report = processor.analyzeLogsAsync("srv", 0, 0).join();

        assertEquals(1, report.totalWarnings());
    }

    @Test
    @Timeout(10)
    void severalRequestsCanRunAtTheSameTime() throws IOException {
        ServerTelemetryProcessor processor = processorFor(Map.of(
                "a", List.of("ERROR", "ERROR"),
                "b", List.of("WARN", "WARN", "WARN")));

        CompletableFuture<LogAnalysisReport> first = processor.analyzeLogsAsync("a", 0, 1);
        CompletableFuture<LogAnalysisReport> second = processor.analyzeLogsAsync("b", 0, 2);

        assertEquals(2, first.join().totalErrors());
        assertEquals(3, second.join().totalWarnings());
    }
}
