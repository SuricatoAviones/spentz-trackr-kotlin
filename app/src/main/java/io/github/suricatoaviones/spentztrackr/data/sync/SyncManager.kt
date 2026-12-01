package io.github.suricatoaviones.spentztrackr.data.sync

import androidx.room.withTransaction
import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.entity.PendingSyncEntity
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ExpenseRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.IncomeRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.isTransientNetworkFailure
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
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Motor de sincronización remota (F14b/F15):
 *
 * - cachea catálogos y movimientos en `spentz-remote-cache.db`;
 * - encola altas, ediciones y borrados de gastos/ingresos;
 * - al volver la red reintenta la cola y refresca la caché.
 *
 * Conflicto: el servidor es la verdad para filas existentes. Una edición
 * offline se aplica de forma optimista en la caché y se envía después; no hay
 * versionado en el backend, así que la última escritura gana. Si el servidor
 * rechaza la operación, se conserva el cambio local y el error queda visible.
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

        /** Refresco perezoso desde las pantallas; no repite si acaba de intentarlo. */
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
                val failures = retryPending()
                val pending = cache.pendingSyncDao().all()
                if (failures > 0) {
                    // No se refresca para no pisar las filas con cambios locales
                    // que el servidor todavía no aceptó.
                    val failed = pending.firstOrNull { it.lastError != null }
                    status.failure(
                        pending = pending.size,
                        message = failed?.lastError,
                        offline = false,
                        at = clock.now().toEpochMilliseconds(),
                    )
                    false
                } else {
                    refreshAll()
                    status.success(
                        pending = cache.pendingSyncDao().count(),
                        at = clock.now().toEpochMilliseconds(),
                    )
                    true
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) { status.markRunning(false) }
                throw e
            } catch (t: Throwable) {
                val transient = t.isTransientNetworkFailure()
                status.failure(
                    pending = runCatching { cache.pendingSyncDao().count() }.getOrDefault(0),
                    message = if (transient) null else t.message,
                    offline = transient,
                    at = clock.now().toEpochMilliseconds(),
                )
                false
            }
        }

        suspend fun enqueueExpense(
            draft: ExpenseDraft,
            tempId: Long,
        ) = enqueue(
            type = SyncOperationType.EXPENSE_CREATE,
            targetId = tempId,
            payload = json.encodeToString(ExpenseRequestDto.serializer(), draft.toRequestDto()),
            replacedTypes = listOf(SyncOperationType.EXPENSE_CREATE),
        )

        suspend fun enqueueIncome(
            draft: IncomeDraft,
            tempId: Long,
        ) = enqueue(
            type = SyncOperationType.INCOME_CREATE,
            targetId = tempId,
            payload = json.encodeToString(IncomeRequestDto.serializer(), draft.toRequestDto()),
            replacedTypes = listOf(SyncOperationType.INCOME_CREATE),
        )

        suspend fun enqueueExpenseUpdate(
            draft: ExpenseDraft,
            expenseId: Long,
        ) = enqueue(
            type = SyncOperationType.EXPENSE_UPDATE,
            targetId = expenseId,
            payload = json.encodeToString(ExpenseRequestDto.serializer(), draft.toRequestDto()),
            replacedTypes = listOf(SyncOperationType.EXPENSE_UPDATE),
        )

        suspend fun enqueueIncomeUpdate(
            draft: IncomeDraft,
            incomeId: Long,
        ) = enqueue(
            type = SyncOperationType.INCOME_UPDATE,
            targetId = incomeId,
            payload = json.encodeToString(IncomeRequestDto.serializer(), draft.toRequestDto()),
            replacedTypes = listOf(SyncOperationType.INCOME_UPDATE),
        )

        suspend fun enqueueExpenseDelete(expenseId: Long) =
            enqueue(
                type = SyncOperationType.EXPENSE_DELETE,
                targetId = expenseId,
                payload = "",
                replacedTypes =
                    listOf(
                        SyncOperationType.EXPENSE_UPDATE,
                        SyncOperationType.EXPENSE_DELETE,
                    ),
            )

        suspend fun enqueueIncomeDelete(incomeId: Long) =
            enqueue(
                type = SyncOperationType.INCOME_DELETE,
                targetId = incomeId,
                payload = "",
                replacedTypes =
                    listOf(
                        SyncOperationType.INCOME_UPDATE,
                        SyncOperationType.INCOME_DELETE,
                    ),
            )

        suspend fun discardExpense(tempId: Long) =
            discard(
                tempId = tempId,
                types =
                    listOf(
                        SyncOperationType.EXPENSE_CREATE,
                        SyncOperationType.EXPENSE_UPDATE,
                        SyncOperationType.EXPENSE_DELETE,
                    ),
            )

        suspend fun discardIncome(tempId: Long) =
            discard(
                tempId = tempId,
                types =
                    listOf(
                        SyncOperationType.INCOME_CREATE,
                        SyncOperationType.INCOME_UPDATE,
                        SyncOperationType.INCOME_DELETE,
                    ),
            )

        /** Un refresco no debe resucitar una fila borrada localmente. */
        suspend fun isExpenseDeleted(expenseId: Long): Boolean =
            cache.pendingSyncDao().findByTemp(SyncOperationType.EXPENSE_DELETE, expenseId) != null

        suspend fun isIncomeDeleted(incomeId: Long): Boolean =
            cache.pendingSyncDao().findByTemp(SyncOperationType.INCOME_DELETE, incomeId) != null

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

        /** Actualiza el payload de una fila temporal editada antes de sincronizar. */
        suspend fun replacePendingExpense(
            draft: ExpenseDraft,
            tempId: Long,
        ) = enqueueExpense(draft, tempId)

        suspend fun replacePendingIncome(
            draft: IncomeDraft,
            tempId: Long,
        ) = enqueueIncome(draft, tempId)

        private suspend fun enqueue(
            type: String,
            targetId: Long,
            payload: String,
            replacedTypes: List<String>,
        ) {
            cache.withTransaction {
                replacedTypes.forEach { cache.pendingSyncDao().deleteByTemp(it, targetId) }
                cache.pendingSyncDao().insert(
                    PendingSyncEntity(
                        type = type,
                        tempId = targetId,
                        payload = payload,
                        createdAt = clock.now().toEpochMilliseconds(),
                    ),
                )
            }
            status.pending(cache.pendingSyncDao().count())
            scheduler.schedule()
        }

        private suspend fun discard(
            tempId: Long,
            types: List<String>,
        ) {
            cache.withTransaction {
                types.forEach { cache.pendingSyncDao().deleteByTemp(it, tempId) }
            }
            status.pending(cache.pendingSyncDao().count())
        }

        /** Devuelve cuántas operaciones quedaron marcadas con error. */
        private suspend fun retryPending(): Int {
            val operations = cache.pendingSyncDao().all()
            var failures = 0
            for (operation in operations) {
                try {
                    val applied = apply(operation)
                    cache.withTransaction {
                        cache.pendingSyncDao().delete(operation.id)
                        when {
                            operation.type == SyncOperationType.EXPENSE_CREATE ->
                                cache.expenseDao().deleteById(operation.tempId)

                            operation.type == SyncOperationType.INCOME_CREATE ->
                                cache.incomeDao().deleteById(operation.tempId)

                            operation.type == SyncOperationType.EXPENSE_UPDATE && !applied ->
                                cache.expenseDao().deleteById(operation.tempId)

                            operation.type == SyncOperationType.INCOME_UPDATE && !applied ->
                                cache.incomeDao().deleteById(operation.tempId)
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
                    failures++
                }
            }
            return failures
        }

        /**
         * `false` significa que el servidor ya no tiene la fila (404): la
         * edición no se puede aplicar y el servidor gana.
         */
        private suspend fun apply(operation: PendingSyncEntity): Boolean =
            when (operation.type) {
                SyncOperationType.EXPENSE_CREATE -> {
                    val request = json.decodeFromString(ExpenseRequestDto.serializer(), operation.payload)
                    api.createExpense(request)
                    true
                }

                SyncOperationType.INCOME_CREATE -> {
                    val request = json.decodeFromString(IncomeRequestDto.serializer(), operation.payload)
                    api.createIncome(request)
                    true
                }

                SyncOperationType.EXPENSE_UPDATE -> {
                    val request = json.decodeFromString(ExpenseRequestDto.serializer(), operation.payload)
                    try {
                        api.updateExpense(operation.tempId, request)
                        true
                    } catch (e: HttpException) {
                        if (e.code() == 404) false else throw e
                    }
                }

                SyncOperationType.INCOME_UPDATE -> {
                    val request = json.decodeFromString(IncomeRequestDto.serializer(), operation.payload)
                    try {
                        api.updateIncome(operation.tempId, request)
                        true
                    } catch (e: HttpException) {
                        if (e.code() == 404) false else throw e
                    }
                }

                SyncOperationType.EXPENSE_DELETE -> {
                    deleteExpenseTolerant(operation.tempId)
                    true
                }

                SyncOperationType.INCOME_DELETE -> {
                    deleteIncomeTolerant(operation.tempId)
                    true
                }

                else -> error("Tipo de operación desconocido: ${operation.type}")
            }

        private suspend fun deleteExpenseTolerant(expenseId: Long) {
            try {
                api.deleteExpense(expenseId)
            } catch (e: HttpException) {
                if (e.code() != 404) throw e
            }
        }

        private suspend fun deleteIncomeTolerant(incomeId: Long) {
            try {
                api.deleteIncome(incomeId)
            } catch (e: HttpException) {
                if (e.code() != 404) throw e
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
                // Se relee la cola dentro de la transacción para no pisar una
                // edición/borrado que se encoló mientras llegaba la respuesta.
                val pending = cache.pendingSyncDao().all()
                val deletedExpenses =
                    pending
                        .filter { it.type == SyncOperationType.EXPENSE_DELETE }
                        .mapTo(mutableSetOf()) { it.tempId }
                val deletedIncomes =
                    pending
                        .filter { it.type == SyncOperationType.INCOME_DELETE }
                        .mapTo(mutableSetOf()) { it.tempId }
                val editedExpenses =
                    pending
                        .filter { it.type == SyncOperationType.EXPENSE_UPDATE }
                        .map { it.tempId }
                val editedIncomes =
                    pending
                        .filter { it.type == SyncOperationType.INCOME_UPDATE }
                        .map { it.tempId }

                // Las filas con edición pendiente se conservan tal cual; los
                // borrados pendientes ya no están en la caché.
                if (editedExpenses.isEmpty()) {
                    cache.expenseDao().deleteRemoteItems()
                    cache.expenseDao().deleteRemote()
                } else {
                    cache.expenseDao().deleteRemoteItemsExcept(editedExpenses)
                    cache.expenseDao().deleteRemoteExcept(editedExpenses)
                }
                if (editedIncomes.isEmpty()) {
                    cache.incomeDao().deleteRemote()
                } else {
                    cache.incomeDao().deleteRemoteExcept(editedIncomes)
                }
                if (categories.isNotEmpty()) cache.categoryDao().upsertAll(categories)
                if (sources.isNotEmpty()) cache.paymentSourceDao().upsertAll(sources)
                expenses
                    .filter { it.id !in deletedExpenses && it.id !in editedExpenses }
                    .forEach { expense ->
                        cache.expenseDao().insert(expense.toCacheEntity(now))
                        val items = expense.itemsAsCacheEntities()
                        if (items.isNotEmpty()) cache.expenseDao().insertItems(items)
                    }
                incomes
                    .filter { it.id !in deletedIncomes && it.id !in editedIncomes }
                    .forEach { income -> cache.incomeDao().insert(income.toCacheEntity(now)) }
            }
        }

        private companion object {
            const val STALE_MS = 120_000L
        }
    }
