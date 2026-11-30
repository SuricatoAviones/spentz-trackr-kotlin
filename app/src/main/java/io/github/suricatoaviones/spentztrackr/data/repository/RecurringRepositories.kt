package io.github.suricatoaviones.spentztrackr.data.repository

import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.toDomain
import io.github.suricatoaviones.spentztrackr.data.local.toEntity
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDomain
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toRequestDto
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.di.LocalSource
import io.github.suricatoaviones.spentztrackr.di.RemoteSource
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPayment
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.RecurringPaymentRepository
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

@Singleton
class LocalRecurringPaymentRepository
    @Inject
    constructor(
        private val database: SpentzDatabase,
        private val conversion: ConversionService,
        private val clock: Clock,
    ) : RecurringPaymentRepository {
        override fun observeAll(): Flow<List<RecurringPayment>> =
            database.recurringPaymentDao().observeAll().map { rows -> rows.map { it.toDomain() } }

        override suspend fun find(id: Long): RecurringPayment? = database.recurringPaymentDao().findById(id)?.toDomain()

        override suspend fun save(draft: RecurringPaymentDraft): Long {
            val frozen = conversion.convert(draft.currency, draft.amount, null, draft.exchangeRate)
            return database.recurringPaymentDao().insert(draft.toEntity(frozen, System.currentTimeMillis()))
        }

        override suspend fun update(
            id: Long,
            draft: RecurringPaymentDraft,
        ) {
            val frozen = conversion.convert(draft.currency, draft.amount, null, draft.exchangeRate)
            database.recurringPaymentDao().update(draft.toEntity(frozen, System.currentTimeMillis(), id))
        }

        override suspend fun delete(id: Long) = database.recurringPaymentDao().deleteById(id)

        override suspend fun markPaid(id: Long) {
            val payment = database.recurringPaymentDao().findById(id) ?: return
            val today = clock.todayIn(TimeZone.currentSystemDefault())
            database.recurringPaymentDao().markPaid(
                id = id,
                lastPaidAt = today.toString(),
                nextDueDate = payment.frequency.advance(today).toString(),
                updatedAt = System.currentTimeMillis(),
            )
        }

        override suspend fun due(): List<RecurringPayment> {
            val today = clock.todayIn(TimeZone.currentSystemDefault())
            return database.recurringPaymentDao().due(today.toString()).map { it.toDomain() }
        }
    }

@Singleton
class RemoteRecurringPaymentRepository
    @Inject
    constructor(
        private val api: SpentzApi,
    ) : RecurringPaymentRepository {
        override fun observeAll(): Flow<List<RecurringPayment>> =
            flow {
                emit(
                    api
                        .listRecurringPayments()
                        .data
                        ?.payments
                        .orEmpty()
                        .map { it.toDomain() },
                )
            }

        override suspend fun find(id: Long): RecurringPayment? =
            api
                .getRecurringPayment(id)
                .data
                ?.payment
                ?.toDomain()

        override suspend fun save(draft: RecurringPaymentDraft): Long =
            api.createRecurringPayment(draft.toRequestDto()).data?.id ?: error("Respuesta sin id")

        override suspend fun update(
            id: Long,
            draft: RecurringPaymentDraft,
        ) {
            api.updateRecurringPayment(id, draft.toRequestDto())
        }

        override suspend fun delete(id: Long) {
            api.deleteRecurringPayment(id)
        }

        override suspend fun markPaid(id: Long) {
            api.payRecurringPayment(id)
        }

        override suspend fun due(): List<RecurringPayment> =
            api
                .listRecurringPayments(due = true)
                .data
                ?.payments
                .orEmpty()
                .map { it.toDomain() }
    }

@Singleton
class DelegatingRecurringPaymentRepository
    @Inject
    constructor(
        @LocalSource private val local: RecurringPaymentRepository,
        @RemoteSource private val remote: RecurringPaymentRepository,
        private val settings: SettingsStore,
    ) : RecurringPaymentRepository {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observeAll(): Flow<List<RecurringPayment>> =
            settings.settings
                .map { it.mode }
                .distinctUntilChanged()
                .flatMapLatest { mode -> if (mode == AppMode.REMOTE) remote.observeAll() else local.observeAll() }

        override suspend fun find(id: Long): RecurringPayment? = active().find(id)

        override suspend fun save(draft: RecurringPaymentDraft): Long = active().save(draft)

        override suspend fun update(
            id: Long,
            draft: RecurringPaymentDraft,
        ) = active().update(id, draft)

        override suspend fun delete(id: Long) = active().delete(id)

        override suspend fun markPaid(id: Long) = active().markPaid(id)

        override suspend fun due(): List<RecurringPayment> = active().due()

        private suspend fun active(): RecurringPaymentRepository = if (settings.snapshot().mode == AppMode.REMOTE) remote else local
    }
