package io.github.suricatoaviones.spentztrackr.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingCategoryRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingCommissionSettingsRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingCreditCardRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingDashboardRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingExpenseRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingIncomeRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingPaymentSourceRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingRateRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingRecurringPaymentRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingReportRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingSavingsGoalRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingTrackingSettingsRepository
import io.github.suricatoaviones.spentztrackr.data.repository.DelegatingUserPreferencesRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalCategoryRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalCommissionSettingsRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalCreditCardRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalDashboardRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalExpenseRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalIncomeRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalPaymentSourceRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalRateRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalRecurringPaymentRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalReportRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalSavingsGoalRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalTrackingSettingsRepository
import io.github.suricatoaviones.spentztrackr.data.repository.LocalUserPreferencesRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteAiRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteCategoryRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteCommissionSettingsRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteCreditCardRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteDashboardRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteExpenseRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteIncomeRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemotePaymentSourceRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteRateRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteRecurringPaymentRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteReportRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteSavingsGoalRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteTrackingSettingsRepository
import io.github.suricatoaviones.spentztrackr.data.repository.RemoteUserPreferencesRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.AiRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.CategoryRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.CommissionSettingsRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.CreditCardRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.DashboardRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.ExpenseRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.IncomeRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.PaymentSourceRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.RateRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.RecurringPaymentRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.ReportRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.SavingsGoalRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.TrackingSettingsRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.UserPreferencesRepository
import javax.inject.Singleton

/**
 * Los repositorios que consume la app son los **delegadores por modo**
 * (ADR-A01): la UI nunca sabe si hay Room o Retrofit detrás. Los slots
 * local/remoto de cada delegador se califican con [LocalSource]/[RemoteSource]
 * — así los tests pueden inyectar fakes por la interfaz.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindExpenseRepository(impl: DelegatingExpenseRepository): ExpenseRepository

    @Binds
    @Singleton
    abstract fun bindIncomeRepository(impl: DelegatingIncomeRepository): IncomeRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(impl: DelegatingCategoryRepository): CategoryRepository

    @Binds
    @Singleton
    abstract fun bindPaymentSourceRepository(impl: DelegatingPaymentSourceRepository): PaymentSourceRepository

    @Binds
    @Singleton
    abstract fun bindRateRepository(impl: DelegatingRateRepository): RateRepository

    @Binds
    @Singleton
    abstract fun bindCommissionSettingsRepository(impl: DelegatingCommissionSettingsRepository): CommissionSettingsRepository

    @Binds
    @Singleton
    abstract fun bindTrackingSettingsRepository(impl: DelegatingTrackingSettingsRepository): TrackingSettingsRepository

    @Binds
    @Singleton
    abstract fun bindDashboardRepository(impl: DelegatingDashboardRepository): DashboardRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(impl: DelegatingUserPreferencesRepository): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindReportRepository(impl: DelegatingReportRepository): ReportRepository

    @Binds
    @Singleton
    abstract fun bindRecurringPaymentRepository(impl: DelegatingRecurringPaymentRepository): RecurringPaymentRepository

    @Binds
    @Singleton
    abstract fun bindSavingsGoalRepository(impl: DelegatingSavingsGoalRepository): SavingsGoalRepository

    @Binds
    @Singleton
    abstract fun bindCreditCardRepository(impl: DelegatingCreditCardRepository): CreditCardRepository

    @Binds
    @Singleton
    abstract fun bindAiRepository(impl: RemoteAiRepository): AiRepository

    // Los @Provides del companion de una @Module abstracta forman parte del
    // módulo: no se anota el companion (Hilt lo rechaza como módulo aparte).
    companion object {
        @Provides
        @LocalSource
        fun provideLocalExpenseRepository(impl: LocalExpenseRepository): ExpenseRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteExpenseRepository(impl: RemoteExpenseRepository): ExpenseRepository = impl

        @Provides
        @LocalSource
        fun provideLocalIncomeRepository(impl: LocalIncomeRepository): IncomeRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteIncomeRepository(impl: RemoteIncomeRepository): IncomeRepository = impl

        @Provides
        @LocalSource
        fun provideLocalCategoryRepository(impl: LocalCategoryRepository): CategoryRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteCategoryRepository(impl: RemoteCategoryRepository): CategoryRepository = impl

        @Provides
        @LocalSource
        fun provideLocalPaymentSourceRepository(impl: LocalPaymentSourceRepository): PaymentSourceRepository = impl

        @Provides
        @RemoteSource
        fun provideRemotePaymentSourceRepository(impl: RemotePaymentSourceRepository): PaymentSourceRepository = impl

        @Provides
        @LocalSource
        fun provideLocalRateRepository(impl: LocalRateRepository): RateRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteRateRepository(impl: RemoteRateRepository): RateRepository = impl

        @Provides
        @LocalSource
        fun provideLocalCommissionSettings(impl: LocalCommissionSettingsRepository): CommissionSettingsRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteCommissionSettings(impl: RemoteCommissionSettingsRepository): CommissionSettingsRepository = impl

        @Provides
        @LocalSource
        fun provideLocalTrackingSettings(impl: LocalTrackingSettingsRepository): TrackingSettingsRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteTrackingSettings(impl: RemoteTrackingSettingsRepository): TrackingSettingsRepository = impl

        @Provides
        @LocalSource
        fun provideLocalDashboardRepository(impl: LocalDashboardRepository): DashboardRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteDashboardRepository(impl: RemoteDashboardRepository): DashboardRepository = impl

        @Provides
        @LocalSource
        fun provideLocalUserPreferencesRepository(impl: LocalUserPreferencesRepository): UserPreferencesRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteUserPreferencesRepository(impl: RemoteUserPreferencesRepository): UserPreferencesRepository = impl

        @Provides
        @LocalSource
        fun provideLocalReportRepository(impl: LocalReportRepository): ReportRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteReportRepository(impl: RemoteReportRepository): ReportRepository = impl

        @Provides
        @LocalSource
        fun provideLocalRecurringPaymentRepository(impl: LocalRecurringPaymentRepository): RecurringPaymentRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteRecurringPaymentRepository(impl: RemoteRecurringPaymentRepository): RecurringPaymentRepository = impl

        @Provides
        @LocalSource
        fun provideLocalSavingsGoalRepository(impl: LocalSavingsGoalRepository): SavingsGoalRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteSavingsGoalRepository(impl: RemoteSavingsGoalRepository): SavingsGoalRepository = impl

        @Provides
        @LocalSource
        fun provideLocalCreditCardRepository(impl: LocalCreditCardRepository): CreditCardRepository = impl

        @Provides
        @RemoteSource
        fun provideRemoteCreditCardRepository(impl: RemoteCreditCardRepository): CreditCardRepository = impl
    }
}
