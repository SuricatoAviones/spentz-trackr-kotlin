package io.github.suricatoaviones.spentztrackr.data.local

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.suricatoaviones.spentztrackr.core.util.ReceiptFiles
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.data.widget.WidgetRefreshScheduler
import io.github.suricatoaviones.spentztrackr.data.widget.WidgetSnapshotStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "Reiniciar datos" del modo local (Ajustes): borra movimientos, catálogos,
 * tasas y comprobantes, y vuelve a sembrar categorías/orígenes por defecto.
 * Conserva la sesión (modo, tema, idioma) y las preferencias de negocio
 * (moneda, presupuesto, comisiones).
 */
@Singleton
class LocalDataResetter
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: SpentzDatabase,
        private val initializer: LocalInitializer,
        private val widgetSnapshots: WidgetSnapshotStore,
        private val widgetRefresh: WidgetRefreshScheduler,
        private val settings: SettingsStore,
    ) {
        suspend fun reset() {
            database.withTransaction {
                database.creditCardDao().deleteAll()
                database.expenseDao().deleteAllItems()
                database.expenseDao().deleteAll()
                database.incomeDao().deleteAll()
                database.categoryDao().deleteAll()
                database.paymentSourceDao().deleteAll()
                database.exchangeRateDao().deleteAll()
            }
            withContext(Dispatchers.IO) {
                ReceiptFiles.directory(context).listFiles()?.forEach { it.delete() }
            }
            widgetSnapshots.clear()
            settings.clearNotificationState()
            initializer.ensureDefaultCatalogs()
            widgetRefresh.refreshNow()
        }
    }
