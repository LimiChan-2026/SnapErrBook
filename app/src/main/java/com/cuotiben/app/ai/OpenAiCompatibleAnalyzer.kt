package com.cuotiben.app.ai

import com.cuotiben.domain.ai.AiAnalysis
import com.cuotiben.domain.ai.AiAnalyzer
import com.cuotiben.domain.ai.AnalyzeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * OpenAI 兼容协议：POST {baseUrl}/chat/completions。改 Base URL 即可适配 DeepSeek / 通义 / Ollama。
 */
class OpenAiCompatibleAnalyzer(
    private val baseUrl: String,
    private val model: String,
    private val apiKey: String,
    client: OkHttpClient? = null,
) : AiAnalyzer {

    override val id: String = "openai-compatible"

    private val client = client ?: OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    override suspend fun testConnection(): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/models")
                .header("Authorization", "Bearer $apiKey")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
            }
        }
    }

    override suspend fun analyze(req: AnalyzeRequest): Result<AiAnalysis> = runCatching {
        withContext(Dispatchers.IO) {
            val system = "你是中小学错题解析助手。请仅返回 JSON：" +
                "{\"answer\":\"最终答案\",\"analysis\":\"解题步骤\"}，不要输出多余文字。"
            val payload = JSONObject()
                .put("model", model)
                .put(
                    "messages",
                    JSONArray()
                        .put(JSONObject().put("role", "system").put("content", system))
                        .put(JSONObject().put("role", "user").put("content", req.stemText)),
                )
                .put("temperature", 0.2)

            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .post(payload.toString().toRequestBody(jsonType))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${body.take(200)}")
                }
                val content = JSONObject(body)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                parseContent(content)
            }
        }
    }

    private fun parseContent(content: String): AiAnalysis {
        val jsonText = content.substringAfter('{', "").let { if (it.isEmpty()) "" else "{$it" }
        val cleaned = jsonText.substringBeforeLast('}').let { if (it.isEmpty()) "" else "$it}" }
        if (cleaned.isNotEmpty()) {
            runCatching {
                val parsed = JSONObject(cleaned)
                return AiAnalysis(
                    answer = parsed.optString("answer").takeIf { it.isNotBlank() },
                    analysis = parsed.optString("analysis").takeIf { it.isNotBlank() },
                    raw = content,
                )
            }
        }
        return AiAnalysis(answer = null, analysis = content, raw = content)
    }
}
