package io.github.suricatoaviones.spentztrackr.data.local

import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.data.local.entity.CategoryEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardPaymentEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardStatementEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardWithRelations
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseWithItems
import io.github.suricatoaviones.spentztrackr.data.local.entity.IncomeEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.PaymentSourceEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.RecurringPaymentEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsContributionEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalWithContributions
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCard
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardPayment
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardStatement
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseDraft
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseItem
import io.github.suricatoaviones.spentztrackr.domain.model.Income
import io.github.suricatoaviones.spentztrackr.domain.model.IncomeDraft
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSourceDraft
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPayment
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContribution
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContributionDraft
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoal
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoalDraft
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.datetime.LocalDate

/**
 * Mapeadores entidad Room ↔ dominio (ADR-A05: espejo 1:1 del backend).
 * Las entidades guardan dinero como texto canónico; el dominio materializa
 * `Money`/`Rate` (BigDecimal, ADR-A03).
 */

private fun String.toMoney(): Money = Money.parse(this)

private fun String?.toMoneyOrNull(): Money? = this?.let(Money::parse)

private fun String?.toRateOrNull(): Rate? = this?.let(Rate::parse)

private fun Money.toText(): String = toCanonicalString()

private fun Rate?.toTextOrNull(): String? = this?.toCanonicalString()

fun ExpenseWithItems.toDomain(): Expense =
    Expense(
        id = expense.id,
        categoryId = expense.categoryId,
        paymentSourceId = expense.paymentSourceId,
        currency = expense.currency,
        paymentMethod = expense.paymentMethod,
        commission = expense.commission.toMoneyOrNull(),
        amount = expense.amount.toMoney(),
        exchangeRate = expense.exchangeRate.toRateOrNull(),
        rateProvider = expense.rateProvider,
        usdAmount = expense.usdAmount.toMoney(),
        usdtAmount = expense.usdtAmount.toMoney(),
        description = expense.description,
        note = expense.note,
        spentAt = LocalDate.parse(expense.spentAt),
        receiptPath = expense.receiptPath,
        hasReceipt = expense.receiptPath != null,
        items =
            items.map { entity ->
                ExpenseItem(
                    id = entity.id,
                    expenseId = entity.expenseId,
                    currency = entity.currency,
                    amount = entity.amount.toMoney(),
                    exchangeRate = entity.exchangeRate.toRateOrNull(),
                    usdAmount = entity.usdAmount.toMoney(),
                    usdtAmount = entity.usdtAmount.toMoney(),
                )
            },
    )

fun ExpenseDraft.toEntity(
    frozen: ConversionService.FrozenAmounts,
    now: Long,
    id: Long = 0L,
): ExpenseEntity =
    ExpenseEntity(
        id = id,
        categoryId = categoryId,
        paymentSourceId = paymentSourceId,
        currency = currency,
        paymentMethod = paymentMethod,
        commission = commission?.toText(),
        amount = amount.toText(),
        exchangeRate = exchangeRate.toTextOrNull(),
        rateProvider = rateProvider,
        usdAmount = frozen.usd.toText(),
        usdtAmount = frozen.usdt.toText(),
        description = description,
        note = note,
        spentAt = spentAt.toString(),
        receiptPath = receiptPath,
        createdAt = now,
        updatedAt = now,
    )

fun IncomeEntity.toDomain(): Income =
    Income(
        id = id,
        categoryId = categoryId,
        currency = currency,
        amount = amount.toMoney(),
        exchangeRate = exchangeRate.toRateOrNull(),
        rateProvider = rateProvider,
        usdAmount = usdAmount.toMoney(),
        usdtAmount = usdtAmount.toMoney(),
        description = description,
        note = note,
        receivedAt = LocalDate.parse(receivedAt),
    )

fun IncomeDraft.toEntity(
    frozen: ConversionService.FrozenAmounts,
    now: Long,
    id: Long = 0L,
): IncomeEntity =
    IncomeEntity(
        id = id,
        categoryId = categoryId,
        currency = currency,
        amount = amount.toText(),
        exchangeRate = exchangeRate.toTextOrNull(),
        rateProvider = rateProvider,
        usdAmount = frozen.usd.toText(),
        usdtAmount = frozen.usdt.toText(),
        description = description,
        note = note,
        receivedAt = receivedAt.toString(),
        createdAt = now,
        updatedAt = now,
    )

fun CategoryEntity.toDomain(): Category =
    Category(
        id = id,
        name = name,
        icon = icon,
        color = color,
        type = type,
        budget = budget.toMoneyOrNull(),
        isSystem = isSystem,
    )

fun CategoryDraft.toEntity(
    now: Long,
    isSystem: Boolean = false,
    id: Long = 0L,
): CategoryEntity =
    CategoryEntity(
        id = id,
        name = name,
        icon = icon,
        color = color,
        type = type,
        budget = budget?.toText(),
        isSystem = isSystem,
        createdAt = now,
        updatedAt = now,
    )

fun PaymentSourceEntity.toDomain(): PaymentSource =
    PaymentSource(
        id = id,
        name = name,
        icon = icon,
        color = color,
        isSystem = isSystem,
    )

fun PaymentSourceDraft.toEntity(
    now: Long,
    isSystem: Boolean = false,
    id: Long = 0L,
): PaymentSourceEntity =
    PaymentSourceEntity(
        id = id,
        name = name,
        icon = icon,
        color = color,
        isSystem = isSystem,
        createdAt = now,
        updatedAt = now,
    )

fun RecurringPaymentEntity.toDomain(): RecurringPayment =
    RecurringPayment(
        id = id,
        name = name,
        amount = amount.toMoney(),
        currency = currency,
        exchangeRate = exchangeRate.toRateOrNull(),
        usdAmount = usdAmount.toMoney(),
        usdtAmount = usdtAmount.toMoney(),
        frequency = frequency,
        nextDueDate = nextDueDate.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        lastPaidAt = lastPaidAt?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        categoryId = categoryId,
        icon = icon,
        color = color,
        active = active,
        note = note,
    )

fun RecurringPaymentDraft.toEntity(
    frozen: ConversionService.FrozenAmounts,
    now: Long,
    id: Long = 0L,
): RecurringPaymentEntity =
    RecurringPaymentEntity(
        id = id,
        categoryId = categoryId,
        name = name,
        amount = amount.toText(),
        currency = currency,
        exchangeRate = exchangeRate.toTextOrNull(),
        usdAmount = frozen.usd.toText(),
        usdtAmount = frozen.usdt.toText(),
        frequency = frequency,
        nextDueDate = nextDueDate.toString(),
        lastPaidAt = null,
        icon = icon,
        color = color,
        active = active,
        note = note,
        createdAt = now,
        updatedAt = now,
    )

fun SavingsGoalWithContributions.toDomain(): SavingsGoal {
    val goal = goal
    val contributions = contributions.sortedByDescending { it.contributedAt }.map { it.toDomain() }
    return SavingsGoal(
        id = goal.id,
        name = goal.name,
        targetAmount = goal.targetAmount.toMoney(),
        currency = goal.currency,
        exchangeRate = goal.exchangeRate.toRateOrNull(),
        targetUsdAmount = goal.targetUsdAmount.toMoney(),
        icon = goal.icon,
        color = goal.color,
        deadline = goal.deadline?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        note = goal.note,
        contributions = contributions,
    )
}

fun SavingsContributionEntity.toDomain(): SavingsContribution =
    SavingsContribution(
        id = id,
        amount = amount.toMoney(),
        currency = currency,
        exchangeRate = exchangeRate.toRateOrNull(),
        usdAmount = usdAmount.toMoney(),
        usdtAmount = usdtAmount.toMoney(),
        incomeId = incomeId,
        contributedAt = LocalDate.parse(contributedAt),
        note = note,
    )

fun SavingsGoalDraft.toEntity(
    frozenTarget: ConversionService.FrozenAmounts,
    now: Long,
    id: Long = 0L,
): io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalEntity {
    val goal = this
    return io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalEntity(
        id = id,
        name = goal.name,
        targetAmount = goal.targetAmount.toText(),
        currency = goal.currency,
        exchangeRate = goal.exchangeRate.toTextOrNull(),
        targetUsdAmount = frozenTarget.usd.toText(),
        icon = goal.icon,
        color = goal.color,
        deadline = goal.deadline?.toString(),
        note = goal.note,
        createdAt = now,
        updatedAt = now,
    )
}

fun SavingsContributionDraft.toEntity(
    goalId: Long,
    frozen: ConversionService.FrozenAmounts,
    now: Long,
): SavingsContributionEntity =
    SavingsContributionEntity(
        savingsGoalId = goalId,
        incomeId = incomeId,
        amount = amount.toText(),
        currency = currency,
        exchangeRate = exchangeRate.toTextOrNull(),
        usdAmount = frozen.usd.toText(),
        usdtAmount = frozen.usdt.toText(),
        contributedAt = contributedAt.toString(),
        note = note,
        createdAt = now,
        updatedAt = now,
    )

fun CreditCardWithRelations.toDomain(): CreditCard =
    CreditCard(
        id = card.id,
        paymentSourceId = card.paymentSourceId,
        bank = card.bank,
        name = card.name,
        lastFour = card.lastFour,
        brand = card.brand,
        currency = card.currency,
        creditLimit = card.creditLimit.toMoney(),
        cutDay = card.cutDay,
        dueDay = card.dueDay,
        annualInterestRate = card.annualInterestRate?.toBigDecimalOrNull(),
        minimumPaymentRate = card.minimumPaymentRate?.toBigDecimalOrNull(),
        icon = card.icon,
        color = card.color,
        active = card.active,
        note = card.note,
        statements = statements.sortedByDescending { it.cutDate }.map { it.toDomain() },
        payments = payments.sortedByDescending { it.paidAt }.map { it.toDomain() },
    )

fun CreditCardStatementEntity.toDomain(): CreditCardStatement =
    CreditCardStatement(
        id = id,
        cutDate = LocalDate.parse(cutDate),
        dueDate = LocalDate.parse(dueDate),
        closingBalance = closingBalance.toMoney(),
        minimumPayment = minimumPayment.toMoneyOrNull(),
        currency = currency,
        exchangeRate = exchangeRate.toRateOrNull(),
        usdAmount = usdAmount.toMoney(),
        usdtAmount = usdtAmount.toMoney(),
        paidAt = paidAt?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        note = note,
    )

fun CreditCardPaymentEntity.toDomain(): CreditCardPayment =
    CreditCardPayment(
        id = id,
        amount = amount.toMoney(),
        currency = currency,
        exchangeRate = exchangeRate.toRateOrNull(),
        usdAmount = usdAmount.toMoney(),
        usdtAmount = usdtAmount.toMoney(),
        paidAt = LocalDate.parse(paidAt),
        statementId = statementId,
        note = note,
    )

fun CreditCardDraft.toEntity(
    now: Long,
    paymentSourceId: Long?,
    id: Long = 0L,
    createdAt: Long = now,
): io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardEntity {
    val card = this
    return io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardEntity(
        id = id,
        paymentSourceId = paymentSourceId,
        bank = card.bank.trim(),
        name = card.name.trim(),
        lastFour = card.lastFour?.trim()?.takeIf { it.isNotBlank() },
        brand = card.brand,
        currency = card.currency,
        creditLimit = card.creditLimit.toText(),
        cutDay = card.cutDay,
        dueDay = card.dueDay,
        annualInterestRate = card.annualInterestRate?.toPlainString(),
        minimumPaymentRate = card.minimumPaymentRate?.toPlainString(),
        icon = card.icon,
        color = card.color,
        active = card.active,
        note = card.note,
        createdAt = createdAt,
        updatedAt = now,
    )
}
