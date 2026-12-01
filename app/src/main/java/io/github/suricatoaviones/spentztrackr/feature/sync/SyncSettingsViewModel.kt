package io.github.suricatoaviones.spentztrackr.feature.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.data.sync.SyncManager
import io.github.suricatoaviones.spentztrackr.data.sync.SyncStatus
import io.github.suricatoaviones.spentztrackr.data.sync.SyncStatusStore
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SyncSettingsUiState(
    val localMode: Boolean = false,
    val status: SyncStatus = SyncStatus(),
    val syncing: Boolean = false,
)

@HiltViewModel
class SyncSettingsViewModel
    @Inject
    constructor(
        private val sync: SyncManager,
        statusStore: SyncStatusStore,
        settings: SettingsStore,
    ) : ViewModel() {
        private val syncing = MutableStateFlow(false)

        val uiState: StateFlow<SyncSettingsUiState> =
            combine(
                settings.settings,
                statusStore.status,
                syncing,
            ) { appSettings, status, running ->
                SyncSettingsUiState(
                    localMode = appSettings.mode != AppMode.REMOTE,
                    status = status,
                    syncing = running || status.running,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = SyncSettingsUiState(),
            )

        fun syncNow() {
            if (syncing.value) return
            syncing.value = true
            viewModelScope.launch {
                try {
                    sync.syncNow()
                } finally {
                    syncing.value = false
                }
            }
        }
    }
