package io.github.suricatoaviones.spentztrackr.data.repository

import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.toDomain
import io.github.suricatoaviones.spentztrackr.data.local.toEntity
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.isTransientNetworkFailure
import io.github.suricatoaviones.spentztrackr.data.remote.toDomain
import io.github.suricatoaviones.spentztrackr.data.remote.toRequestDto
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.data.sync.SyncManager
import io.github.suricatoaviones.spentztrackr.data.sync.nextTempId
import io.github.suricatoaviones.spentztrackr.data.sync.toCacheEntity
import io.github.suricatoaviones.spentztrackr.di.LocalSource
import io.github.suricatoaviones.spentztrackr.di.RemoteCacheDatabase
import io.github.suricatoaviones.spentztrackr.di.RemoteSource
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.Income
import io.github.suricatoaviones.spentztrackr.domain.model.IncomeDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.IncomeFilter
import io.github.suricatoaviones.spentztrackr.domain.repository.IncomeRepository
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

/** Ingresos — local/remoto/delegador, como los gastos (ADR-A01). */
@Singleton
class LocalIncomeRepository
    @Inject
    constructor(
        private val database: SpentzDatabase,
        private val conversion: ConversionService,
    ) : IncomeRepository {
        override fun observe(filter: IncomeFilter): Flow<List<Income>> =
            database
                .incomeDao()
                .observeFiltered(
                    from = filter.from?.toString(),
                    to = filter.to?.toString(),
                    currency = filter.currency,
                    categoryId = filter.categoryId,
                    search = filter.search?.takeIf { it.isNotBlank() },
                ).map { rows -> rows.map { it.toDomain() } }

        override suspend fun find(id: Long): Income? = database.incomeDao().findById(id)?.toDomain()

        override suspend fun save(draft: IncomeDraft): Long {
            val now = System.currentTimeMillis()
            val frozen = conversion.convert(draft.currency, draft.amount, commission = null, rate = draft.exchangeRate)
            return database.incomeDao().insert(draft.toEntity(frozen, now))
        }

        override suspend fun update(
            id: Long,
            draft: IncomeDraft,
        ) {
            val now = System.currentTimeMillis()
            val frozen = conversion.convert(draft.currency, draft.amount, commission = null, rate = draft.exchangeRate)
            database.incomeDao().update(draft.toEntity(frozen, now, id))
        }

        override suspend fun delete(id: Long) {
            database.incomeDao().deleteById(id)
        }
    }

@Singleton
class RemoteIncomeRepository
    @Inject
    constructor(
        private val api: SpentzApi,
        @RemoteCacheDatabase private val cache: SpentzDatabase,
        private val conversion: ConversionService,
        private val sync: SyncManager,
    ) : IncomeRepository {
        private val tempIds = Mutex()

        override fun observe(filter: IncomeFilter): Flow<List<Income>> =
            channelFlow {
                launch {
                    cache
                        .incomeDao()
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

        override suspend fun find(id: Long): Income? {
            if (sync.isIncomeDeleted(id)) return null
            cached(id)?.let { return it }
            if (id < 0) return null
            return try {
                api
                    .getIncome(id)
                    .data
                    ?.toDomain()
                    ?.also { cacheIncome(it) }
            } catch (e: IOException) {
                null
            }
        }

        override suspend fun save(draft: IncomeDraft): Long =
            try {
                val id =
                    api.createIncome(draft.toRequestDto()).data?.id
                        ?: error("Respuesta de creación sin id")
                runCatching {
                    api
                        .getIncome(id)
                        .data
                        ?.toDomain()
                        ?.let { cacheIncome(it) }
                }
                id
            } catch (e: Throwable) {
                if (e.isTransientNetworkFailure()) saveOffline(draft) else throw e
            }

        override suspend fun update(
            id: Long,
            draft: IncomeDraft,
        ) {
            if (id < 0) {
                cache.incomeDao().insert(
                    draft.toCacheEntity(
                        id = id,
                        frozen = conversion.convert(draft.currency, draft.amount, rate = draft.exchangeRate),
                        now = System.currentTimeMillis(),
                    ),
                )
                sync.replacePendingIncome(draft, id)
                return
            }
            val frozen = conversion.convert(draft.currency, draft.amount, rate = draft.exchangeRate)
            cache.incomeDao().insert(draft.toCacheEntity(id, frozen, System.currentTimeMillis()))
            sync.enqueueIncomeUpdate(draft, id)
        }

        override suspend fun delete(id: Long) {
            if (id < 0) {
                cache.incomeDao().deleteById(id)
                sync.discardIncome(id)
                return
            }
            cache.incomeDao().deleteById(id)
            sync.enqueueIncomeDelete(id)
        }

        private suspend fun saveOffline(draft: IncomeDraft): Long =
            tempIds.withLock {
                val frozen = conversion.convert(draft.currency, draft.amount, rate = draft.exchangeRate)
                val tempId = nextTempId(cache.incomeDao().minId())
                cache.incomeDao().insert(draft.toCacheEntity(tempId, frozen, System.currentTimeMillis()))
                sync.enqueueIncome(draft, tempId)
                tempId
            }

        private suspend fun cached(id: Long): Income? = cache.incomeDao().findById(id)?.toDomain()

        private suspend fun cacheIncome(income: Income) {
            cache.incomeDao().insert(income.toCacheEntity(System.currentTimeMillis()))
        }
    }

@Singleton
class DelegatingIncomeRepository
    @Inject
    constructor(
        @LocalSource private val local: IncomeRepository,
        @RemoteSource private val remote: IncomeRepository,
        private val settings: SettingsStore,
    ) : IncomeRepository {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observe(filter: IncomeFilter): Flow<List<Income>> =
            settings.settings
                .map { it.mode }
                .distinctUntilChanged()
                .flatMapLatest { mode ->
                    if (mode == AppMode.REMOTE) remote.observe(filter) else local.observe(filter)
                }

        override suspend fun find(id: Long): Income? = active().find(id)

        override suspend fun save(draft: IncomeDraft): Long = active().save(draft)

        override suspend fun update(
            id: Long,
            draft: IncomeDraft,
        ) = active().update(id, draft)

        override suspend fun delete(id: Long) = active().delete(id)

        private suspend fun active(): IncomeRepository = if (settings.snapshot().mode == AppMode.REMOTE) remote else local
    }
