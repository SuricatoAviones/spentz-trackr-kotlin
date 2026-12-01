package io.github.suricatoaviones.spentztrackr.data.sync

import io.github.suricatoaviones.spentztrackr.data.local.entity.CategoryEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseItemEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.IncomeEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.PaymentSourceEntity
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseDraft
import io.github.suricatoaviones.spentztrackr.domain.model.Income
import io.github.suricatoaviones.spentztrackr.domain.model.IncomeDraft
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource

/**
 * Mapeo remoto → entidades de la caché. Se guardan IDs del servidor y los
 * congelados que devolvió el backend; no se recalcula dinero.
 */
fun nextTempId(minId: Long?): Long = (minId ?: 0L).coerceAtMost(0L) - 1

fun Expense.toCacheEntity(now: Long): ExpenseEntity =
    ExpenseEntity(
        id = id,
        categoryId = categoryId,
        paymentSourceId = paymentSourceId,
        currency = currency,
        paymentMethod = paymentMethod,
        commission = commission?.toCanonicalString(),
        amount = amount.toCanonicalString(),
        exchangeRate = exchangeRate?.toCanonicalString(),
        rateProvider = rateProvider,
        usdAmount = usdAmount.toCanonicalString(),
        usdtAmount = usdtAmount.toCanonicalString(),
        description = description,
        note = note,
        spentAt = spentAt.toString(),
        receiptPath = null,
        createdAt = now,
        updatedAt = now,
    )

fun Expense.itemsAsCacheEntities(): List<ExpenseItemEntity> =
    items.map { item ->
        ExpenseItemEntity(
            id = item.id,
            expenseId = id,
            currency = item.currency,
            amount = item.amount.toCanonicalString(),
            exchangeRate = item.exchangeRate?.toCanonicalString(),
            usdAmount = item.usdAmount.toCanonicalString(),
            usdtAmount = item.usdtAmount.toCanonicalString(),
            createdAt = 0L,
            updatedAt = 0L,
        )
    }

fun Income.toCacheEntity(now: Long): IncomeEntity =
    IncomeEntity(
        id = id,
        categoryId = categoryId,
        currency = currency,
        amount = amount.toCanonicalString(),
        exchangeRate = exchangeRate?.toCanonicalString(),
        rateProvider = rateProvider,
        usdAmount = usdAmount.toCanonicalString(),
        usdtAmount = usdtAmount.toCanonicalString(),
        description = description,
        note = note,
        receivedAt = receivedAt.toString(),
        createdAt = now,
        updatedAt = now,
    )

fun Category.toCacheEntity(now: Long): CategoryEntity =
    CategoryEntity(
        id = id,
        name = name,
        icon = icon,
        color = color,
        type = type,
        budget = budget?.toCanonicalString(),
        isSystem = isSystem,
        createdAt = now,
        updatedAt = now,
    )

fun PaymentSource.toCacheEntity(now: Long): PaymentSourceEntity =
    PaymentSourceEntity(
        id = id,
        name = name,
        icon = icon,
        color = color,
        isSystem = isSystem,
        createdAt = now,
        updatedAt = now,
    )

fun ExpenseDraft.toCacheEntity(
    id: Long,
    frozen: io.github.suricatoaviones.spentztrackr.domain.service.ConversionService.FrozenAmounts,
    now: Long,
): ExpenseEntity =
    ExpenseEntity(
        id = id,
        categoryId = categoryId,
        paymentSourceId = paymentSourceId,
        currency = currency,
        paymentMethod = paymentMethod,
        commission = commission?.toCanonicalString(),
        amount = amount.toCanonicalString(),
        exchangeRate = exchangeRate?.toCanonicalString(),
        rateProvider = rateProvider,
        usdAmount = frozen.usd.toCanonicalString(),
        usdtAmount = frozen.usdt.toCanonicalString(),
        description = description,
        note = note,
        spentAt = spentAt.toString(),
        receiptPath = null,
        createdAt = now,
        updatedAt = now,
    )

fun io.github.suricatoaviones.spentztrackr.domain.model.ExpenseItemDraft.toCacheEntity(
    expenseId: Long,
    frozen: io.github.suricatoaviones.spentztrackr.domain.service.ConversionService.FrozenAmounts,
    now: Long,
): ExpenseItemEntity =
    ExpenseItemEntity(
        expenseId = expenseId,
        currency = currency,
        amount = amount.toCanonicalString(),
        exchangeRate = exchangeRate?.toCanonicalString(),
        usdAmount = frozen.usd.toCanonicalString(),
        usdtAmount = frozen.usdt.toCanonicalString(),
        createdAt = now,
        updatedAt = now,
    )

fun IncomeDraft.toCacheEntity(
    id: Long,
    frozen: io.github.suricatoaviones.spentztrackr.domain.service.ConversionService.FrozenAmounts,
    now: Long,
): IncomeEntity =
    IncomeEntity(
        id = id,
        categoryId = categoryId,
        currency = currency,
        amount = amount.toCanonicalString(),
        exchangeRate = exchangeRate?.toCanonicalString(),
        rateProvider = rateProvider,
        usdAmount = frozen.usd.toCanonicalString(),
        usdtAmount = frozen.usdt.toCanonicalString(),
        description = description,
        note = note,
        receivedAt = receivedAt.toString(),
        createdAt = now,
        updatedAt = now,
    )
