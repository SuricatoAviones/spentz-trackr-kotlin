package io.github.suricatoaviones.spentztrackr.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.suricatoaviones.spentztrackr.domain.model.AppLanguage
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.AppSettings
import io.github.suricatoaviones.spentztrackr.domain.model.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fuente de verdad del modo y la sesión (docs/04, tabla de claves del
 * DataStore). Exposed como [AppSettings] para que nada fuera de esta clase
 * toque las claves crudas.
 */
@Singleton
class SettingsStore
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) {
        val settings: Flow<AppSettings> = dataStore.data.map(::toAppSettings)

        suspend fun snapshot(): AppSettings = settings.first()

        suspend fun setOnboardingCompleted() = edit { it[ONBOARDING_COMPLETED] = true }

        suspend fun setMode(mode: AppMode) = edit { it[MODE] = mode.value }

        suspend fun setServer(
            url: String,
            email: String,
        ) = edit {
            it[SERVER_URL] = url
            it[SERVER_EMAIL] = email
        }

        suspend fun clearServer() =
            edit {
                it.remove(SERVER_URL)
                it.remove(SERVER_EMAIL)
            }

        suspend fun setTheme(theme: AppTheme) = edit { it[THEME] = theme.value }

        suspend fun setLanguage(language: AppLanguage) = edit { it[LANGUAGE] = language.value }

        suspend fun setHideWidgetAmounts(hidden: Boolean) = edit { it[HIDE_WIDGET_AMOUNTS] = hidden }

        suspend fun setNotificationsEnabled(enabled: Boolean) = edit { it[NOTIFICATIONS_ENABLED] = enabled }

        suspend fun notificationState(): NotificationState =
            runCatching {
                dataStore.data.first().let { prefs ->
                    NotificationState(
                        budgetMonth = prefs[BUDGET_ALERT_MONTH],
                        budgetLevel = prefs[BUDGET_ALERT_LEVEL] ?: 0,
                        rateAlertDay = prefs[RATE_ALERT_DAY],
                        recurringAlertDay = prefs[RECURRING_ALERT_DAY],
                    )
                }
            }.getOrDefault(NotificationState())

        suspend fun recordBudgetAlert(
            month: String,
            level: Int,
        ) = edit {
            it[BUDGET_ALERT_MONTH] = month
            it[BUDGET_ALERT_LEVEL] = level
        }

        suspend fun recordRateAlert(day: String) = edit { it[RATE_ALERT_DAY] = day }

        suspend fun recordRecurringAlert(day: String) = edit { it[RECURRING_ALERT_DAY] = day }

        suspend fun clearNotificationState() =
            edit {
                it.remove(BUDGET_ALERT_MONTH)
                it.remove(BUDGET_ALERT_LEVEL)
                it.remove(RATE_ALERT_DAY)
                it.remove(RECURRING_ALERT_DAY)
            }

        private suspend fun edit(transform: (MutablePreferences) -> Unit) {
            dataStore.edit(transform)
        }

        private fun toAppSettings(prefs: Preferences): AppSettings =
            AppSettings(
                onboardingCompleted = prefs[ONBOARDING_COMPLETED] ?: false,
                mode = AppMode.fromValue(prefs[MODE]),
                serverUrl = prefs[SERVER_URL],
                serverEmail = prefs[SERVER_EMAIL],
                theme = AppTheme.fromValue(prefs[THEME]),
                language = AppLanguage.fromValue(prefs[LANGUAGE]),
                hideWidgetAmounts = prefs[HIDE_WIDGET_AMOUNTS] ?: false,
                notificationsEnabled = prefs[NOTIFICATIONS_ENABLED] ?: false,
            )

        private companion object {
            val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
            val MODE = stringPreferencesKey("mode")
            val SERVER_URL = stringPreferencesKey("server_url")
            val SERVER_EMAIL = stringPreferencesKey("server_email")
            val THEME = stringPreferencesKey("theme")
            val LANGUAGE = stringPreferencesKey("app_language")
            val HIDE_WIDGET_AMOUNTS = booleanPreferencesKey("hide_widget_amounts")
            val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
            val BUDGET_ALERT_MONTH = stringPreferencesKey("budget_alert_month")
            val BUDGET_ALERT_LEVEL = intPreferencesKey("budget_alert_level")
            val RATE_ALERT_DAY = stringPreferencesKey("rate_alert_day")
            val RECURRING_ALERT_DAY = stringPreferencesKey("recurring_alert_day")
        }
    }

/** Estado de avisos ya emitidos (evita repetir el mismo umbral o día). */
data class NotificationState(
    val budgetMonth: String? = null,
    val budgetLevel: Int = 0,
    val rateAlertDay: String? = null,
    val recurringAlertDay: String? = null,
)
