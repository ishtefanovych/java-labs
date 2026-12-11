package ua.kpi.comsys.polyglot.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LogAnalysisReportTest {

    @Test
    void reportKeepsValues() {
        LogAnalysisReport report = new LogAnalysisReport("server-alpha", 4, 9, 250L);

        assertEquals("server-alpha", report.serverId());
        assertEquals(4, report.totalErrors());
        assertEquals(9, report.totalWarnings());
        assertEquals(250L, report.durationMs());
    }

    @Test
    void recordsWithSameValuesAreEqual() {
        LogAnalysisReport first = new LogAnalysisReport("s", 1, 2, 3L);
        LogAnalysisReport second = new LogAnalysisReport("s", 1, 2, 3L);

        assertEquals(first, second);
    }

    @Test
    void toStringContainsFieldValues() {
        String text = new LogAnalysisReport("server-alpha", 4, 9, 250L).toString();

        assertTrue(text.contains("server-alpha"));
        assertTrue(text.contains("totalErrors=4"));
        assertTrue(text.contains("totalWarnings=9"));
    }
}
