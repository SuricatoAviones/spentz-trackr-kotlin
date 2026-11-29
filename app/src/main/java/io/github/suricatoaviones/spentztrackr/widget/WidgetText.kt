package io.github.suricatoaviones.spentztrackr.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import io.github.suricatoaviones.spentztrackr.R

/** "hace 12 min" / "hace 3 h" / "hace 2 d"; null si no hay timestamp. */
@Composable
fun updatedLabel(timestamp: Long?): String? {
    if (timestamp == null) return null
    val context = LocalContext.current
    val minutes = ((System.currentTimeMillis() - timestamp) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> context.getString(R.string.widget_updated_now)
        minutes < 60 -> context.getString(R.string.widget_updated_minutes, minutes)
        minutes < 1_440 -> context.getString(R.string.widget_updated_hours, minutes / 60)
        else -> context.getString(R.string.widget_updated_days, minutes / 1_440)
    }
}

/** true si el widget tiene al menos la altura indicada (contenido responsive). */
@Composable
fun hasHeight(min: Dp): Boolean = LocalSize.current.height >= min

/** Texto común de estado vacío. */
@Composable
fun emptyWidgetText(resId: Int): String = LocalContext.current.getString(resId)
