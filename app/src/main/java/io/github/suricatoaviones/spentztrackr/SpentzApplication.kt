package io.github.suricatoaviones.spentztrackr

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import dagger.hilt.android.HiltAndroidApp
import io.github.suricatoaviones.spentztrackr.core.notifications.NotificationCenter
import io.github.suricatoaviones.spentztrackr.data.local.LocalInitializer
import io.github.suricatoaviones.spentztrackr.data.rates.RatesSyncModule
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.data.sync.SyncScheduler
import io.github.suricatoaviones.spentztrackr.data.widget.WidgetRefreshScheduler
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Application de Spentz Trackr.
 *
 * `@HiltAndroidApp` genera el componente raíz de Hilt. Todas las dependencias
 * (DataStore, Room, Retrofit) se cablean aquí a partir de la Fase 1.
 *
 * Desde la Fase 5 también es el `Configuration.Provider` de WorkManager: así
 * el worker de tasas recibe sus dependencias por Hilt (`HiltWorkerFactory`).
 */
@HiltAndroidApp
class SpentzApplication :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var widgetRefresh: WidgetRefreshScheduler

    @Inject
    lateinit var localInitializer: LocalInitializer

    @Inject
    lateinit var settings: SettingsStore

    @Inject
    lateinit var syncScheduler: SyncScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(workerFactory)
                .build()

    override fun onCreate() {
        super.onCreate()
        // Programa el refresco periódico de tasas (~6 h). El worker decide si
        // aplica (solo modo local) y sale sin hacer nada en remoto.
        RatesSyncModule.schedulePeriodicSync(WorkManager.getInstance(this))
        // F14b: al arrancar, intenta vaciar la cola/refrescar la caché cuando
        // haya red. El worker sale sin hacer nada en modo local.
        syncScheduler.schedule()
        NotificationCenter.ensureChannels(this)
        // Fase 10: snapshot de widgets cada 30 min (el refresco inmediato lo
        // dispara MainActivity al abrir/cerrar la app).
        widgetRefresh.schedulePeriodic()
        // F10b: instalaciones locales previas reciben las categorías de ingreso
        // por defecto (idempotente, no toca datos existentes).
        appScope.launch {
            if (runCatching { settings.snapshot().mode }.getOrNull() == AppMode.LOCAL) {
                runCatching { localInitializer.ensureDefaultCatalogs() }
            }
        }
    }
}
