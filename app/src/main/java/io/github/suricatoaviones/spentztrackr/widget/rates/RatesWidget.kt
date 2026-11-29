package io.github.suricatoaviones.spentztrackr.widget.rates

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
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import io.github.suricatoaviones.spentztrackr.widget.SpentzWidgetTheme
import io.github.suricatoaviones.spentztrackr.widget.WidgetDeepLinks
import io.github.suricatoaviones.spentztrackr.widget.WidgetEntryPoint
import io.github.suricatoaviones.spentztrackr.widget.WidgetFormat
import io.github.suricatoaviones.spentztrackr.widget.updatedLabel

/**
 * W4 — Tasas (docs/12): BCV y paralelo del snapshot, "hace X" y badge de
 * estimada. Tocar abre Tasas; el refresco se hace desde la app.
 */
class RatesWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode =
        SizeMode.Responsive(
            setOf(
                DpSize(180.dp, 90.dp),
                DpSize(250.dp, 90.dp),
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
                RatesContent(snapshot)
            }
        }
    }
}

@Composable
private fun RatesContent(snapshot: WidgetSnapshot?) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val locale = context.resources.configuration.locales[0]
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(colors.widgetBackground)
                .cornerRadius(16.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(WidgetDeepLinks.intent(context, WidgetDeepLinks.RATES))),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_rates_title),
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            if (snapshot?.ratesEstimated == true) {
                Text(
                    text = context.getString(R.string.widget_rates_estimated),
                    style = TextStyle(fontSize = 10.sp, color = colors.tertiary),
                    maxLines = 1,
                )
            }
        }

        if (snapshot == null || (snapshot.bcv == null && snapshot.paralelo == null)) {
            Text(
                text = context.getString(R.string.widget_rates_empty),
                style = TextStyle(fontSize = 12.sp, color = colors.onSurfaceVariant),
                maxLines = 2,
                modifier = GlanceModifier.padding(top = 6.dp),
            )
            return@Column
        }

        Row(modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp)) {
            RateColumn(
                label = context.getString(R.string.widget_rates_bcv),
                value = WidgetFormat.rate(snapshot.bcv, snapshot.hideAmounts, locale),
                modifier = GlanceModifier.defaultWeight(),
            )
            RateColumn(
                label = context.getString(R.string.widget_rates_parallel),
                value = WidgetFormat.rate(snapshot.paralelo, snapshot.hideAmounts, locale),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
        updatedLabel(snapshot.ratesUpdatedAt)?.let { label ->
            Text(
                text = label,
                style = TextStyle(fontSize = 10.sp, color = colors.onSurfaceVariant),
                maxLines = 1,
                modifier = GlanceModifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun RateColumn(
    label: String,
    value: String,
    modifier: GlanceModifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = TextStyle(fontSize = 10.sp, color = GlanceTheme.colors.onSurfaceVariant),
            maxLines = 1,
        )
        Text(
            text = value,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurface),
            maxLines = 1,
        )
    }
}

class RatesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RatesWidget()
}
