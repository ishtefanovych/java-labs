package ua.kpi.comsys.java;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;
import ua.kpi.comsys.polyglot.java.LogAnalysisReport;
import ua.kpi.comsys.polyglot.kotlin.ExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ServerTelemetryProcessor;

public class HybridApp {

    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        var repo = new JavaServerLogRepository();

        String badge = ExtensionsKt.clusterBadge(repo);
        System.out.println("Extension Result: " + badge);

        try (var service = new ServerTelemetryProcessor(repo)) {
            CompletableFuture<LogAnalysisReport> future = service.analyzeLogsAsync("server-alpha");
            var result = future.join();
            System.out.println("Processed result; " + result);
        } catch (IOException e) {
            System.out.println("Analysis failed: " + e.getMessage());
        }
    }
}
