package io.github.suricatoaviones.spentztrackr.data.sync

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class SyncStatus(
    val pending: Int = 0,
    val lastSyncAt: Long? = null,
    val lastAttemptAt: Long? = null,
    val lastError: String? = null,
    val offline: Boolean = false,
    val running: Boolean = false,
)

/** Estado visible de la cola remota; no contiene datos de negocio. */
@Singleton
class SyncStatusStore
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) {
        val status: Flow<SyncStatus> =
            dataStore.data.map { prefs ->
                SyncStatus(
                    pending = prefs[PENDING] ?: 0,
                    lastSyncAt = prefs[LAST_SYNC],
                    lastAttemptAt = prefs[LAST_ATTEMPT],
                    lastError = prefs[LAST_ERROR],
                    offline = prefs[OFFLINE] ?: false,
                    running = prefs[RUNNING] ?: false,
                )
            }

        suspend fun snapshot(): SyncStatus = status.first()

        suspend fun markRunning(running: Boolean) = edit { it[RUNNING] = running }

        suspend fun success(
            pending: Int,
            at: Long,
        ) = edit {
            it[PENDING] = pending
            it[LAST_SYNC] = at
            it[LAST_ATTEMPT] = at
            it.remove(LAST_ERROR)
            it.remove(OFFLINE)
            it[RUNNING] = false
        }

        suspend fun failure(
            pending: Int,
            message: String?,
            offline: Boolean,
            at: Long,
        ) = edit {
            it[PENDING] = pending
            it[LAST_ATTEMPT] = at
            if (message != null) it[LAST_ERROR] = message else it.remove(LAST_ERROR)
            it[OFFLINE] = offline
            it[RUNNING] = false
        }

        suspend fun pending(count: Int) = edit { it[PENDING] = count }

        suspend fun reset() =
            dataStore.edit { prefs ->
                prefs.remove(PENDING)
                prefs.remove(LAST_SYNC)
                prefs.remove(LAST_ATTEMPT)
                prefs.remove(LAST_ERROR)
                prefs.remove(OFFLINE)
                prefs.remove(RUNNING)
            }

        private suspend fun edit(transform: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
            dataStore.edit(transform)
        }

        private companion object {
            val PENDING = intPreferencesKey("remote_sync_pending")
            val LAST_SYNC = longPreferencesKey("remote_sync_last_at")
            val LAST_ATTEMPT = longPreferencesKey("remote_sync_last_attempt")
            val LAST_ERROR = stringPreferencesKey("remote_sync_error")
            val OFFLINE = booleanPreferencesKey("remote_sync_offline")
            val RUNNING = booleanPreferencesKey("remote_sync_running")
        }
    }
