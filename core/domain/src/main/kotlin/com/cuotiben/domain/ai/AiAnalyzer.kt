package com.cuotiben.domain.ai

interface AiAnalyzer {
    val id: String
    suspend fun testConnection(): Result<Unit>
    suspend fun analyze(req: AnalyzeRequest): Result<AiAnalysis>
}

data class AnalyzeRequest(
    val stemText: String,
    val subject: String? = null,
)

data class AiAnalysis(
    val answer: String?,
    val analysis: String?,
    val raw: String,
)

/**
 * 默认实现：AI 开关关闭或未配置时注入，调用一律失败但不影响主流程。
 */
class NoopAiAnalyzer : AiAnalyzer {
    override val id: String = "noop"

    override suspend fun testConnection(): Result<Unit> =
        Result.failure(IllegalStateException("AI 未启用或未配置"))

    override suspend fun analyze(req: AnalyzeRequest): Result<AiAnalysis> =
        Result.failure(IllegalStateException("AI 未启用或未配置"))
}
