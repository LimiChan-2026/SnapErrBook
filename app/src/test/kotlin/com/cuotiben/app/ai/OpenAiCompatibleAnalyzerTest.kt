package com.cuotiben.app.ai

import com.cuotiben.domain.ai.AnalyzeRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/**
 * L2/L3：OpenAI 兼容客户端的行为，用本地回环 HTTP 服务器模拟，不访问外部网络。
 * 使用 Robolectric 以提供真实 org.json 实现。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class OpenAiCompatibleAnalyzerTest {

    private suspend fun withServer(
        respond: (requestLine: String, body: String) -> Pair<Int, String>,
        block: suspend (baseUrl: String) -> Unit,
    ) {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val worker = thread(isDaemon = true) {
            runCatching {
                server.accept().use { socket ->
                    val input = socket.getInputStream()
                    val headerBytes = java.io.ByteArrayOutputStream()
                    var state = 0
                    while (state < 4) {
                        val b = input.read()
                        if (b < 0) break
                        headerBytes.write(b)
                        state = when {
                            b == 13 && (state == 0 || state == 2) -> state + 1
                            b == 10 && (state == 1 || state == 3) -> state + 1
                            else -> 0
                        }
                    }
                    val headerText = headerBytes.toString("ISO-8859-1")
                    val requestLine = headerText.lineSequence().firstOrNull() ?: ""
                    val contentLength = headerText.lineSequence()
                        .firstOrNull { it.lowercase().startsWith("content-length:") }
                        ?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
                    val body = String(input.readNBytes(contentLength), Charsets.UTF_8)
                    val (code, payload) = respond(requestLine, body)
                    val bytes = payload.toByteArray(Charsets.UTF_8)
                    socket.getOutputStream().apply {
                        write(
                            ("HTTP/1.1 $code OK\r\n" +
                                "Content-Type: application/json\r\n" +
                                "Content-Length: ${bytes.size}\r\n" +
                                "Connection: close\r\n\r\n").toByteArray(Charsets.US_ASCII),
                        )
                        write(bytes)
                        flush()
                    }
                }
            }
            server.close()
        }
        val base = "http://127.0.0.1:${server.localPort}/v1"
        try {
            block(base)
        } finally {
            server.close()
            worker.join(3000)
        }
    }

    @Test
    fun analyzeSendsChatCompletionsAndParsesJsonContent() = runBlocking {
        var seenRequest = ""
        var seenBody = ""
        withServer({ line, body ->
            seenRequest = line
            seenBody = body
            200 to """{"choices":[{"message":{"content":"{\"answer\":\"42\",\"analysis\":\"因为 6×7=42\"}"}}]}"""
        }) { base ->
            val analyzer = OpenAiCompatibleAnalyzer(base, "test-model", "sk-test")
            val result = analyzer.analyze(AnalyzeRequest("6×7=?"))
            val analysis = result.getOrThrow()
            assertEquals("42", analysis.answer)
            assertTrue(analysis.analysis!!.contains("6×7"))
        }
        assertTrue("request line=$seenRequest", seenRequest.startsWith("POST /v1/chat/completions"))
        assertTrue("body=$seenBody", seenBody.contains("\"model\":\"test-model\""))
        assertTrue(seenBody.contains("6×7=?"))
    }

    @Test
    fun analyzeFallsBackToRawTextWhenContentIsNotJson() = runBlocking {
        withServer({ _, _ ->
            200 to """{"choices":[{"message":{"content":"答案是 42"}}]}"""
        }) { base ->
            val analyzer = OpenAiCompatibleAnalyzer(base, "m", "k")
            val analysis = analyzer.analyze(AnalyzeRequest("题")).getOrThrow()
            assertNull(analysis.answer)
            assertEquals("答案是 42", analysis.analysis)
        }
    }

    @Test
    fun analyzeFailsOnHttpError() = runBlocking {
        withServer({ _, _ -> 401 to """{"error":"bad key"}""" }) { base ->
            val analyzer = OpenAiCompatibleAnalyzer(base, "m", "bad")
            assertTrue(analyzer.analyze(AnalyzeRequest("题")).isFailure)
        }
    }

    @Test
    fun testConnectionHitsModelsEndpoint() = runBlocking {
        var seen = ""
        withServer({ line, _ ->
            seen = line
            200 to """{"data":[]}"""
        }) { base ->
            val analyzer = OpenAiCompatibleAnalyzer(base, "m", "k")
            assertTrue(analyzer.testConnection().isSuccess)
        }
        assertTrue("line=$seen", seen.startsWith("GET /v1/models"))
    }

    @Test
    fun testConnectionFailsOnUnauthorized() = runBlocking {
        withServer({ _, _ -> 401 to """{"error":"unauthorized"}""" }) { base ->
            val analyzer = OpenAiCompatibleAnalyzer(base, "m", "bad")
            assertTrue(analyzer.testConnection().isFailure)
        }
    }
}
