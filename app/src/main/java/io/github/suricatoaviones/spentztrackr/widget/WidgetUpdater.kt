package io.github.suricatoaviones.spentztrackr.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import io.github.suricatoaviones.spentztrackr.widget.budget.BudgetWidget
import io.github.suricatoaviones.spentztrackr.widget.rates.RatesWidget
import io.github.suricatoaviones.spentztrackr.widget.summary.SummaryWidget

/** Repinta los widgets con datos (W2–W4); W1 es estático. */
object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        SummaryWidget().updateAll(appContext)
        BudgetWidget().updateAll(appContext)
        RatesWidget().updateAll(appContext)
    }
}
