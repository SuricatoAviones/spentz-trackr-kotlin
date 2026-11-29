package io.github.suricatoaviones.spentztrackr.data.widget

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.suricatoaviones.spentztrackr.data.notifications.NotificationEvaluator
import io.github.suricatoaviones.spentztrackr.data.widget.WidgetSnapshotStore
import io.github.suricatoaviones.spentztrackr.widget.WidgetUpdater

/**
 * Refresca el snapshot y repinta los widgets (docs/12). No hace red propia: el
 * [WidgetSnapshotRepository] usa el dashboard/tasas del modo activo y, si algo
 * falla, conserva el último snapshot bueno.
 */
@HiltWorker
class WidgetRefreshWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val snapshots: WidgetSnapshotRepository,
        private val snapshotStore: WidgetSnapshotStore,
        private val notifications: NotificationEvaluator,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val refreshed = runCatching { snapshots.refresh() }.getOrDefault(false)
            if (refreshed) {
                runCatching { WidgetUpdater.updateAll(applicationContext) }
                runCatching { notifications.evaluate(snapshotStore.current()) }
            }
            return when {
                refreshed -> Result.success()
                runAttemptCount >= MAX_RETRIES -> Result.success()
                else -> Result.retry()
            }
        }

        private companion object {
            const val MAX_RETRIES = 2
        }
    }
