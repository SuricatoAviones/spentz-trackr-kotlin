package io.github.suricatoaviones.spentztrackr.widget.summary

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
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import dagger.hilt.android.EntryPointAccessors
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.util.DateText
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import io.github.suricatoaviones.spentztrackr.widget.SpentzWidgetTheme
import io.github.suricatoaviones.spentztrackr.widget.WidgetDeepLinks
import io.github.suricatoaviones.spentztrackr.widget.WidgetEntryPoint
import io.github.suricatoaviones.spentztrackr.widget.WidgetFormat
import io.github.suricatoaviones.spentztrackr.widget.hasHeight
import io.github.suricatoaviones.spentztrackr.widget.updatedLabel

/**
 * W2 — Resumen del mes (docs/12): gastos, ingresos y neto en la moneda display.
 * Solo lee el snapshot de DataStore; si no hay datos pide abrir la app.
 */
class SummaryWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode =
        SizeMode.Responsive(
            setOf(
                DpSize(180.dp, 100.dp),
                DpSize(250.dp, 100.dp),
                DpSize(250.dp, 180.dp),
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
                SummaryContent(snapshot)
            }
        }
    }
}

@Composable
private fun SummaryContent(snapshot: WidgetSnapshot?) {
    val context = LocalContext.current
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(16.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(WidgetDeepLinks.intent(context, WidgetDeepLinks.HOME))),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.app_name),
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.primary),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = snapshot?.month?.let { monthLabel(context, it) }.orEmpty(),
                style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
                maxLines = 1,
            )
        }

        if (snapshot == null || snapshot.month == null) {
            Text(
                text = context.getString(R.string.widget_summary_empty),
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
                maxLines = 2,
                modifier = GlanceModifier.padding(top = 8.dp),
            )
            return@Column
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            AmountColumn(
                label = context.getString(R.string.widget_expenses),
                amount = WidgetFormat.primaryAmount(snapshot, snapshot.expensesUsd, snapshot.expensesUsdt),
                secondary = WidgetFormat.secondaryAmount(snapshot, snapshot.expensesUsd, snapshot.expensesUsdt),
                modifier = GlanceModifier.defaultWeight(),
            )
            AmountColumn(
                label = context.getString(R.string.widget_incomes),
                amount = WidgetFormat.primaryAmount(snapshot, snapshot.incomesUsd, snapshot.incomesUsdt),
                secondary = WidgetFormat.secondaryAmount(snapshot, snapshot.incomesUsd, snapshot.incomesUsdt),
                modifier = GlanceModifier.defaultWeight(),
            )
        }

        if (hasHeight(140.dp)) {
            Text(
                text =
                    context.getString(
                        R.string.widget_net,
                        WidgetFormat.primaryAmount(snapshot, snapshot.netUsd, snapshot.netUsdt),
                    ),
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurfaceVariant),
                maxLines = 1,
                modifier = GlanceModifier.padding(top = 6.dp),
            )
        }
        updatedLabel(snapshot.updatedAt)?.let { label ->
            Text(
                text = label,
                style = TextStyle(fontSize = 10.sp, color = GlanceTheme.colors.onSurfaceVariant),
                maxLines = 1,
                modifier = GlanceModifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun AmountColumn(
    label: String,
    amount: String,
    secondary: String,
    modifier: GlanceModifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant),
            maxLines = 1,
        )
        Text(
            text = amount,
            style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
            maxLines = 1,
        )
        Text(
            text = secondary,
            style = TextStyle(fontSize = 10.sp, color = GlanceTheme.colors.onSurfaceVariant),
            maxLines = 1,
        )
    }
}

private fun monthLabel(
    context: Context,
    month: kotlinx.datetime.YearMonth,
): String = DateText.formatMonth(month, context.resources.configuration.locales[0])

class SummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SummaryWidget()
}
