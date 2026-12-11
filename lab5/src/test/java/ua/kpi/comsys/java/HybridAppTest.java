package ua.kpi.comsys.java;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class HybridAppTest {

    @Test
    @Timeout(10)
    void mainPrintsExtensionAndProcessedResult() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));

        try {
            HybridApp.main(new String[0]);
        } finally {
            System.setOut(originalOut);
        }

        String output = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(output.contains("=== Java 25 - Kotlin Polyglot Interop Application ==="));
        assertTrue(output.contains("Extension Result: === CLUSTER: EU-WEST-COMSYS ==="));
        assertTrue(output.contains("Processed result; LogAnalysisReport[serverId=server-alpha, totalErrors=6, totalWarnings=7"));
    }
}
