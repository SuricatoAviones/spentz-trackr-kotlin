package io.github.suricatoaviones.spentztrackr.widget.budget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dagger.hilt.android.EntryPointAccessors
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import io.github.suricatoaviones.spentztrackr.widget.SpentzWidgetTheme
import io.github.suricatoaviones.spentztrackr.widget.WidgetDeepLinks
import io.github.suricatoaviones.spentztrackr.widget.WidgetEntryPoint
import io.github.suricatoaviones.spentztrackr.widget.WidgetFormat

/**
 * W3 — Presupuesto (docs/12): barra global, gastado/tope y restante/excedido.
 * Sin presupuesto, invita a definirlo en Ajustes.
 */
class BudgetWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode =
        SizeMode.Responsive(
            setOf(
                DpSize(180.dp, 140.dp),
                DpSize(250.dp, 140.dp),
            ),
        )

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val snapshot =
            EntryPointAccessors
                .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
                .widgetSnapshotStore()
                .current()
        provideContent {
            SpentzWidgetTheme {
                BudgetContent(snapshot)
            }
        }
    }
}

@Composable
private fun BudgetContent(snapshot: WidgetSnapshot?) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(colors.widgetBackground)
                .cornerRadius(16.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(WidgetDeepLinks.intent(context, WidgetDeepLinks.SETTINGS))),
    ) {
        Text(
            text = context.getString(R.string.widget_budget_title),
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary),
            maxLines = 1,
        )

        val budget = snapshot?.globalBudget
        if (snapshot == null || snapshot.month == null || budget == null) {
            Text(
                text = context.getString(R.string.widget_budget_missing),
                style = TextStyle(fontSize = 12.sp, color = colors.onSurfaceVariant),
                maxLines = 2,
                modifier = GlanceModifier.padding(top = 6.dp),
            )
            return@Column
        }

        val hidden = snapshot.hideAmounts
        val spent = if (hidden) WidgetFormat.HIDDEN_AMOUNTS else MoneyFormat.withCurrency(snapshot.expensesUsd, CurrencyCode.USD)
        val total = if (hidden) WidgetFormat.HIDDEN_AMOUNTS else MoneyFormat.withCurrency(budget, CurrencyCode.USD)
        val barColor =
            when {
                snapshot.budgetExceeded -> colors.error
                snapshot.budgetRatio >= 0.8f -> colors.tertiary
                else -> colors.primary
            }
        LinearProgressIndicator(
            progress = snapshot.budgetRatio,
            color = barColor,
            backgroundColor = colors.surfaceVariant,
            modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
        )
        Text(
            text = context.getString(R.string.widget_budget_spent, spent, total),
            style = TextStyle(fontSize = 12.sp, color = colors.onSurface),
            maxLines = 1,
            modifier = GlanceModifier.padding(top = 6.dp),
        )
        Text(
            text =
                if (snapshot.budgetExceeded) {
                    context.getString(
                        R.string.widget_budget_exceeded,
                        if (hidden) {
                            WidgetFormat.HIDDEN_AMOUNTS
                        } else {
                            MoneyFormat.withCurrency(
                                snapshot.budgetRemaining.value.abs().let {
                                    io.github.suricatoaviones.spentztrackr.core.money.Money
                                        .of(it)
                                },
                                CurrencyCode.USD,
                            )
                        },
                    )
                } else {
                    context.getString(
                        R.string.widget_budget_remaining,
                        if (hidden) {
                            WidgetFormat.HIDDEN_AMOUNTS
                        } else {
                            MoneyFormat.withCurrency(snapshot.budgetRemaining, CurrencyCode.USD)
                        },
                    )
                },
            style = TextStyle(fontSize = 11.sp, color = if (snapshot.budgetExceeded) colors.error else colors.onSurfaceVariant),
            maxLines = 1,
            modifier = GlanceModifier.padding(top = 2.dp),
        )
    }
}

class BudgetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BudgetWidget()
}
