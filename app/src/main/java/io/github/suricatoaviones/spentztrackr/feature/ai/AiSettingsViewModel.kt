package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AiException
import io.github.suricatoaviones.spentztrackr.domain.model.AiProviderInfo
import io.github.suricatoaviones.spentztrackr.domain.model.AiSetting
import io.github.suricatoaviones.spentztrackr.domain.model.AiSettingsDraft
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.repository.AiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiSettingsUiState(
    val loading: Boolean = true,
    val localMode: Boolean = false,
    val providers: List<AiProviderInfo> = emptyList(),
    val setting: AiSetting? = null,
    val provider: String? = null,
    val model: String = "",
    val apiKey: String = "",
    val baseUrl: String = "",
    val showKey: Boolean = false,
    val saving: Boolean = false,
    val testing: Boolean = false,
    val saved: Boolean = false,
    val testPassed: Boolean? = null,
    val disconnected: Boolean = false,
    val error: AiException? = null,
) {
    val selectedProvider: AiProviderInfo? get() = providers.firstOrNull { it.value == provider }
}

@HiltViewModel
class AiSettingsViewModel
    @Inject
    constructor(
        private val ai: AiRepository,
        private val settings: SettingsStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AiSettingsUiState())
        val uiState: StateFlow<AiSettingsUiState> = _uiState.asStateFlow()

        fun load() {
            if (!_uiState.value.loading) return
            viewModelScope.launch {
                val mode = runCatching { settings.snapshot().mode }.getOrNull()
                if (mode != AppMode.REMOTE) {
                    _uiState.update { it.copy(loading = false, localMode = true) }
                    return@launch
                }
                runCatching { ai.settings() }
                    .onSuccess { catalog ->
                        val selected = catalog.setting?.provider ?: catalog.providers.firstOrNull { it.available }?.value
                        val provider = catalog.providers.firstOrNull { it.value == selected }
                        _uiState.update {
                            it.copy(
                                loading = false,
                                providers = catalog.providers,
                                setting = catalog.setting,
                                provider = selected,
                                model =
                                    catalog.setting
                                        ?.model
                                        .orEmpty()
                                        .ifBlank { provider?.defaultModel.orEmpty() },
                                baseUrl =
                                    catalog.setting
                                        ?.baseUrl
                                        .orEmpty()
                                        .ifBlank { provider?.defaultBaseUrl.orEmpty() },
                                error = null,
                            )
                        }
                    }.onFailure { throwable ->
                        _uiState.update {
                            it.copy(
                                loading = false,
                                error = throwable.asAiException(),
                            )
                        }
                    }
            }
        }

        fun retry() {
            _uiState.update { it.copy(loading = true, error = null) }
            load()
        }

        fun onProviderChange(value: String) {
            val state = _uiState.value
            val provider = state.providers.firstOrNull { it.value == value } ?: return
            if (!provider.available || state.provider == value) return
            val sameProvider = state.setting?.provider == value
            _uiState.update {
                it.copy(
                    provider = value,
                    model = if (sameProvider) it.model else provider.defaultModel.orEmpty(),
                    baseUrl =
                        if (sameProvider) {
                            it.baseUrl
                        } else {
                            provider.endpointOptions.firstOrNull()?.value ?: provider.defaultBaseUrl.orEmpty()
                        },
                    apiKey = "",
                    error = null,
                    saved = false,
                    testPassed = null,
                    disconnected = false,
                )
            }
        }

        fun onModelChange(value: String) = _uiState.update { it.copy(model = value, error = null) }

        fun onApiKeyChange(value: String) = _uiState.update { it.copy(apiKey = value, error = null) }

        fun onBaseUrlChange(value: String) = _uiState.update { it.copy(baseUrl = value, error = null) }

        fun onEndpointChange(value: String) = _uiState.update { it.copy(baseUrl = value, error = null) }

        fun toggleKeyVisibility() = _uiState.update { it.copy(showKey = !it.showKey) }

        fun save(testAfter: Boolean = false) {
            val state = _uiState.value
            if (state.saving || state.testing) return
            val provider = state.selectedProvider ?: return
            val existing = state.setting
            if (provider.requiresKey && existing?.hasKey != true && state.apiKey.isBlank()) {
                _uiState.update { it.copy(error = AiException("key_required", null)) }
                return
            }
            if (provider.requiresBaseUrl && state.baseUrl.isBlank()) {
                _uiState.update { it.copy(error = AiException("base_url_required", null)) }
                return
            }
            if (provider.value == "custom" && state.model.isBlank()) {
                _uiState.update { it.copy(error = AiException("model_required", null)) }
                return
            }

            _uiState.update {
                it.copy(
                    saving = true,
                    testing = testAfter,
                    error = null,
                    saved = false,
                    testPassed = null,
                )
            }
            viewModelScope.launch {
                try {
                    val saved =
                        ai.saveSettings(
                            AiSettingsDraft(
                                provider = provider.value,
                                model = state.model.trim().takeIf { it.isNotBlank() },
                                apiKey = state.apiKey.trim().takeIf { it.isNotBlank() },
                                baseUrl = state.baseUrl.trim().takeIf { it.isNotBlank() },
                            ),
                        )
                    _uiState.update {
                        it.copy(
                            saving = testAfter,
                            testing = testAfter,
                            setting = saved,
                            apiKey = "",
                            saved = !testAfter,
                            provider = saved.provider,
                            model = saved.model.orEmpty().ifBlank { saved.resolvedModel },
                            baseUrl = saved.baseUrl.orEmpty(),
                        )
                    }
                    if (testAfter) testAndUpdate()
                } catch (throwable: Throwable) {
                    _uiState.update {
                        it.copy(
                            saving = false,
                            testing = false,
                            error = throwable.asAiException(),
                        )
                    }
                }
            }
        }

        fun disconnect() {
            if (_uiState.value.saving) return
            _uiState.update { it.copy(saving = true, error = null) }
            viewModelScope.launch {
                try {
                    ai.disconnect()
                    _uiState.update {
                        it.copy(
                            saving = false,
                            setting = null,
                            apiKey = "",
                            saved = false,
                            testPassed = null,
                            disconnected = true,
                        )
                    }
                } catch (throwable: Throwable) {
                    _uiState.update {
                        it.copy(saving = false, error = throwable.asAiException())
                    }
                }
            }
        }

        fun dismissError() = _uiState.update { it.copy(error = null) }

        private suspend fun testAndUpdate() {
            _uiState.update { it.copy(testing = true, saving = false) }
            runCatching { ai.testConnection() }
                .onSuccess { setting ->
                    _uiState.update {
                        it.copy(
                            testing = false,
                            saving = false,
                            setting = setting,
                            testPassed = true,
                            saved = true,
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            testing = false,
                            saving = false,
                            testPassed = false,
                            error = throwable.asAiException(),
                        )
                    }
                }
        }
    }

internal fun Throwable.asAiException(): AiException =
    this as? AiException ?: AiException(reason = null, serverMessage = message, cause = this)
