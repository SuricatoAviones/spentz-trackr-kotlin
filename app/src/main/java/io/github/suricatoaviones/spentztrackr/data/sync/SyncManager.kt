package io.github.suricatoaviones.spentztrackr.data.sync

import androidx.room.withTransaction
import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.entity.PendingSyncEntity
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ExpenseRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.IncomeRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.toDomain
import io.github.suricatoaviones.spentztrackr.data.remote.toRequestDto
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.di.RemoteCacheDatabase
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseDraft
import io.github.suricatoaviones.spentztrackr.domain.model.IncomeDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Motor de sincronización remota (F14b):
 *
 * - cachea catálogos y movimientos en `spentz-remote-cache.db`;
 * - encola gastos/ingresos creados sin red (`pending_sync`);
 * - al volver la red reintenta la cola y refresca la caché.
 *
 * Conflicto: append-only. El servidor es la verdad para datos existentes; no
 * se sobrescriben ediciones remotas. Editar/borrar una fila ya sincronizada sin
 * red queda fuera de esta entrega.
 */
@Singleton
class SyncManager
    @Inject
    constructor(
        private val api: SpentzApi,
        @RemoteCacheDatabase private val cache: SpentzDatabase,
        private val settings: SettingsStore,
        private val status: SyncStatusStore,
        private val scheduler: SyncScheduler,
        private val json: Json,
        private val clock: Clock,
    ) {
        private val mutex = Mutex()

        suspend fun syncNow(): Boolean = mutex.withLock { performSync() }

        /** Refresco perezoso desde las pantallas; no repite si acaba de sincronizar. */
        suspend fun refreshIfStale(maxAgeMillis: Long = STALE_MS) {
            if (settings.snapshot().mode != AppMode.REMOTE) return
            mutex.withLock {
                val last = status.snapshot().lastAttemptAt
                if (last != null && clock.now().toEpochMilliseconds() - last < maxAgeMillis) return
                performSync()
            }
        }

        private suspend fun performSync(): Boolean {
            if (settings.snapshot().mode != AppMode.REMOTE) return true
            status.markRunning(true)
            return try {
                retryPending()
                refreshAll()
                val pending = cache.pendingSyncDao().all()
                val failed = pending.firstOrNull { it.lastError != null }
                val pendingCount = pending.size
                val now = clock.now().toEpochMilliseconds()
                if (failed != null) {
                    status.failure(pending = pendingCount, message = failed.lastError, offline = false, at = now)
                    false
                } else {
                    status.success(
                        pending = pendingCount,
                        at = now,
                    )
                    true
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) { status.markRunning(false) }
                throw e
            } catch (t: Throwable) {
                status.failure(
                    pending = runCatching { cache.pendingSyncDao().count() }.getOrDefault(0),
                    message = if (t is IOException) null else t.message,
                    offline = t is IOException,
                    at = clock.now().toEpochMilliseconds(),
                )
                false
            }
        }

        suspend fun enqueueExpense(
            draft: ExpenseDraft,
            tempId: Long,
        ) {
            cache.pendingSyncDao().insert(
                PendingSyncEntity(
                    type = TYPE_EXPENSE,
                    tempId = tempId,
                    payload = json.encodeToString(ExpenseRequestDto.serializer(), draft.toRequestDto()),
                    createdAt = clock.now().toEpochMilliseconds(),
                ),
            )
            status.pending(cache.pendingSyncDao().count())
            scheduler.schedule()
        }

        suspend fun enqueueIncome(
            draft: IncomeDraft,
            tempId: Long,
        ) {
            cache.pendingSyncDao().insert(
                PendingSyncEntity(
                    type = TYPE_INCOME,
                    tempId = tempId,
                    payload = json.encodeToString(IncomeRequestDto.serializer(), draft.toRequestDto()),
                    createdAt = clock.now().toEpochMilliseconds(),
                ),
            )
            status.pending(cache.pendingSyncDao().count())
            scheduler.schedule()
        }

        suspend fun discardExpense(tempId: Long) = discard(TYPE_EXPENSE, tempId)

        suspend fun discardIncome(tempId: Long) = discard(TYPE_INCOME, tempId)

        /** Borra la caché remota al cerrar sesión o cambiar de cuenta. */
        suspend fun clearCache() =
            mutex.withLock {
                cache.withTransaction {
                    cache.pendingSyncDao().deleteAll()
                    cache.expenseDao().deleteAllItems()
                    cache.expenseDao().deleteAll()
                    cache.incomeDao().deleteAll()
                    cache.categoryDao().deleteAll()
                    cache.paymentSourceDao().deleteAll()
                }
                status.reset()
            }

        private suspend fun discard(
            type: String,
            tempId: Long,
        ) {
            cache.pendingSyncDao().deleteByTemp(type, tempId)
            status.pending(cache.pendingSyncDao().count())
        }

        /** Actualiza el payload de una fila temporal editada antes de sincronizar. */
        suspend fun replacePendingExpense(
            draft: ExpenseDraft,
            tempId: Long,
        ) {
            cache.pendingSyncDao().deleteByTemp(TYPE_EXPENSE, tempId)
            enqueueExpense(draft, tempId)
        }

        suspend fun replacePendingIncome(
            draft: IncomeDraft,
            tempId: Long,
        ) {
            cache.pendingSyncDao().deleteByTemp(TYPE_INCOME, tempId)
            enqueueIncome(draft, tempId)
        }

        private suspend fun retryPending() {
            val operations = cache.pendingSyncDao().all()
            for (operation in operations) {
                try {
                    when (operation.type) {
                        TYPE_EXPENSE -> {
                            val request =
                                json.decodeFromString(ExpenseRequestDto.serializer(), operation.payload)
                            api.createExpense(request)
                        }

                        TYPE_INCOME -> {
                            val request =
                                json.decodeFromString(IncomeRequestDto.serializer(), operation.payload)
                            api.createIncome(request)
                        }

                        else -> error("Tipo de operación desconocido: ${operation.type}")
                    }
                    cache.withTransaction {
                        cache.pendingSyncDao().delete(operation.id)
                        when (operation.type) {
                            TYPE_EXPENSE -> cache.expenseDao().deleteById(operation.tempId)
                            TYPE_INCOME -> cache.incomeDao().deleteById(operation.tempId)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    throw e
                } catch (t: Throwable) {
                    // Error de validación/servidor: se conserva la fila y se
                    // marca el motivo; no se pierde lo que escribió la persona.
                    cache.pendingSyncDao().markFailed(operation.id, t.message)
                }
            }
        }

        private suspend fun refreshAll() {
            val now = clock.now().toEpochMilliseconds()
            val categories =
                api
                    .listCategories()
                    .data
                    ?.categories
                    .orEmpty()
                    .map { it.toDomain().toCacheEntity(now) }
            val sources =
                api
                    .listSources()
                    .data
                    ?.sources
                    .orEmpty()
                    .map { it.toDomain().toCacheEntity(now) }
            val expenses =
                api
                    .listExpenses(null, null, null, null, null)
                    .data
                    ?.expenses
                    .orEmpty()
                    .map { it.toDomain() }
            val incomes =
                api
                    .listIncomes(null, null, null, null, null)
                    .data
                    ?.incomes
                    .orEmpty()
                    .map { it.toDomain() }

            cache.withTransaction {
                // Las filas temporales (id < 0) no se tocan.
                cache.expenseDao().deleteRemoteItems()
                cache.expenseDao().deleteRemote()
                cache.incomeDao().deleteRemote()
                if (categories.isNotEmpty()) cache.categoryDao().upsertAll(categories)
                if (sources.isNotEmpty()) cache.paymentSourceDao().upsertAll(sources)
                expenses.forEach { expense ->
                    cache.expenseDao().insert(expense.toCacheEntity(now))
                    val items = expense.itemsAsCacheEntities()
                    if (items.isNotEmpty()) cache.expenseDao().insertItems(items)
                }
                if (incomes.isNotEmpty()) cache.incomeDao().insertAll(incomes.map { it.toCacheEntity(now) })
            }
        }

        private companion object {
            const val TYPE_EXPENSE = "expense"
            const val TYPE_INCOME = "income"
            const val STALE_MS = 120_000L
        }
    }
