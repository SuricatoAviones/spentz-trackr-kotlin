package io.github.suricatoaviones.spentztrackr.widget

import android.content.Context
import android.content.Intent
import io.github.suricatoaviones.spentztrackr.MainActivity
import io.github.suricatoaviones.spentztrackr.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Deep links mínimos de los widgets (docs/12). Los widgets abren la Activity con
 * un `Intent` explícito + `data` con esquema `spentz://`; no se registra un
 * intent-filter global (solo la app puede lanzarlos).
 */
object WidgetDeepLinks {
    const val HOME = "spentz://home"
    const val EXPENSE_NEW = "spentz://expense/new"
    const val INCOME_NEW = "spentz://income/new"
    const val RATES = "spentz://rates"
    const val SETTINGS = "spentz://settings"
    const val RECURRING = "spentz://recurring"
    const val SAVINGS = "spentz://savings"

    fun intent(
        context: Context,
        deepLink: String,
    ): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = android.net.Uri.parse(deepLink)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    /** Traduce el deep link a una ruta de navegación; null si no se reconoce. */
    fun destination(deepLink: String): WidgetDestination? =
        when {
            deepLink == HOME -> WidgetDestination(Routes.HOME, isTab = true)
            deepLink == EXPENSE_NEW -> WidgetDestination(Routes.expenseForm())
            deepLink == INCOME_NEW -> WidgetDestination(Routes.incomeForm())
            deepLink == RATES -> WidgetDestination(Routes.RATES)
            deepLink == SETTINGS -> WidgetDestination(Routes.SETTINGS, isTab = true)
            deepLink == RECURRING -> WidgetDestination(Routes.RECURRING)
            deepLink == SAVINGS -> WidgetDestination(Routes.SAVINGS)
            deepLink.startsWith("spentz://expense/") ->
                deepLink.removePrefix("spentz://expense/").toLongOrNull()?.let { WidgetDestination(Routes.expenseDetail(it)) }
            deepLink.startsWith("spentz://income/") ->
                deepLink.removePrefix("spentz://income/").toLongOrNull()?.let { WidgetDestination(Routes.incomeDetail(it)) }
            else -> null
        }
}

data class WidgetDestination(
    val route: String,
    /** true para tabs inferiores (navegación con estado guardado). */
    val isTab: Boolean = false,
)

/**
 * Puente entre `MainActivity` y `MainNavHost`: el deep link puede llegar antes
 * de que exista el grafo (onboarding); se consume cuando la navegación está
 * lista y se limpia al aplicarlo.
 */
object DeepLinkRouter {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun publish(raw: String?) {
        if (!raw.isNullOrBlank()) _pending.value = raw
    }

    fun consume() {
        _pending.value = null
    }
}
