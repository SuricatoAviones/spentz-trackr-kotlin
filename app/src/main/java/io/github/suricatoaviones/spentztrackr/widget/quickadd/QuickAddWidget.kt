package io.github.suricatoaviones.spentztrackr.widget.quickadd

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.widget.SpentzWidgetTheme
import io.github.suricatoaviones.spentztrackr.widget.WidgetDeepLinks

/**
 * W1 — Registro rápido (docs/12): dos botones que abren el formulario correcto.
 * No muestra montos ni guarda nada desde el launcher.
 */
class QuickAddWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        provideContent {
            SpentzWidgetTheme {
                QuickAddContent()
            }
        }
    }
}

@Composable
private fun QuickAddContent() {
    val context = LocalContext.current
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(16.dp)
                .padding(12.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_quick_add_title),
            style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            maxLines = 1,
        )
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        ) {
            AddButton(
                label = context.getString(R.string.widget_quick_add_expense),
                intent = WidgetDeepLinks.intent(context, WidgetDeepLinks.EXPENSE_NEW),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(GlanceModifier.width(8.dp))
            AddButton(
                label = context.getString(R.string.widget_quick_add_income),
                intent = WidgetDeepLinks.intent(context, WidgetDeepLinks.INCOME_NEW),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

@Composable
private fun AddButton(
    label: String,
    intent: Intent,
    modifier: GlanceModifier,
) {
    Text(
        text = label,
        maxLines = 1,
        style =
            TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = GlanceTheme.colors.onPrimary,
            ),
        modifier =
            modifier
                .background(GlanceTheme.colors.primary)
                .cornerRadius(8.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clickable(actionStartActivity(intent)),
    )
}

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}
