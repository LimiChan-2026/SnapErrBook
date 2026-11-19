package com.cuotiben.app.ui.viewmodel

import android.graphics.BitmapFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cuotiben.app.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProbeUiState(
    val running: Boolean = false,
    val elapsedMs: Long = 0,
    val engineId: String = "",
    val lines: List<String> = emptyList(),
    val error: String? = null,
)

class ProbeViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(ProbeUiState())
    val state: StateFlow<ProbeUiState> = _state.asStateFlow()

    fun recognizeSample() {
        if (_state.value.running) return
        _state.value = ProbeUiState(running = true)
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    container.assets.open(ScanViewModel.SAMPLE_ASSET).use { BitmapFactory.decodeStream(it) }
                        ?: error("样题解码失败")
                }
                val started = System.currentTimeMillis()
                val page = withContext(Dispatchers.Default) { container.ocrEngine.recognize(bitmap) }
                val elapsed = System.currentTimeMillis() - started
                _state.value = ProbeUiState(
                    running = false,
                    elapsedMs = elapsed,
                    engineId = page.engineId,
                    lines = page.lines.map { it.text },
                )
            } catch (t: Throwable) {
                _state.value = ProbeUiState(running = false, error = t.message ?: "识别失败")
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { ProbeViewModel(container) }
        }
    }
}
