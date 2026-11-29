package io.github.suricatoaviones.spentztrackr.data.widget

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Dispara el refresco de widgets (docs/12): uno inmediato al abrir/cerrar la app
 * y otro periódico cada 30 min. Las escrituras se agrupan con trabajo único
 * `REPLACE` para no encolar ráfagas.
 */
@Singleton
class WidgetRefreshScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun refreshNow() {
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork(
                    UNIQUE_NOW,
                    ExistingWorkPolicy.REPLACE,
                    OneTimeWorkRequestBuilder<WidgetRefreshWorker>().build(),
                )
        }

        fun schedulePeriodic() {
            WorkManager
                .getInstance(context)
                .enqueueUniquePeriodicWork(
                    UNIQUE_PERIODIC,
                    ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES).build(),
                )
        }

        companion object {
            const val UNIQUE_NOW = "widget-refresh-now"
            const val UNIQUE_PERIODIC = "widget-refresh-periodic"
        }
    }
