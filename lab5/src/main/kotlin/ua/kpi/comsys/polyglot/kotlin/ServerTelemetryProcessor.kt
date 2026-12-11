package ua.kpi.comsys.polyglot.kotlin

import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository
import ua.kpi.comsys.polyglot.java.LogAnalysisReport
import ua.kpi.comsys.polyglot.java.LogChunkRequest

class ServerTelemetryProcessor(
    private val repository: JavaServerLogRepository
) : AutoCloseable {

    private val loomDispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()

    suspend fun analyzeServerLogs(request: LogChunkRequest): LogAnalysisReport = coroutineScope {
        val startTime = System.currentTimeMillis()

        val chunkResults = (request.startChunk()..request.endChunk()).map { chunkIndex ->
            async(loomDispatcher) {
                val chunk = repository.fetchLogChunk(request.serverId(), chunkIndex) ?: ""
                Pair(countOccurrences(chunk, "ERROR"), countOccurrences(chunk, "WARN"))
            }
        }.awaitAll()

        val totalErrors = chunkResults.sumOf { it.first }
        val totalWarnings = chunkResults.sumOf { it.second }

        LogAnalysisReport(
            request.serverId(),
            totalErrors,
            totalWarnings,
            System.currentTimeMillis() - startTime
        )
    }

    @JvmOverloads
    @Throws(IOException::class)
    fun analyzeLogsAsync(
        serverId: String,
        startChunk: Int = 0,
        endChunk: Int = 5
    ): CompletableFuture<LogAnalysisReport> {
        val request = LogChunkRequest(serverId, startChunk, endChunk)
        return CoroutineScope(loomDispatcher).future {
            analyzeServerLogs(request)
        }
    }

    override fun close() {
        loomDispatcher.close()
    }

    private fun countOccurrences(text: String, word: String): Int =
        text.split("\\s+".toRegex()).count {
            it.equals(word, ignoreCase = true)
        }

    companion object {
        @JvmStatic
        fun create(repository: JavaServerLogRepository): ServerTelemetryProcessor =
            ServerTelemetryProcessor(repository)
    }
}
