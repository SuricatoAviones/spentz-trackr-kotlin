package io.github.suricatoaviones.spentztrackr.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.suricatoaviones.spentztrackr.data.local.MIGRATION_2_3
import io.github.suricatoaviones.spentztrackr.data.local.MIGRATION_3_4
import io.github.suricatoaviones.spentztrackr.data.local.MIGRATION_4_5
import io.github.suricatoaviones.spentztrackr.data.local.MIGRATION_5_6
import io.github.suricatoaviones.spentztrackr.data.local.MIGRATION_6_7
import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.local.dao.CategoryDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.CreditCardDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.ExchangeRateDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.ExpenseDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.IncomeDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.PaymentSourceDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.RecurringPaymentDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.SavingsGoalDao
import io.github.suricatoaviones.spentztrackr.data.local.dao.UserPrefsDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): SpentzDatabase =
        Room
            .databaseBuilder(context, SpentzDatabase::class.java, "spentz.db")
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            // Red de seguridad para instalaciones de desarrollo previas al
            // primer release; las versiones publicadas tienen migración real.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    /**
     * Caché del dataset remoto (F14b), en un archivo separado para no mezclar
     * los dos modos (ADR-A01/ADR-A14). Reutiliza el mismo esquema espejo.
     */
    @Provides
    @Singleton
    @RemoteCacheDatabase
    fun provideRemoteCacheDatabase(
        @ApplicationContext context: Context,
    ): SpentzDatabase =
        Room
            .databaseBuilder(context, SpentzDatabase::class.java, "spentz-remote-cache.db")
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideUserPrefsDao(database: SpentzDatabase): UserPrefsDao = database.userPrefsDao()

    @Provides
    fun provideCategoryDao(database: SpentzDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun providePaymentSourceDao(database: SpentzDatabase): PaymentSourceDao = database.paymentSourceDao()

    @Provides
    fun provideExpenseDao(database: SpentzDatabase): ExpenseDao = database.expenseDao()

    @Provides
    fun provideIncomeDao(database: SpentzDatabase): IncomeDao = database.incomeDao()

    @Provides
    fun provideExchangeRateDao(database: SpentzDatabase): ExchangeRateDao = database.exchangeRateDao()

    @Provides
    fun provideRecurringPaymentDao(database: SpentzDatabase): RecurringPaymentDao = database.recurringPaymentDao()

    @Provides
    fun provideSavingsGoalDao(database: SpentzDatabase): SavingsGoalDao = database.savingsGoalDao()

    @Provides
    fun provideCreditCardDao(database: SpentzDatabase): CreditCardDao = database.creditCardDao()

    @Provides
    @RemoteCacheDatabase
    fun provideRemoteCachePendingSyncDao(
        @RemoteCacheDatabase database: SpentzDatabase,
    ): io.github.suricatoaviones.spentztrackr.data.local.dao.PendingSyncDao = database.pendingSyncDao()
}
