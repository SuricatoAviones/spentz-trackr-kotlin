package io.github.suricatoaviones.spentztrackr.data.sync

import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.PaymentMethod
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.data.remote.dto.ExpenseRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.dto.IncomeRequestDto
import io.github.suricatoaviones.spentztrackr.data.remote.toRequestDto
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseDraft
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseItemDraft
import io.github.suricatoaviones.spentztrackr.domain.model.Income
import io.github.suricatoaviones.spentztrackr.domain.model.IncomeDraft
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** Caché remota y payload de la cola offline (F14b). */
class SyncMappingTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
    private val conversion = ConversionService()

    @Test
    fun `mapea un gasto remoto a la cache sin recalcular dinero`() {
        val expense =
            Expense(
                id = 7,
                categoryId = 1,
                paymentSourceId = 2,
                currency = CurrencyCode.VES,
                paymentMethod = PaymentMethod.PAGO_MOVIL,
                commission = Money.parse("5.00"),
                amount = Money.parse("100.00"),
                exchangeRate = Rate.parse("40.0000"),
                rateProvider = null,
                usdAmount = Money.parse("2.63"),
                usdtAmount = Money.parse("2.63"),
                description = "Café",
                note = null,
                spentAt = LocalDate.parse("2026-11-30"),
            )

        val entity = expense.toCacheEntity(now = 99)

        assertEquals(7L, entity.id)
        assertEquals("100.00", entity.amount)
        assertEquals("2.63", entity.usdAmount)
        assertEquals("pago_movil", entity.paymentMethod?.value)
        assertEquals(99L, entity.createdAt)
    }

    @Test
    fun `un borrador offline conserva los congelados locales y queda negativo`() {
        val draft =
            ExpenseDraft(
                categoryId = 1,
                paymentSourceId = 2,
                currency = CurrencyCode.VES,
                amount = Money.parse("80.00"),
                exchangeRate = Rate.parse("40.0000"),
                description = "Taxi",
                spentAt = LocalDate.parse("2026-11-30"),
                items = listOf(ExpenseItemDraft(CurrencyCode.USD, Money.parse("5.00"))),
            )
        val frozen = conversion.convertExpense(draft)

        val entity = draft.toCacheEntity(id = -1, frozen = frozen, now = 10)
        val item = draft.items.single().toCacheEntity(-1, conversion.convertItem(draft.items.single()), 10)

        assertEquals(-1L, entity.id)
        assertEquals("7.00", entity.usdAmount)
        assertEquals("7.00", entity.usdtAmount)
        assertEquals(-1L, item.expenseId)
        assertEquals("5.00", item.usdAmount)
    }

    @Test
    fun `mapea ingreso y catalogos a la cache`() {
        val income =
            Income(
                id = 4,
                categoryId = 3,
                currency = CurrencyCode.USD,
                amount = Money.parse("500.00"),
                exchangeRate = null,
                rateProvider = null,
                usdAmount = Money.parse("500.00"),
                usdtAmount = Money.parse("500.00"),
                description = "Salario",
                note = null,
                receivedAt = LocalDate.parse("2026-11-01"),
            )
        val category =
            Category(
                id = 3,
                name = "Salario",
                icon = "banknote",
                color = "#10B981",
                type = CategoryType.INCOME,
                budget = null,
                isSystem = true,
            )
        val source = PaymentSource(2, "Banesco", "landmark", "#3B82F6", true)

        assertEquals("500.00", income.toCacheEntity(1).usdAmount)
        assertEquals("income", category.toCacheEntity(1).type.value)
        assertEquals("Banesco", source.toCacheEntity(1).name)
    }

    @Test
    fun `los ids temporales no chocan tras reiniciar la app`() {
        assertEquals(-1L, nextTempId(null))
        assertEquals(-1L, nextTempId(0L))
        assertEquals(-1L, nextTempId(900L))
        assertEquals(-2L, nextTempId(-1L))
        assertEquals(-8L, nextTempId(-7L))
    }

    @Test
    fun `una edicion offline conserva el id remoto y el payload actualizado`() {
        val draft =
            ExpenseDraft(
                categoryId = 2,
                paymentSourceId = 1,
                currency = CurrencyCode.USD,
                amount = Money.parse("42.00"),
                description = "Editado sin red",
                spentAt = LocalDate.parse("2026-12-01"),
            )
        val frozen = conversion.convertExpense(draft)

        val entity = draft.toCacheEntity(id = 900, frozen = frozen, now = 5)
        val encoded = json.encodeToString(ExpenseRequestDto.serializer(), draft.toRequestDto())
        val decoded = json.decodeFromString(ExpenseRequestDto.serializer(), encoded)

        assertEquals(900L, entity.id)
        assertEquals("Editado sin red", entity.description)
        assertEquals("Editado sin red", decoded.description)
        assertEquals("42.00", decoded.amount.toPlainString())
    }

    @Test
    fun `los tipos de operacion distinguen gastos e ingresos`() {
        assertEquals(true, SyncOperationType.isExpense(SyncOperationType.EXPENSE_CREATE))
        assertEquals(true, SyncOperationType.isExpense(SyncOperationType.EXPENSE_UPDATE))
        assertEquals(true, SyncOperationType.isExpense(SyncOperationType.EXPENSE_DELETE))
        assertEquals(false, SyncOperationType.isExpense(SyncOperationType.INCOME_CREATE))
        assertEquals(true, SyncOperationType.isIncome(SyncOperationType.INCOME_DELETE))
        assertEquals(false, SyncOperationType.isIncome(SyncOperationType.EXPENSE_UPDATE))
    }

    @Test
    fun `el payload de la cola sobrevive al roundtrip json`() {
        val draft =
            ExpenseDraft(
                categoryId = 1,
                paymentSourceId = 2,
                currency = CurrencyCode.VES,
                amount = Money.parse("80.00"),
                exchangeRate = Rate.parse("40.0000"),
                description = "Taxi",
                spentAt = LocalDate.parse("2026-11-30"),
            )
        val encoded = json.encodeToString(ExpenseRequestDto.serializer(), draft.toRequestDto())
        val decoded = json.decodeFromString(ExpenseRequestDto.serializer(), encoded)
        val income =
            IncomeDraft(
                categoryId = 3,
                currency = CurrencyCode.USD,
                amount = Money.parse("10.00"),
                description = "Venta",
                receivedAt = LocalDate.parse("2026-11-30"),
            )
        val encodedIncome = json.encodeToString(IncomeRequestDto.serializer(), income.toRequestDto())
        val decodedIncome = json.decodeFromString(IncomeRequestDto.serializer(), encodedIncome)

        assertEquals("80.00", decoded.amount.toPlainString())
        assertEquals("2026-11-30", decoded.spentAt)
        assertEquals("10.00", decodedIncome.amount.toPlainString())
    }
}
