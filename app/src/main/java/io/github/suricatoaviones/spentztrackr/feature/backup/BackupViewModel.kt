package io.github.suricatoaviones.spentztrackr.feature.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.data.backup.BackupError
import io.github.suricatoaviones.spentztrackr.data.backup.BackupException
import io.github.suricatoaviones.spentztrackr.data.backup.BackupExportSummary
import io.github.suricatoaviones.spentztrackr.data.backup.BackupImportSummary
import io.github.suricatoaviones.spentztrackr.data.backup.BackupScope
import io.github.suricatoaviones.spentztrackr.data.backup.LocalBackupService
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupUiState(
    val loading: Boolean = true,
    val localMode: Boolean = false,
    val scope: BackupScope = BackupScope.ALL,
    val exporting: Boolean = false,
    val importing: Boolean = false,
    val exportResult: BackupExportSummary? = null,
    val importResult: BackupImportSummary? = null,
    val error: BackupError? = null,
)

@HiltViewModel
class BackupViewModel
    @Inject
    constructor(
        private val backup: LocalBackupService,
        private val settings: SettingsStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(BackupUiState())
        val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

        fun load() {
            viewModelScope.launch {
                val mode = runCatching { settings.snapshot().mode }.getOrNull()
                _uiState.update {
                    it.copy(
                        loading = false,
                        localMode = mode != AppMode.LOCAL,
                    )
                }
            }
        }

        fun onScope(scope: BackupScope) {
            if (_uiState.value.exporting || _uiState.value.importing) return
            _uiState.update { it.copy(scope = scope, exportResult = null, importResult = null, error = null) }
        }

        fun export(uri: Uri) {
            val state = _uiState.value
            if (state.exporting || state.importing) return
            _uiState.update { it.copy(exporting = true, exportResult = null, importResult = null, error = null) }
            viewModelScope.launch {
                runCatching { backup.export(uri, state.scope) }
                    .onSuccess { summary ->
                        _uiState.update { it.copy(exporting = false, exportResult = summary) }
                    }.onFailure { throwable ->
                        _uiState.update { it.copy(exporting = false, error = throwable.asBackupError()) }
                    }
            }
        }

        fun import(uri: Uri) {
            val state = _uiState.value
            if (state.exporting || state.importing) return
            _uiState.update { it.copy(importing = true, exportResult = null, importResult = null, error = null) }
            viewModelScope.launch {
                runCatching { backup.import(uri) }
                    .onSuccess { summary ->
                        _uiState.update { it.copy(importing = false, importResult = summary) }
                    }.onFailure { throwable ->
                        _uiState.update { it.copy(importing = false, error = throwable.asBackupError()) }
                    }
            }
        }

        fun dismissMessage() {
            _uiState.update { it.copy(exportResult = null, importResult = null, error = null) }
        }
    }

private fun Throwable.asBackupError(): BackupError = (this as? BackupException)?.reason ?: BackupError.IO
