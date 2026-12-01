package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AiException
import io.github.suricatoaviones.spentztrackr.domain.model.AiSetting
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementAnalysis
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.repository.AiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearMonth
import javax.inject.Inject
import kotlin.time.Clock

data class AiStatementUiState(
    val loading: Boolean = true,
    val localMode: Boolean = false,
    val setting: AiSetting? = null,
    val from: LocalDate = LocalDate(1970, 1, 1),
    val to: LocalDate = LocalDate(1970, 1, 1),
    val analyzing: Boolean = false,
    val analysis: AiStatementAnalysis? = null,
    val rangeError: Boolean = false,
    val error: AiException? = null,
)

@HiltViewModel
class AiStatementViewModel
    @Inject
    constructor(
        private val ai: AiRepository,
        private val settings: SettingsStore,
        clock: Clock,
    ) : ViewModel() {
        private val today = clock.todayIn(TimeZone.currentSystemDefault())
        private val _uiState =
            MutableStateFlow(
                AiStatementUiState(
                    from = today.yearMonth.firstDay,
                    to = today,
                ),
            )
        val uiState: StateFlow<AiStatementUiState> = _uiState.asStateFlow()

        fun load() {
            viewModelScope.launch {
                val mode = runCatching { settings.snapshot().mode }.getOrNull()
                if (mode != AppMode.REMOTE) {
                    _uiState.update { it.copy(loading = false, localMode = true) }
                    return@launch
                }
                runCatching { ai.settings() }
                    .onSuccess { catalog ->
                        _uiState.update { it.copy(loading = false, setting = catalog.setting, error = null) }
                    }.onFailure { throwable ->
                        _uiState.update {
                            it.copy(loading = false, error = throwable.asAiException())
                        }
                    }
            }
        }

        fun retry() {
            _uiState.update { it.copy(loading = true, error = null) }
            load()
        }

        fun onFrom(value: LocalDate) = _uiState.update { it.copy(from = value, rangeError = false, error = null) }

        fun onTo(value: LocalDate) = _uiState.update { it.copy(to = value, rangeError = false, error = null) }

        fun analyze() {
            val state = _uiState.value
            if (state.analyzing || state.setting?.ready != true) return
            if (state.to < state.from || state.from.daysUntil(state.to) >= 366) {
                _uiState.update { it.copy(rangeError = true) }
                return
            }
            _uiState.update { it.copy(analyzing = true, error = null, analysis = null) }
            viewModelScope.launch {
                runCatching { ai.analyzeStatement(state.from, state.to) }
                    .onSuccess { analysis ->
                        _uiState.update { it.copy(analyzing = false, analysis = analysis) }
                    }.onFailure { throwable ->
                        _uiState.update {
                            it.copy(analyzing = false, error = throwable.asAiException())
                        }
                    }
            }
        }

        fun dismissError() = _uiState.update { it.copy(error = null) }
    }
