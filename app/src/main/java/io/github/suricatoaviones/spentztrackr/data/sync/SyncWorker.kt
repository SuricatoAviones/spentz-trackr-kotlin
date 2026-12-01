package io.github.suricatoaviones.spentztrackr.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Reintenta la cola y refresca la caché remota (F14b). */
@HiltWorker
class SyncWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val sync: SyncManager,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result = if (sync.syncNow()) Result.success() else Result.retry()
    }
