package io.github.suricatoaviones.spentztrackr.data.repository

import androidx.room.withTransaction
import io.github.suricatoaviones.spentztrackr.data.local.ReceiptStore
import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseItemEntity
import io.github.suricatoaviones.spentztrackr.data.local.toDomain
import io.github.suricatoaviones.spentztrackr.data.local.toEntity
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.isTransientNetworkFailure
import io.github.suricatoaviones.spentztrackr.data.remote.toDomain
import io.github.suricatoaviones.spentztrackr.data.remote.toRequestDto
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.data.sync.SyncManager
import io.github.suricatoaviones.spentztrackr.data.sync.itemsAsCacheEntities
import io.github.suricatoaviones.spentztrackr.data.sync.nextTempId
import io.github.suricatoaviones.spentztrackr.data.sync.toCacheEntity
import io.github.suricatoaviones.spentztrackr.di.LocalSource
import io.github.suricatoaviones.spentztrackr.di.RemoteCacheDatabase
import io.github.suricatoaviones.spentztrackr.di.RemoteSource
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.ExpenseFilter
import io.github.suricatoaviones.spentztrackr.domain.repository.ExpenseRepository
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gastos — tres implementaciones del mismo contrato (ADR-A01): local (Room,
 * la app congela con [ConversionService]), remoto (API, congela el backend)
 * y el delegador que escoge según el modo activo.
 */
@Singleton
class LocalExpenseRepository
    @Inject
    constructor(
        private val database: SpentzDatabase,
        private val conversion: ConversionService,
        private val receipts: ReceiptStore,
    ) : ExpenseRepository {
        override fun observe(filter: ExpenseFilter): Flow<List<Expense>> =
            database
                .expenseDao()
                .observeFiltered(
                    from = filter.from?.toString(),
                    to = filter.to?.toString(),
                    currency = filter.currency,
                    categoryId = filter.categoryId,
                    search = filter.search?.takeIf { it.isNotBlank() },
                ).map { rows -> rows.map { it.toDomain() } }

        override suspend fun find(id: Long): Expense? = database.expenseDao().findWithItems(id)?.toDomain()

        override suspend fun save(draft: ExpenseDraft): Long {
            val now = System.currentTimeMillis()
            val frozen = conversion.convertExpense(draft)
            return database.withTransaction {
                val id = database.expenseDao().insert(draft.toEntity(frozen, now))
                insertItems(draft, id, now)
                id
            }
        }

        override suspend fun update(
            id: Long,
            draft: ExpenseDraft,
        ) {
            val now = System.currentTimeMillis()
            // Como el backend: editar recalcula el congelado con la tasa editada.
            val frozen = conversion.convertExpense(draft)
            val previousReceipt =
                database
                    .expenseDao()
                    .findWithItems(id)
                    ?.expense
                    ?.receiptPath
            database.withTransaction {
                database.expenseDao().update(draft.toEntity(frozen, now, id))
                database.expenseDao().deleteItemsByExpense(id)
                insertItems(draft, id, now)
            }
            if (previousReceipt != draft.receiptPath) receipts.delete(previousReceipt)
        }

        override suspend fun delete(id: Long) {
            val receipt =
                database
                    .expenseDao()
                    .findWithItems(id)
                    ?.expense
                    ?.receiptPath
            database.expenseDao().deleteById(id)
            receipts.delete(receipt)
        }

        private suspend fun insertItems(
            draft: ExpenseDraft,
            expenseId: Long,
            now: Long,
        ) {
            if (draft.items.isEmpty()) return
            database.expenseDao().insertItems(
                draft.items.map { item ->
                    val frozenItem = conversion.convertItem(item)
                    ExpenseItemEntity(
                        expenseId = expenseId,
                        currency = item.currency,
                        amount = item.amount.toCanonicalString(),
                        exchangeRate = item.exchangeRate?.toCanonicalString(),
                        usdAmount = frozenItem.usd.toCanonicalString(),
                        usdtAmount = frozenItem.usdt.toCanonicalString(),
                        createdAt = now,
                        updatedAt = now,
                    )
                },
            )
        }
    }

@Singleton
class RemoteExpenseRepository
    @Inject
    constructor(
        private val api: SpentzApi,
        @RemoteCacheDatabase private val cache: SpentzDatabase,
        private val conversion: ConversionService,
        private val sync: SyncManager,
    ) : ExpenseRepository {
        private val tempIds = Mutex()

        /**
         * Caché primero: Room emite al instante (aunque no haya red) y en
         * paralelo se refresca contra la API con throttle.
         */
        override fun observe(filter: ExpenseFilter): Flow<List<Expense>> =
            channelFlow {
                launch {
                    cache
                        .expenseDao()
                        .observeFiltered(
                            from = filter.from?.toString(),
                            to = filter.to?.toString(),
                            currency = filter.currency,
                            categoryId = filter.categoryId,
                            search = filter.search?.takeIf { it.isNotBlank() },
                        ).collect { rows -> send(rows.map { it.toDomain() }) }
                }
                launch { runCatching { sync.refreshIfStale() } }
            }

        override suspend fun find(id: Long): Expense? {
            if (sync.isExpenseDeleted(id)) return null
            cached(id)?.let { return it }
            if (id < 0) return null
            return try {
                api
                    .getExpense(id)
                    .data
                    ?.toDomain()
                    ?.also { cacheExpense(it) }
            } catch (e: IOException) {
                null
            }
        }

        override suspend fun save(draft: ExpenseDraft): Long =
            try {
                val id =
                    api.createExpense(draft.toRequestDto()).data?.id
                        ?: error("Respuesta de creación sin id")
                runCatching {
                    api
                        .getExpense(id)
                        .data
                        ?.toDomain()
                        ?.let { cacheExpense(it) }
                }
                id
            } catch (e: Throwable) {
                if (e.isTransientNetworkFailure()) saveOffline(draft) else throw e
            }

        override suspend fun update(
            id: Long,
            draft: ExpenseDraft,
        ) {
            if (id < 0) {
                val frozen = conversion.convertExpense(draft)
                cache.withTransaction {
                    cache.expenseDao().deleteItemsByExpense(id)
                    cache.expenseDao().insert(draft.toCacheEntity(id, frozen, System.currentTimeMillis()))
                    draft.items.forEach { item ->
                        cache.expenseDao().insertItems(
                            listOf(item.toCacheEntity(id, conversion.convertItem(item), System.currentTimeMillis())),
                        )
                    }
                }
                sync.replacePendingExpense(draft, id)
                return
            }
            val frozen = conversion.convertExpense(draft)
            val now = System.currentTimeMillis()
            cache.withTransaction {
                cache.expenseDao().deleteItemsByExpense(id)
                cache.expenseDao().insert(draft.toCacheEntity(id, frozen, now))
                draft.items.forEach { item ->
                    cache.expenseDao().insertItems(
                        listOf(item.toCacheEntity(id, conversion.convertItem(item), now)),
                    )
                }
            }
            sync.enqueueExpenseUpdate(draft, id)
        }

        override suspend fun delete(id: Long) {
            if (id < 0) {
                cache.expenseDao().deleteById(id)
                sync.discardExpense(id)
                return
            }
            cache.expenseDao().deleteById(id)
            sync.enqueueExpenseDelete(id)
        }

        private suspend fun saveOffline(draft: ExpenseDraft): Long =
            tempIds.withLock {
                val frozen = conversion.convertExpense(draft)
                val now = System.currentTimeMillis()
                val tempId = nextTempId(cache.expenseDao().minId())
                cache.withTransaction {
                    cache.expenseDao().insert(draft.toCacheEntity(tempId, frozen, now))
                    draft.items.forEach { item ->
                        cache.expenseDao().insertItems(
                            listOf(item.toCacheEntity(tempId, conversion.convertItem(item), now)),
                        )
                    }
                }
                sync.enqueueExpense(draft, tempId)
                tempId
            }

        private suspend fun cached(id: Long): Expense? = cache.expenseDao().findWithItems(id)?.toDomain()

        private suspend fun cacheExpense(expense: Expense) {
            val now = System.currentTimeMillis()
            cache.withTransaction {
                cache.expenseDao().deleteItemsByExpense(expense.id)
                cache.expenseDao().insert(expense.toCacheEntity(now))
                val items = expense.itemsAsCacheEntities()
                if (items.isNotEmpty()) cache.expenseDao().insertItems(items)
            }
        }
    }

@Singleton
class DelegatingExpenseRepository
    @Inject
    constructor(
        @LocalSource private val local: ExpenseRepository,
        @RemoteSource private val remote: ExpenseRepository,
        private val settings: SettingsStore,
    ) : ExpenseRepository {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observe(filter: ExpenseFilter): Flow<List<Expense>> =
            settings.settings
                .map { it.mode }
                .distinctUntilChanged()
                .flatMapLatest { mode ->
                    if (mode == AppMode.REMOTE) remote.observe(filter) else local.observe(filter)
                }

        override suspend fun find(id: Long): Expense? = active().find(id)

        override suspend fun save(draft: ExpenseDraft): Long = active().save(draft)

        override suspend fun update(
            id: Long,
            draft: ExpenseDraft,
        ) = active().update(id, draft)

        override suspend fun delete(id: Long) = active().delete(id)

        private suspend fun active(): ExpenseRepository = if (settings.snapshot().mode == AppMode.REMOTE) remote else local
    }
