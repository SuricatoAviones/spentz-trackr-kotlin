package io.github.suricatoaviones.spentztrackr.core.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.service.BudgetAlertPolicy
import io.github.suricatoaviones.spentztrackr.widget.WidgetDeepLinks

/**
 * Avisos locales de F10b: presupuesto (80 %/100 %) y tasa desactualizada.
 * Canales separados para que el usuario pueda desactivarlos por separado en el
 * sistema; sin push ni servicios externos.
 */
object NotificationCenter {
    const val CHANNEL_BUDGET = "budget_alerts"
    const val CHANNEL_RATES = "rate_alerts"
    const val CHANNEL_RECURRING = "recurring_alerts"

    private const val ID_BUDGET = 1001
    private const val ID_RATES = 1002
    private const val ID_RECURRING = 1003

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_BUDGET,
                context.getString(R.string.notification_channel_budget_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_budget_description)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RATES,
                context.getString(R.string.notification_channel_rates_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notification_channel_rates_description)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RECURRING,
                context.getString(R.string.notification_channel_recurring_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_recurring_description)
            },
        )
    }

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    fun notifyBudget(
        context: Context,
        level: Int,
        spent: Money,
        budget: Money,
    ) {
        if (!canNotify(context)) return
        val exceeded = level >= BudgetAlertPolicy.EXCEEDED
        val title =
            context.getString(
                if (exceeded) R.string.notification_budget_exceeded_title else R.string.notification_budget_warning_title,
                level,
            )
        val text =
            context.getString(
                R.string.notification_budget_text,
                MoneyFormat.withCurrency(spent, CurrencyCode.USD),
                MoneyFormat.withCurrency(budget, CurrencyCode.USD),
            )
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_BUDGET)
                .setSmallIcon(R.drawable.ic_stat_spentz)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(if (exceeded) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pending(context, WidgetDeepLinks.SETTINGS, 7))
                .build()
        NotificationManagerCompat.from(context).notify(ID_BUDGET, notification)
    }

    @SuppressLint("MissingPermission")
    fun notifyRatesStale(context: Context) {
        if (!canNotify(context)) return
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_RATES)
                .setSmallIcon(R.drawable.ic_stat_spentz)
                .setContentTitle(context.getString(R.string.notification_rates_title))
                .setContentText(context.getString(R.string.notification_rates_text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .setContentIntent(pending(context, WidgetDeepLinks.RATES, 8))
                .build()
        NotificationManagerCompat.from(context).notify(ID_RATES, notification)
    }

    @SuppressLint("MissingPermission")
    fun notifyRecurringDue(
        context: Context,
        count: Int,
    ) {
        if (!canNotify(context)) return
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_RECURRING)
                .setSmallIcon(R.drawable.ic_stat_spentz)
                .setContentTitle(context.getString(R.string.notification_recurring_title))
                .setContentText(context.getString(R.string.notification_recurring_text, count))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pending(context, WidgetDeepLinks.RECURRING, 9))
                .build()
        NotificationManagerCompat.from(context).notify(ID_RECURRING, notification)
    }

    private fun pending(
        context: Context,
        deepLink: String,
        requestCode: Int,
    ): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            WidgetDeepLinks.intent(context, deepLink),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
