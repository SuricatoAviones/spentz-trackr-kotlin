package io.github.suricatoaviones.spentztrackr.widget

import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import io.github.suricatoaviones.spentztrackr.core.designsystem.theme.DarkColors
import io.github.suricatoaviones.spentztrackr.core.designsystem.theme.LightColors

/** Tema de widgets: mismos roles M3 que la app, claro/oscuro por sistema. */
@Composable
fun SpentzWidgetTheme(content: @Composable () -> Unit) {
    GlanceTheme(
        colors = ColorProviders(light = LightColors, dark = DarkColors),
        content = content,
    )
}
