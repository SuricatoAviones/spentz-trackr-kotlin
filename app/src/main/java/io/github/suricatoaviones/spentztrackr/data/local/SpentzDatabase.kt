package io.github.suricatoaviones.spentztrackr.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.suricatoaviones.spentztrackr.data.local.dao.CategoryDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.ExchangeRateDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.ExpenseDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.IncomeDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.PaymentSourceDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.RecurringPaymentDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.ReportDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.SavingsGoalDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.UserPrefsDao
import io.github.suricatoaviones.spentztrackr.data.local.entity.CategoryEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExchangeRateEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseItemEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.IncomeEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.PaymentSourceEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.RecurringPaymentEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsContributionEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.UserPrefsEntity

/**
 * BD del modo local — esquema espejo del backend (docs/03, ADR-A05).
 * v2 (Fase 2): expenses, expense_items, incomes y exchange_rates.
 * v3 (F9): `expenses.receipt_path` para el comprobante local.
 * v4 (F11): `recurring_payments`, `savings_goals` y `savings_contributions`.
 * Desde v1.0.0 las migraciones son reales (ver [MIGRATION_2_3] y [MIGRATION_3_4]).
 */
@Database(
    entities = [
        UserPrefsEntity::class,
        CategoryEntity::class,
        PaymentSourceEntity::class,
        ExpenseEntity::class,
        ExpenseItemEntity::class,
        IncomeEntity::class,
        ExchangeRateEntity::class,
        RecurringPaymentEntity::class,
        SavingsGoalEntity::class,
        SavingsContributionEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(SpentzConverters::class)
abstract class SpentzDatabase : RoomDatabase() {
    abstract fun userPrefsDao(): UserPrefsDao

    abstract fun categoryDao(): CategoryDao

    abstract fun paymentSourceDao(): PaymentSourceDao

    abstract fun expenseDao(): ExpenseDao

    abstract fun incomeDao(): IncomeDao

    abstract fun exchangeRateDao(): ExchangeRateDao

    abstract fun reportDao(): ReportDao

    abstract fun recurringPaymentDao(): RecurringPaymentDao

    abstract fun savingsGoalDao(): SavingsGoalDao
}
