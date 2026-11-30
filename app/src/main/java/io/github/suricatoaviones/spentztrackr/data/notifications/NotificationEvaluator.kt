package io.github.suricatoaviones.spentztrackr.data.notifications

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.suricatoaviones.spentztrackr.core.notifications.NotificationCenter
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import io.github.suricatoaviones.spentztrackr.domain.repository.RecurringPaymentRepository
import io.github.suricatoaviones.spentztrackr.domain.service.BudgetAlertPolicy
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Evalúa el snapshot (mismo que leen los widgets) y emite avisos sin repetir:
 * un umbral de presupuesto por mes y una tasa desactualizada por día.
 */
@Singleton
class NotificationEvaluator
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val settings: SettingsStore,
        private val recurring: RecurringPaymentRepository,
        private val clock: Clock,
    ) {
        suspend fun evaluate(snapshot: WidgetSnapshot?) {
            if (snapshot == null) return
            val app = settings.snapshot()
            if (!app.notificationsEnabled || !NotificationCenter.canNotify(context)) return
            val state = settings.notificationState()
            val today = clock.todayIn(TimeZone.currentSystemDefault())

            snapshot.month?.let { month ->
                if (month == today.yearMonth && snapshot.globalBudget != null) {
                    val level = BudgetAlertPolicy.level(snapshot.expensesUsd, snapshot.globalBudget) ?: 0
                    val monthKey = month.toString()
                    val previous = if (state.budgetMonth == monthKey) state.budgetLevel else 0
                    if (BudgetAlertPolicy.shouldNotify(level, previous)) {
                        NotificationCenter.notifyBudget(context, level, snapshot.expensesUsd, snapshot.globalBudget)
                        settings.recordBudgetAlert(monthKey, level)
                    } else if (level < previous) {
                        // Subió el presupuesto (o bajó el gasto): sincroniza el
                        // estado para que un nuevo cruce vuelva a avisar.
                        settings.recordBudgetAlert(monthKey, level)
                    }
                }
            }

            if (app.mode == AppMode.LOCAL && (snapshot.bcv != null || snapshot.paralelo != null)) {
                val updated = snapshot.ratesUpdatedAt
                val stale = updated == null || clock.now().toEpochMilliseconds() - updated > DAY_MS
                val todayKey = today.toString()
                if (stale && state.rateAlertDay != todayKey) {
                    NotificationCenter.notifyRatesStale(context)
                    settings.recordRateAlert(todayKey)
                }
            }

            if (app.mode == AppMode.LOCAL) {
                val todayKey = today.toString()
                val due = runCatching { recurring.due() }.getOrDefault(emptyList())
                if (due.isNotEmpty() && state.recurringAlertDay != todayKey) {
                    NotificationCenter.notifyRecurringDue(context, due.size)
                    settings.recordRecurringAlert(todayKey)
                }
            }
        }

        private companion object {
            const val DAY_MS = 24L * 60 * 60 * 1000
        }
    }
