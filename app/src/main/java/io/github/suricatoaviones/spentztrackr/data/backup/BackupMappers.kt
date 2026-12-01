package io.github.suricatoaviones.spentztrackr.data.backup

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.PaymentMethod
import io.github.suricatoaviones.spentztrackr.core.money.RateProvider
import io.github.suricatoaviones.spentztrackr.data.local.entity.CategoryEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardPaymentEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardStatementEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardWithRelations
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExchangeRateEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseItemEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseWithItems
import io.github.suricatoaviones.spentztrackr.data.local.entity.IncomeEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.PaymentSourceEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.RecurringPaymentEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsContributionEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalWithContributions
import io.github.suricatoaviones.spentztrackr.data.local.entity.UserPrefsEntity
import io.github.suricatoaviones.spentztrackr.domain.model.CardBrand
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.RateSource
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringFrequency

fun UserPrefsEntity.toBackup(): BackupPrefs =
    BackupPrefs(
        defaultDisplayCurrency = defaultDisplayCurrency,
        trackingType = trackingType,
        monthlyBudget = monthlyBudget,
        minCommission = minCommission,
        commissionRate = commissionRate,
        locale = locale,
        appearance = appearance,
    )

fun BackupPrefs.toEntity(): UserPrefsEntity =
    UserPrefsEntity(
        defaultDisplayCurrency = defaultDisplayCurrency,
        trackingType = trackingType,
        monthlyBudget = monthlyBudget,
        minCommission = minCommission,
        commissionRate = commissionRate,
        locale = locale,
        appearance = appearance,
    )

fun CategoryEntity.toBackup(): BackupCategory =
    BackupCategory(
        id = id,
        name = name,
        icon = icon,
        color = color,
        type = type.value,
        budget = budget,
        isSystem = isSystem,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupCategory.toEntity(): CategoryEntity =
    CategoryEntity(
        id = id,
        name = name,
        icon = icon,
        color = color,
        type = requireEnum(type, CategoryType::fromValue, "category.type"),
        budget = budget,
        isSystem = isSystem,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun PaymentSourceEntity.toBackup(): BackupSource =
    BackupSource(
        id = id,
        name = name,
        icon = icon,
        color = color,
        isSystem = isSystem,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupSource.toEntity(): PaymentSourceEntity =
    PaymentSourceEntity(
        id = id,
        name = name,
        icon = icon,
        color = color,
        isSystem = isSystem,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun ExpenseWithItems.toBackup(): BackupExpense = expense.toBackup(items)

fun ExpenseEntity.toBackup(items: List<ExpenseItemEntity> = emptyList()): BackupExpense =
    BackupExpense(
        id = id,
        categoryId = categoryId,
        paymentSourceId = paymentSourceId,
        currency = currency.value,
        paymentMethod = paymentMethod?.value,
        commission = commission,
        amount = amount,
        exchangeRate = exchangeRate,
        rateProvider = rateProvider?.value,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        description = description,
        note = note,
        spentAt = spentAt,
        receiptPath = receiptPath,
        createdAt = createdAt,
        updatedAt = updatedAt,
        items = items.map { it.toBackup() },
    )

fun ExpenseItemEntity.toBackup(): BackupExpenseItem =
    BackupExpenseItem(
        id = id,
        currency = currency.value,
        amount = amount,
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupExpense.toEntity(receiptName: String?): ExpenseEntity =
    ExpenseEntity(
        id = id,
        categoryId = categoryId,
        paymentSourceId = paymentSourceId,
        currency = requireEnum(currency, CurrencyCode::fromValue, "expense.currency"),
        paymentMethod = optionalEnum(paymentMethod, PaymentMethod::fromValue),
        commission = commission,
        amount = amount,
        exchangeRate = exchangeRate,
        rateProvider = optionalEnum(rateProvider, RateProvider::fromValue),
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        description = description,
        note = note,
        spentAt = spentAt,
        receiptPath = receiptName,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupExpenseItem.toEntity(expenseId: Long): ExpenseItemEntity =
    ExpenseItemEntity(
        id = id,
        expenseId = expenseId,
        currency = requireEnum(currency, CurrencyCode::fromValue, "expenseItem.currency"),
        amount = amount,
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun IncomeEntity.toBackup(): BackupIncome =
    BackupIncome(
        id = id,
        categoryId = categoryId,
        currency = currency.value,
        amount = amount,
        exchangeRate = exchangeRate,
        rateProvider = rateProvider?.value,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        description = description,
        note = note,
        receivedAt = receivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupIncome.toEntity(): IncomeEntity =
    IncomeEntity(
        id = id,
        categoryId = categoryId,
        currency = requireEnum(currency, CurrencyCode::fromValue, "income.currency"),
        amount = amount,
        exchangeRate = exchangeRate,
        rateProvider = optionalEnum(rateProvider, RateProvider::fromValue),
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        description = description,
        note = note,
        receivedAt = receivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun ExchangeRateEntity.toBackup(): BackupRate =
    BackupRate(
        id = id,
        source = source.value,
        provider = provider.value,
        rate = rate,
        rateDate = rateDate,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupRate.toEntity(): ExchangeRateEntity =
    ExchangeRateEntity(
        id = id,
        source = requireEnum(source, RateSource::fromValue, "rate.source"),
        provider = requireEnum(provider, RateProvider::fromValue, "rate.provider"),
        rate = rate,
        rateDate = rateDate,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun RecurringPaymentEntity.toBackup(): BackupRecurring =
    BackupRecurring(
        id = id,
        categoryId = categoryId,
        name = name,
        amount = amount,
        currency = currency.value,
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        frequency = frequency.value,
        nextDueDate = nextDueDate,
        lastPaidAt = lastPaidAt,
        icon = icon,
        color = color,
        active = active,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupRecurring.toEntity(): RecurringPaymentEntity =
    RecurringPaymentEntity(
        id = id,
        categoryId = categoryId,
        name = name,
        amount = amount,
        currency = requireEnum(currency, CurrencyCode::fromValue, "recurring.currency"),
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        frequency = requireEnum(frequency, RecurringFrequency::fromValue, "recurring.frequency"),
        nextDueDate = nextDueDate,
        lastPaidAt = lastPaidAt,
        icon = icon,
        color = color,
        active = active,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun SavingsGoalWithContributions.toBackup(): BackupSavingsGoal = goal.toBackup(contributions)

fun SavingsGoalEntity.toBackup(contributions: List<SavingsContributionEntity>): BackupSavingsGoal =
    BackupSavingsGoal(
        id = id,
        name = name,
        targetAmount = targetAmount,
        currency = currency.value,
        exchangeRate = exchangeRate,
        targetUsdAmount = targetUsdAmount,
        icon = icon,
        color = color,
        deadline = deadline,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
        contributions = contributions.map { it.toBackup() },
    )

fun SavingsContributionEntity.toBackup(): BackupContribution =
    BackupContribution(
        id = id,
        incomeId = incomeId,
        amount = amount,
        currency = currency.value,
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        contributedAt = contributedAt,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupSavingsGoal.toEntity(): SavingsGoalEntity =
    SavingsGoalEntity(
        id = id,
        name = name,
        targetAmount = targetAmount,
        currency = requireEnum(currency, CurrencyCode::fromValue, "savings.currency"),
        exchangeRate = exchangeRate,
        targetUsdAmount = targetUsdAmount,
        icon = icon,
        color = color,
        deadline = deadline,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupContribution.toEntity(goalId: Long): SavingsContributionEntity =
    SavingsContributionEntity(
        id = id,
        savingsGoalId = goalId,
        incomeId = incomeId,
        amount = amount,
        currency = requireEnum(currency, CurrencyCode::fromValue, "contribution.currency"),
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        contributedAt = contributedAt,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun CreditCardWithRelations.toBackup(): BackupCreditCard = card.toBackup(statements, payments)

fun CreditCardEntity.toBackup(
    statements: List<CreditCardStatementEntity>,
    payments: List<CreditCardPaymentEntity>,
): BackupCreditCard =
    BackupCreditCard(
        id = id,
        paymentSourceId = paymentSourceId,
        bank = bank,
        name = name,
        lastFour = lastFour,
        brand = brand.value,
        currency = currency.value,
        creditLimit = creditLimit,
        cutDay = cutDay,
        dueDay = dueDay,
        annualInterestRate = annualInterestRate,
        minimumPaymentRate = minimumPaymentRate,
        icon = icon,
        color = color,
        active = active,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
        statements = statements.map { it.toBackup() },
        payments = payments.map { it.toBackup() },
    )

fun CreditCardStatementEntity.toBackup(): BackupStatement =
    BackupStatement(
        id = id,
        cutDate = cutDate,
        dueDate = dueDate,
        closingBalance = closingBalance,
        minimumPayment = minimumPayment,
        currency = currency.value,
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        paidAt = paidAt,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun CreditCardPaymentEntity.toBackup(): BackupPayment =
    BackupPayment(
        id = id,
        statementId = statementId,
        amount = amount,
        currency = currency.value,
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        paidAt = paidAt,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupCreditCard.toEntity(): CreditCardEntity =
    CreditCardEntity(
        id = id,
        paymentSourceId = paymentSourceId,
        bank = bank,
        name = name,
        lastFour = lastFour,
        brand = requireEnum(brand, CardBrand::fromValue, "card.brand"),
        currency = requireEnum(currency, CurrencyCode::fromValue, "card.currency"),
        creditLimit = creditLimit,
        cutDay = cutDay,
        dueDay = dueDay,
        annualInterestRate = annualInterestRate,
        minimumPaymentRate = minimumPaymentRate,
        icon = icon,
        color = color,
        active = active,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupStatement.toEntity(cardId: Long): CreditCardStatementEntity =
    CreditCardStatementEntity(
        id = id,
        creditCardId = cardId,
        cutDate = cutDate,
        dueDate = dueDate,
        closingBalance = closingBalance,
        minimumPayment = minimumPayment,
        currency = requireEnum(currency, CurrencyCode::fromValue, "statement.currency"),
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        paidAt = paidAt,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun BackupPayment.toEntity(
    cardId: Long,
    statementId: Long?,
): CreditCardPaymentEntity =
    CreditCardPaymentEntity(
        id = id,
        creditCardId = cardId,
        statementId = statementId,
        amount = amount,
        currency = requireEnum(currency, CurrencyCode::fromValue, "payment.currency"),
        exchangeRate = exchangeRate,
        usdAmount = usdAmount,
        usdtAmount = usdtAmount,
        paidAt = paidAt,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

private fun <T> requireEnum(
    value: String,
    parser: (String?) -> T?,
    field: String,
): T = parser(value) ?: throw IllegalArgumentException("Valor inválido en $field: '$value'")

private fun <T> optionalEnum(
    value: String?,
    parser: (String?) -> T?,
): T? {
    if (value == null) return null
    return parser(value) ?: throw IllegalArgumentException("Valor inválido: '$value'")
}
