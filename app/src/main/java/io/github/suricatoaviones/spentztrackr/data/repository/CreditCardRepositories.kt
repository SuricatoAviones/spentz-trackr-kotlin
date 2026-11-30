package io.github.suricatoaviones.spentztrackr.data.repository

import androidx.room.withTransaction
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardPaymentEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardStatementEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardWithRelations
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.PaymentSourceEntity
import io.github.suricatoaviones.spentztrackr.data.local.toDomain
import io.github.suricatoaviones.spentztrackr.data.local.toEntity
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDetail
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toWithSummary
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.di.LocalSource
import io.github.suricatoaviones.spentztrackr.di.RemoteSource
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.CardCharge
import io.github.suricatoaviones.spentztrackr.domain.model.CardPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardCycle
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDetail
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardWithSummary
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.StatementDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.CreditCardRepository
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

@Singleton
class LocalCreditCardRepository
    @Inject
    constructor(
        private val database: SpentzDatabase,
        private val conversion: ConversionService,
        private val clock: Clock,
    ) : CreditCardRepository {
        private fun today(): LocalDate = clock.todayIn(TimeZone.currentSystemDefault())

        override fun observeAll(): Flow<List<CreditCardWithSummary>> =
            combine(
                database.creditCardDao().observeAll(),
                database.expenseDao().observeForCards(),
            ) { rows, expenses ->
                // Los consumos son gastos normales: el saldo proyectado debe
                // reaccionar a la tabla `expenses`, no solo a la tarjeta.
                rows.map { row ->
                    val card = row.toDomain()
                    val sourceId = row.card.paymentSourceId
                    val charges =
                        expenses
                            .filter { sourceId != null && it.paymentSourceId == sourceId }
                            .map { it.toLiteExpense() }
                    CreditCardWithSummary(card = card, summary = CreditCardCycle.summary(card, charges, today()))
                }
            }

        override suspend fun find(id: Long): CreditCardDetail? {
            val row = database.creditCardDao().findById(id) ?: return null
            val card = row.toDomain()
            val categories =
                database
                    .categoryDao()
                    .observeAll()
                    .first()
                    .associateBy { it.id }
            val recent =
                card.paymentSourceId
                    ?.let { source ->
                        database.expenseDao().recentForSource(source, RECENT_CHARGES).map { it.toCardCharge(categories) }
                    }.orEmpty()
            return CreditCardDetail(card = card, summary = CreditCardCycle.summary(card, charges(row), today()), recentCharges = recent)
        }

        override suspend fun save(draft: CreditCardDraft): Long {
            val now = System.currentTimeMillis()
            return database.withTransaction {
                val sourceId =
                    database.paymentSourceDao().insert(
                        PaymentSourceEntity(
                            name = sourceName(draft),
                            icon = draft.icon,
                            color = draft.color,
                            isSystem = false,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                database.creditCardDao().insert(draft.toEntity(now, sourceId))
            }
        }

        override suspend fun update(
            id: Long,
            draft: CreditCardDraft,
        ) {
            val now = System.currentTimeMillis()
            val existing = database.creditCardDao().findById(id) ?: return
            database.withTransaction {
                database.creditCardDao().update(draft.toEntity(now, existing.card.paymentSourceId, id, existing.card.createdAt))
                existing.card.paymentSourceId?.let { sourceId ->
                    val source = database.paymentSourceDao().findById(sourceId) ?: return@let
                    database.paymentSourceDao().update(
                        source.copy(
                            name = sourceName(draft),
                            icon = draft.icon,
                            color = draft.color,
                            updatedAt = now,
                        ),
                    )
                }
            }
        }

        override suspend fun delete(id: Long) {
            val existing = database.creditCardDao().findById(id) ?: return
            database.withTransaction {
                database.creditCardDao().deleteById(id)
                existing.card.paymentSourceId?.let { sourceId ->
                    if (database.expenseDao().countBySource(sourceId) == 0) {
                        database.paymentSourceDao().deleteById(sourceId)
                    }
                }
            }
        }

        override suspend fun addStatement(
            cardId: Long,
            draft: StatementDraft,
        ) {
            val row = database.creditCardDao().findById(cardId) ?: return
            val card = row.toDomain()
            val now = System.currentTimeMillis()
            val frozen = conversion.convert(card.currency, draft.closingBalance, null, draft.exchangeRate)
            val rate = draft.exchangeRate.takeIf { card.currency == CurrencyCode.VES }
            database.creditCardDao().insertStatement(
                CreditCardStatementEntity(
                    creditCardId = cardId,
                    cutDate = draft.cutDate.toString(),
                    dueDate = (draft.dueDate ?: CreditCardCycle.dueDateFor(card, draft.cutDate)).toString(),
                    closingBalance = draft.closingBalance.toCanonicalString(),
                    minimumPayment = draft.minimumPayment?.toCanonicalString(),
                    currency = card.currency,
                    exchangeRate = rate?.toCanonicalString(),
                    usdAmount = frozen.usd.toCanonicalString(),
                    usdtAmount = frozen.usdt.toCanonicalString(),
                    note = draft.note,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

        override suspend fun deleteStatement(
            cardId: Long,
            statementId: Long,
        ) = database.creditCardDao().deleteStatement(cardId, statementId)

        override suspend fun addPayment(
            cardId: Long,
            draft: CardPaymentDraft,
        ) {
            val row = database.creditCardDao().findById(cardId) ?: return
            val card = row.toDomain()
            if (draft.statementId != null && card.statements.none { it.id == draft.statementId }) return
            val now = System.currentTimeMillis()
            val frozen = conversion.convert(card.currency, draft.amount, null, draft.exchangeRate)
            val rate = draft.exchangeRate.takeIf { card.currency == CurrencyCode.VES }
            database.withTransaction {
                database.creditCardDao().insertPayment(
                    CreditCardPaymentEntity(
                        creditCardId = cardId,
                        statementId = draft.statementId,
                        amount = draft.amount.toCanonicalString(),
                        currency = card.currency,
                        exchangeRate = rate?.toCanonicalString(),
                        usdAmount = frozen.usd.toCanonicalString(),
                        usdtAmount = frozen.usdt.toCanonicalString(),
                        paidAt = draft.paidAt.toString(),
                        note = draft.note,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                val statement = card.statements.firstOrNull { it.id == draft.statementId }
                if (statement != null && statement.paidAt == null) {
                    val alreadyPaid =
                        card.payments
                            .filter { it.statementId == statement.id }
                            .fold(Money.ZERO) { acc, payment -> acc + payment.amount }
                    if (alreadyPaid + draft.amount >= statement.closingBalance) {
                        database.creditCardDao().markStatementPaid(statement.id, draft.paidAt.toString(), now)
                    }
                }
            }
        }

        override suspend fun deletePayment(
            cardId: Long,
            paymentId: Long,
        ) = database.creditCardDao().deletePayment(cardId, paymentId)

        private suspend fun charges(row: CreditCardWithRelations): List<Expense> {
            val sourceId = row.card.paymentSourceId ?: return emptyList()
            val since =
                row
                    .toDomain()
                    .statements
                    .maxByOrNull { it.cutDate }
                    ?.cutDate
                    ?.toString() ?: "0000-01-01"
            return database.expenseDao().chargesSince(sourceId, since).map { it.toLiteExpense() }
        }

        private fun ExpenseEntity.toLiteExpense(): Expense =
            Expense(
                id = id,
                categoryId = categoryId,
                paymentSourceId = paymentSourceId,
                currency = currency,
                paymentMethod = paymentMethod,
                commission = commission?.let(Money::parseOrNull),
                amount = Money.parse(amount),
                exchangeRate = null,
                rateProvider = null,
                usdAmount = Money.parse(usdAmount),
                usdtAmount = Money.parse(usdtAmount),
                description = description,
                note = note,
                spentAt = LocalDate.parse(spentAt),
            )

        private fun ExpenseEntity.toCardCharge(
            categories: Map<Long, io.github.suricatoaviones.spentztrackr.data.local.entity.CategoryEntity>,
        ): CardCharge =
            CardCharge(
                id = id,
                description = description,
                amount = Money.parse(amount),
                commission = commission?.let(Money::parseOrNull),
                currency = currency,
                usdAmount = Money.parse(usdAmount),
                spentAt = LocalDate.parse(spentAt),
                category = categories[categoryId]?.name.orEmpty(),
            )

        private fun sourceName(draft: CreditCardDraft): String {
            val bank = draft.bank.trim()
            val name = draft.name.trim()
            val label =
                if (name.isNotEmpty() && bank.isNotEmpty() && !name.lowercase().contains(bank.lowercase())) {
                    "$bank $name"
                } else {
                    name.ifEmpty { bank }
                }
            val lastFour = draft.lastFour?.trim().orEmpty()
            return if (lastFour.isNotEmpty()) "$label •$lastFour" else label
        }

        private companion object {
            const val RECENT_CHARGES = 25
        }
    }

@Singleton
class RemoteCreditCardRepository
    @Inject
    constructor(
        private val api: SpentzApi,
        private val clock: Clock,
    ) : CreditCardRepository {
        private fun today(): LocalDate = clock.todayIn(TimeZone.currentSystemDefault())

        override fun observeAll(): Flow<List<CreditCardWithSummary>> =
            flow {
                emit(
                    api
                        .listCreditCards()
                        .data
                        ?.cards
                        .orEmpty()
                        .map { it.toWithSummary(today()) },
                )
            }

        override suspend fun find(id: Long): CreditCardDetail? = api.getCreditCard(id).data?.toDetail(today())

        override suspend fun save(draft: CreditCardDraft): Long =
            api.createCreditCard(draft.toRequestDto()).data?.id ?: error("Respuesta sin id")

        override suspend fun update(
            id: Long,
            draft: CreditCardDraft,
        ) {
            api.updateCreditCard(id, draft.toRequestDto())
        }

        override suspend fun delete(id: Long) {
            api.deleteCreditCard(id)
        }

        override suspend fun addStatement(
            cardId: Long,
            draft: StatementDraft,
        ) {
            api.createCreditCardStatement(cardId, draft.toRequestDto())
        }

        override suspend fun deleteStatement(
            cardId: Long,
            statementId: Long,
        ) {
            api.deleteCreditCardStatement(cardId, statementId)
        }

        override suspend fun addPayment(
            cardId: Long,
            draft: CardPaymentDraft,
        ) {
            api.createCreditCardPayment(cardId, draft.toRequestDto())
        }

        override suspend fun deletePayment(
            cardId: Long,
            paymentId: Long,
        ) {
            api.deleteCreditCardPayment(cardId, paymentId)
        }
    }

@Singleton
class DelegatingCreditCardRepository
    @Inject
    constructor(
        @LocalSource private val local: CreditCardRepository,
        @RemoteSource private val remote: CreditCardRepository,
        private val settings: SettingsStore,
    ) : CreditCardRepository {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observeAll(): Flow<List<CreditCardWithSummary>> =
            settings.settings
                .map { it.mode }
                .distinctUntilChanged()
                .flatMapLatest { mode -> if (mode == AppMode.REMOTE) remote.observeAll() else local.observeAll() }

        override suspend fun find(id: Long): CreditCardDetail? = active().find(id)

        override suspend fun save(draft: CreditCardDraft): Long = active().save(draft)

        override suspend fun update(
            id: Long,
            draft: CreditCardDraft,
        ) = active().update(id, draft)

        override suspend fun delete(id: Long) = active().delete(id)

        override suspend fun addStatement(
            cardId: Long,
            draft: StatementDraft,
        ) = active().addStatement(cardId, draft)

        override suspend fun deleteStatement(
            cardId: Long,
            statementId: Long,
        ) = active().deleteStatement(cardId, statementId)

        override suspend fun addPayment(
            cardId: Long,
            draft: CardPaymentDraft,
        ) = active().addPayment(cardId, draft)

        override suspend fun deletePayment(
            cardId: Long,
            paymentId: Long,
        ) = active().deletePayment(cardId, paymentId)

        private suspend fun active(): CreditCardRepository = if (settings.snapshot().mode == AppMode.REMOTE) remote else local
    }
