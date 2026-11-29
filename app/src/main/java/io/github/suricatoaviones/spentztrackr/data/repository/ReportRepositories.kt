package io.github.suricatoaviones.spentztrackr.data.repository

import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.remote.SpentzApi
import io.github.suricatoaviones.spentztrackr.data.remote.dto.toDomain
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.di.LocalSource
import io.github.suricatoaviones.spentztrackr.di.RemoteSource
import io.github.suricatoaviones.spentztrackr.domain.model.AccountStatement
import io.github.suricatoaviones.spentztrackr.domain.model.AnnualReport
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.repository.CategoryRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.ExpenseFilter
import io.github.suricatoaviones.spentztrackr.domain.repository.ExpenseRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.IncomeFilter
import io.github.suricatoaviones.spentztrackr.domain.repository.IncomeRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.PaymentSourceRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.ReportRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.UserPreferencesRepository
import io.github.suricatoaviones.spentztrackr.domain.service.ReportAggregator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reportes locales (docs/08 F8): lee los movimientos de Room y agrega con
 * [ReportAggregator], el mismo cálculo que usa el backend.
 *
 * El reporte anual carga desde diciembre del año anterior para poder calcular
 * la variación de enero. El estado de cuenta carga también el periodo anterior
 * (comparativa) y, si el periodo cae en un mes natural, el mes completo para
 * el presupuesto.
 */
@Singleton
class LocalReportRepository
    @Inject
    constructor(
        @LocalSource private val expenses: ExpenseRepository,
        @LocalSource private val incomes: IncomeRepository,
        @LocalSource private val categories: CategoryRepository,
        @LocalSource private val sources: PaymentSourceRepository,
        private val preferences: UserPreferencesRepository,
        private val database: SpentzDatabase,
        private val aggregator: ReportAggregator,
    ) : ReportRepository {
        override fun observeAnnual(year: Int): Flow<AnnualReport> {
            val from = LocalDate(year - 1, 12, 1)
            val to = LocalDate(year, 12, 31)
            val data =
                combine(
                    expenses.observe(ExpenseFilter(from = from, to = to)),
                    incomes.observe(IncomeFilter(from = from, to = to)),
                    categories.observe(),
                    sources.observe(),
                    database.reportDao().observeYears(),
                ) { expenseList, incomeList, categoryList, sourceList, years ->
                    ReportData(expenseList, incomeList, categoryList, sourceList, years)
                }
            return combine(data, preferences.observe()) { reportData, prefs ->
                aggregator.annual(
                    year = year,
                    expenses = reportData.expenses,
                    incomes = reportData.incomes,
                    categories = reportData.categories,
                    sources = reportData.sources,
                    years = reportData.years,
                    trackingType = prefs.trackingType,
                )
            }
        }

        override fun observeStatement(
            from: LocalDate,
            to: LocalDate,
        ): Flow<AccountStatement> {
            val days = (from.daysUntil(to) + 1).coerceAtLeast(1)
            val previousTo = from.minus(1, DateTimeUnit.DAY)
            val previousFrom = previousTo.minus(days - 1, DateTimeUnit.DAY)
            val sameMonth = from.year == to.year && from.monthNumber == to.monthNumber
            val monthStart = LocalDate(from.year, from.monthNumber, 1)
            val monthEnd = YearMonth(from.year, from.monthNumber).lastDay
            val loadFrom = if (sameMonth) minOf(previousFrom, monthStart) else previousFrom
            val loadTo = if (sameMonth) maxOf(to, monthEnd) else to

            return combine(
                expenses.observe(ExpenseFilter(from = loadFrom, to = loadTo)),
                incomes.observe(IncomeFilter(from = loadFrom, to = loadTo)),
                categories.observe(),
                sources.observe(),
                preferences.observe(),
            ) { expenseList, incomeList, categoryList, sourceList, prefs ->
                aggregator.statement(
                    from = from,
                    to = to,
                    expenses = expenseList,
                    incomes = incomeList,
                    categories = categoryList,
                    sources = sourceList,
                    monthlyBudget = prefs.monthlyBudget,
                )
            }
        }

        private data class ReportData(
            val expenses: List<io.github.suricatoaviones.spentztrackr.domain.model.Expense>,
            val incomes: List<io.github.suricatoaviones.spentztrackr.domain.model.Income>,
            val categories: List<io.github.suricatoaviones.spentztrackr.domain.model.Category>,
            val sources: List<io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource>,
            val years: List<Int>,
        )
    }

/** Reportes remotos: `GET /reports` y `GET /reports/statement`. */
@Singleton
class RemoteReportRepository
    @Inject
    constructor(
        private val api: SpentzApi,
    ) : ReportRepository {
        override fun observeAnnual(year: Int): Flow<AnnualReport> =
            flow {
                val data = api.getAnnualReport(year).data ?: error("Respuesta de reporte sin datos")
                emit(data.toDomain(year))
            }

        override fun observeStatement(
            from: LocalDate,
            to: LocalDate,
        ): Flow<AccountStatement> =
            flow {
                val data =
                    api.getStatement(from.toString(), to.toString()).data
                        ?: error("Respuesta de estado de cuenta sin datos")
                emit(data.toDomain(from, to))
            }
    }

@Singleton
class DelegatingReportRepository
    @Inject
    constructor(
        @LocalSource private val local: ReportRepository,
        @RemoteSource private val remote: ReportRepository,
        private val settings: SettingsStore,
    ) : ReportRepository {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observeAnnual(year: Int): Flow<AnnualReport> =
            settings.settings
                .map { it.mode }
                .distinctUntilChanged()
                .flatMapLatest { mode ->
                    if (mode == AppMode.REMOTE) remote.observeAnnual(year) else local.observeAnnual(year)
                }

        @OptIn(ExperimentalCoroutinesApi::class)
        override fun observeStatement(
            from: LocalDate,
            to: LocalDate,
        ): Flow<AccountStatement> =
            settings.settings
                .map { it.mode }
                .distinctUntilChanged()
                .flatMapLatest { mode ->
                    if (mode == AppMode.REMOTE) remote.observeStatement(from, to) else local.observeStatement(from, to)
                }
    }
