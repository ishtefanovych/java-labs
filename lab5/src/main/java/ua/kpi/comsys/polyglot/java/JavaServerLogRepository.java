package ua.kpi.comsys.polyglot.java;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

public class JavaServerLogRepository {

    private static final int DEMO_CHUNKS_PER_SERVER = 10;

    private final Map<String, List<String>> logs;
    private final int minDelayMs;
    private final int maxDelayMs;

    public JavaServerLogRepository() {
        this(createDemoLogs(), 150, 250);
    }

    public JavaServerLogRepository(Map<String, List<String>> logs, int minDelayMs, int maxDelayMs) {
        Objects.requireNonNull(logs, "logs required");
        if (minDelayMs < 0) {
            throw new IllegalArgumentException("minDelayMs cannot be negative");
        }
        if (maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("maxDelayMs cannot be less than minDelayMs");
        }

        Map<String, List<String>> copy = new HashMap<>();
        for (Map.Entry<String, List<String>> entry : logs.entrySet()) {
            copy.put(entry.getKey(), List.copyOf(entry.getValue()));
        }

        this.logs = copy;
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
    }

    public @Nullable String fetchLogChunk(String serverId, int chunkIndex) {
        Objects.requireNonNull(serverId, "serverId required");

        int delay = ThreadLocalRandom.current().nextInt(minDelayMs, maxDelayMs + 1);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Reading log chunk was interrupted", e);
        }

        List<String> chunks = logs.get(serverId);
        if (chunks == null || chunkIndex < 0 || chunkIndex >= chunks.size()) {
            return null;
        }
        return chunks.get(chunkIndex);
    }

    public String getClusterRegion() {
        return "EU-WEST-COMSYS";
    }

    private static Map<String, List<String>> createDemoLogs() {
        Map<String, List<String>> demoLogs = new HashMap<>();
        for (String serverId : List.of("server-alpha", "server-beta", "server-gamma")) {
            List<String> chunks = new ArrayList<>();
            for (int index = 0; index < DEMO_CHUNKS_PER_SERVER; index++) {
                chunks.add(createDemoChunk(index));
            }
            demoLogs.put(serverId, chunks);
        }
        return demoLogs;
    }

    private static String createDemoChunk(int index) {
        StringBuilder text = new StringBuilder();
        text.append("INFO service started in chunk ").append(index).append('\n');

        for (int i = 0; i < index % 3; i++) {
            text.append("ERROR request failed\n");
        }
        for (int i = 0; i < index % 4; i++) {
            text.append("WARN slow response\n");
        }
        return text.toString();
    }
}
