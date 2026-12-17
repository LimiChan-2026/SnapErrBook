package com.cuotiben.app.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.AppContainer
import com.cuotiben.domain.ai.AiAnalysis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiSettingsUiState(
    val enabled: Boolean = false,
    val baseUrl: String = "",
    val model: String = "",
    val apiKey: String = "",
    val testing: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)

class AiSettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val settings = container.aiSettings
    private val _state = MutableStateFlow(
        AiSettingsUiState(
            enabled = settings.enabled,
            baseUrl = settings.baseUrl,
            model = settings.model,
            apiKey = settings.apiKey,
        ),
    )
    val state: StateFlow<AiSettingsUiState> = _state.asStateFlow()

    fun onEnabledChange(value: Boolean) = _state.update { it.copy(enabled = value) }
    fun onBaseUrlChange(value: String) = _state.update { it.copy(baseUrl = value) }
    fun onModelChange(value: String) = _state.update { it.copy(model = value) }
    fun onApiKeyChange(value: String) = _state.update { it.copy(apiKey = value) }

    fun save() {
        val s = _state.value
        settings.enabled = s.enabled
        settings.baseUrl = s.baseUrl
        settings.model = s.model
        settings.apiKey = s.apiKey
        _state.update { it.copy(message = "SAVED", isError = false) }
    }

    fun testConnection() {
        save()
        if (!container.aiSettings.isConfigured) {
            _state.update { it.copy(isError = true, message = "请先启用并填写完整配置") }
            return
        }
        _state.update { it.copy(testing = true, message = null) }
        viewModelScope.launch {
            val result = container.aiAnalyzer().testConnection()
            _state.update {
                it.copy(
                    testing = false,
                    isError = result.isFailure,
                    message = result.fold(
                        onSuccess = { "OK" },
                        onFailure = { e -> e.message ?: "连接失败" },
                    ),
                )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AiSettingsViewModel(container) }
        }
    }
}

data class AiAnalysisResult(
    val analysis: AiAnalysis,
    val sourceRequest: com.cuotiben.domain.ai.AnalyzeRequest,
)

class EditAiDelegate(private val container: AppContainer) {

    val isConfigured: Boolean get() = container.aiSettings.isConfigured
    val host: String get() = container.aiSettings.host()

    suspend fun analyze(stem: String): Result<AiAnalysis> =
        container.aiAnalyzer().analyze(com.cuotiben.domain.ai.AnalyzeRequest(stemText = stem))
}
