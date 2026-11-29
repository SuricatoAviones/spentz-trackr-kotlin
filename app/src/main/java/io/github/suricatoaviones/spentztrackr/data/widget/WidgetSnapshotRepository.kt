package io.github.suricatoaviones.spentztrackr.data.widget

import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.UserPreferences
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import io.github.suricatoaviones.spentztrackr.domain.repository.DashboardRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.RateRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Construye el snapshot de widgets (docs/12): lee el dashboard y las tasas
 * **una vez** (Room en local, API en remoto) y lo guarda en [WidgetSnapshotStore].
 *
 * Lo invoca [WidgetRefreshWorker] (arranque, cada 30 min y al cambiar
 * preferencias); los widgets solo leen el snapshot. Si una fuente falla se
 * conserva el último valor bueno y no se mueve `updatedAt`.
 */
@Singleton
class WidgetSnapshotRepository
    @Inject
    constructor(
        private val dashboard: DashboardRepository,
        private val rates: RateRepository,
        private val preferences: UserPreferencesRepository,
        private val settings: SettingsStore,
        private val store: WidgetSnapshotStore,
        private val clock: Clock,
    ) {
        /** @return true si se pudo refrescar al menos una fuente. */
        suspend fun refresh(): Boolean {
            val app =
                runCatching { settings.snapshot() }.getOrDefault(
                    io.github.suricatoaviones.spentztrackr.domain.model
                        .AppSettings(),
                )
            val prefs = runCatching { preferences.observe().first() }.getOrDefault(UserPreferences())
            val previous = store.current()
            // Al cambiar de modo, el snapshot del otro modo no aplica.
            val base = previous?.takeIf { it.mode == app.mode } ?: WidgetSnapshot(mode = app.mode)

            val month = clock.todayIn(TimeZone.currentSystemDefault()).yearMonth
            val dashboard = runCatching { dashboard.observe(month).first() }.getOrNull()
            val rateSnapshot = runCatching { rates.snapshot() }.getOrNull()
            val ratesFetched =
                rateSnapshot != null && (rateSnapshot.bcv != null || rateSnapshot.paralelo != null || rateSnapshot.manual != null)

            if (dashboard == null && !ratesFetched && previous == null) return false

            val merged =
                base.copy(
                    displayCurrency = prefs.displayCurrency,
                    globalBudget = prefs.monthlyBudget,
                    hideAmounts = app.hideWidgetAmounts,
                    bcv = rateSnapshot?.bcv ?: base.bcv,
                    paralelo = rateSnapshot?.paralelo ?: base.paralelo,
                    ratesUpdatedAt =
                        if (ratesFetched) {
                            rateSnapshot.updatedAt ?: clock.now().toEpochMilliseconds()
                        } else {
                            base.ratesUpdatedAt
                        },
                    ratesEstimated = if (ratesFetched) rateSnapshot.estimated else base.ratesEstimated,
                    updatedAt =
                        if (dashboard != null) {
                            clock.now().toEpochMilliseconds()
                        } else {
                            base.updatedAt
                        },
                )

            val withDashboard =
                if (dashboard != null) {
                    merged.copy(
                        month = dashboard.month,
                        expensesUsd = dashboard.expenses.totals.usd,
                        expensesUsdt = dashboard.expenses.totals.usdt,
                        incomesUsd = dashboard.incomes.totals.usd,
                        incomesUsdt = dashboard.incomes.totals.usdt,
                    )
                } else {
                    merged
                }

            store.write(withDashboard)
            return dashboard != null || ratesFetched
        }
    }
