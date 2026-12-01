package io.github.suricatoaviones.spentztrackr.feature.expenses

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.PaymentMethod
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.core.money.RateProvider
import io.github.suricatoaviones.spentztrackr.data.local.AiExpenseHandoff
import io.github.suricatoaviones.spentztrackr.data.local.AiFileStager
import io.github.suricatoaviones.spentztrackr.data.local.ReceiptStore
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AiException
import io.github.suricatoaviones.spentztrackr.domain.model.AiExpensePrefill
import io.github.suricatoaviones.spentztrackr.domain.model.AiReceiptDraft
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.Expense
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseDraft
import io.github.suricatoaviones.spentztrackr.domain.model.ExpenseItemDraft
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource
import io.github.suricatoaviones.spentztrackr.domain.repository.AiRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.CategoryRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.CommissionSettings
import io.github.suricatoaviones.spentztrackr.domain.repository.CommissionSettingsRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.ExpenseRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.PaymentSourceRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.RateRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.RateSnapshot
import io.github.suricatoaviones.spentztrackr.domain.service.CommissionCalculator
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

/** De dónde viene la tasa precargada (badge en el formulario). */
enum class RateBadge { BCV, PARALELO, MANUAL, ESTIMADA }

/** Porción extra del formulario (moneda + monto + tasa si es Bs). */
data class ExpenseItemForm(
    val key: Long,
    val currency: CurrencyCode = CurrencyCode.USD,
    val amountText: String = "",
    val rateText: String = "",
    val amountError: Boolean = false,
    val rateError: Boolean = false,
)

data class ExpenseFormUiState(
    val editingId: Long? = null,
    val loading: Boolean = true,
    // Campos
    val amountText: String = "",
    val currency: CurrencyCode = CurrencyCode.USD,
    val paymentMethod: PaymentMethod? = null,
    /** null = sin comisión. */
    val commissionText: String? = null,
    /** true cuando el usuario tocó la comisión: se deja de autocalcular. */
    val commissionEdited: Boolean = false,
    val rateText: String = "",
    val rateBadge: RateBadge? = null,
    /** Proveedor real de la tasa (se conserva aunque el badge diga Estimada). */
    val rateProvider: RateProvider? = null,
    /** true cuando el usuario tocó la tasa: deja de refrescarse sola. */
    val rateEdited: Boolean = false,
    val categoryId: Long? = null,
    val sourceId: Long? = null,
    val date: LocalDate? = null,
    val description: String = "",
    val note: String = "",
    /** Porciones extra, máximo 6 (regla del backend). */
    val items: List<ExpenseItemForm> = emptyList(),
    /** Comprobante local: nombre en `filesDir/receipts`. */
    val receiptPath: String? = null,
    val originalReceiptPath: String? = null,
    val receiptError: Boolean = false,
    /** Solo el modo local guarda comprobantes (ver docs/08 F9). */
    val localMode: Boolean = true,
    // IA (F13): lectura de factura; la app no guarda la clave.
    val aiAvailable: Boolean = false,
    val aiScanning: Boolean = false,
    val aiError: AiException? = null,
    val aiWarnings: List<String> = emptyList(),
    val aiDraftApplied: Boolean = false,
    // Catálogos
    val categories: List<Category> = emptyList(),
    val sources: List<PaymentSource> = emptyList(),
    // Estado
    val saving: Boolean = false,
    val saved: Boolean = false,
    val amountError: Boolean = false,
    val rateError: Boolean = false,
    val descriptionError: Boolean = false,
    val categoryError: Boolean = false,
    val sourceError: Boolean = false,
    val saveError: Boolean = false,
    /** Vista previa del congelado total ("10.50"), en vivo (docs/06). */
    val previewUsd: String? = null,
) {
    val isEditing: Boolean get() = editingId != null
}

/**
 * Formulario de gasto (docs/06): moneda, monto, método/comisión/tasa para Bs,
 * equivalente congelado en vivo, categoría y origen. En edición repuebla el
 * gasto tal cual quedó congelado; al guardar el repositorio congela de nuevo
 * (local) o delega al backend (remoto).
 */
@HiltViewModel
class ExpenseFormViewModel
    @Inject
    constructor(
        private val expenses: ExpenseRepository,
        private val categoriesRepo: CategoryRepository,
        private val sourcesRepo: PaymentSourceRepository,
        private val rates: RateRepository,
        private val commissionSettings: CommissionSettingsRepository,
        private val conversion: ConversionService,
        private val commissionCalculator: CommissionCalculator,
        private val receipts: ReceiptStore,
        private val appSettings: SettingsStore,
        private val ai: AiRepository,
        private val aiFiles: AiFileStager,
        private val handoff: AiExpenseHandoff,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ExpenseFormUiState())
        val uiState: StateFlow<ExpenseFormUiState> = _uiState.asStateFlow()

        private var settings: CommissionSettings? = null
        private var nextItemKey = 1L

        /**
         * La tasa puede refrescarse sola (worker o "si > 60 min") mientras el
         * usuario no haya editado el campo ni esté editando un gasto existente.
         */
        init {
            viewModelScope.launch {
                rates.observeSnapshot().collect { snapshot ->
                    _uiState.update { state ->
                        if (state.loading || state.editingId != null || state.rateEdited) {
                            state
                        } else {
                            recompute(
                                state.copy(
                                    rateText = snapshot.preferred()?.toCanonicalString().orEmpty(),
                                    rateBadge = snapshot.badge(),
                                    rateProvider = snapshot.provider,
                                ),
                            )
                        }
                    }
                }
            }
        }

        /** Carga catálogos + tasa del día; repuebla si es edición. Idempotente. */
        fun load(editingId: Long?) {
            if (!_uiState.value.loading) return
            // Refresco no bloqueante (docs/08 F5): si la tasa tiene > 60 min,
            // se pide en segundo plano; el formulario usa la cache al instante.
            viewModelScope.launch { runCatching { rates.refreshIfStale() } }
            viewModelScope.launch {
                try {
                    val cats = categoriesRepo.observe(CategoryType.EXPENSE).first()
                    val srcs = sourcesRepo.observe().first()
                    val snapshot = withTimeoutOrNull(2_000) { runCatching { rates.snapshot() }.getOrNull() } ?: RateSnapshot()
                    val commission = runCatching { commissionSettings.settings() }.getOrNull()
                    val localMode = runCatching { appSettings.snapshot().mode }.getOrNull() != AppMode.REMOTE
                    settings = commission

                    if (editingId != null) {
                        val expense = expenses.find(editingId)
                        if (expense != null) {
                            _uiState.update { it.fromExpense(expense, cats, srcs, localMode) }
                            return@launch
                        }
                    }
                    _uiState.update { state ->
                        recompute(
                            state.copy(
                                loading = false,
                                categories = cats,
                                sources = srcs,
                                localMode = localMode,
                                date = clock.todayIn(TimeZone.currentSystemDefault()),
                                rateText = snapshot.preferred()?.toCanonicalString().orEmpty(),
                                rateBadge = snapshot.badge(),
                                rateProvider = snapshot.provider,
                            ),
                        )
                    }
                    val prefill = handoff.take()
                    if (editingId == null && prefill != null) applyPrefill(prefill)
                    if (!localMode) refreshAiAvailability()
                } catch (t: Throwable) {
                    if (t is CancellationException) throw t
                    _uiState.update { it.copy(loading = false) }
                }
            }
        }

        fun onAmountChange(value: String) = _uiState.update { recompute(autoCommission(it.copy(amountText = value.filterInput()))) }

        fun onCurrencyChange(currency: CurrencyCode) =
            _uiState.update {
                recompute(
                    autoCommission(
                        it.copy(
                            currency = currency,
                            // Al dejar Bs se limpian método y comisión; la tasa
                            // se conserva por si vuelve (el congelado no la usa).
                            paymentMethod = if (currency == CurrencyCode.VES) it.paymentMethod else null,
                            commissionText = if (currency == CurrencyCode.VES) it.commissionText else null,
                            commissionEdited = if (currency == CurrencyCode.VES) it.commissionEdited else false,
                            rateBadge = if (currency == CurrencyCode.VES) it.rateBadge else null,
                        ),
                    ),
                )
            }

        fun onMethodChange(method: PaymentMethod?) = _uiState.update { recompute(autoCommission(it.copy(paymentMethod = method))) }

        fun onCommissionChange(value: String) =
            _uiState.update {
                recompute(
                    it.copy(
                        commissionText = value.filterInput().takeIf { text -> text.isNotBlank() },
                        commissionEdited = true,
                    ),
                )
            }

        fun onClearCommission() = _uiState.update { recompute(it.copy(commissionText = null, commissionEdited = true)) }

        fun onRateChange(value: String) =
            _uiState.update {
                val text = value.filterInput()
                recompute(
                    it.copy(
                        rateText = text,
                        rateBadge = null,
                        rateProvider = if (text.isNotBlank()) RateProvider.CUSTOM else null,
                        rateEdited = true,
                    ),
                )
            }

        fun onCategoryChange(categoryId: Long?) = _uiState.update { it.copy(categoryId = categoryId, categoryError = false) }

        fun onSourceChange(sourceId: Long?) = _uiState.update { it.copy(sourceId = sourceId, sourceError = false) }

        fun onDateChange(date: LocalDate) = _uiState.update { it.copy(date = date) }

        fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value, descriptionError = false) }

        fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }

        // ---------- porciones extra (F9) ----------

        fun addItem() =
            _uiState.update { state ->
                if (state.items.size >= MAX_ITEMS) {
                    state
                } else {
                    state.copy(items = state.items + ExpenseItemForm(key = nextItemKey++))
                }
            }

        fun removeItem(key: Long) = _uiState.update { state -> recompute(state.copy(items = state.items.filterNot { it.key == key })) }

        fun onItemCurrencyChange(
            key: Long,
            currency: CurrencyCode,
        ) = _uiState.update { state ->
            recompute(
                state.copy(
                    items =
                        state.items.map { item ->
                            if (item.key != key) {
                                item
                            } else {
                                item.copy(
                                    currency = currency,
                                    rateError = false,
                                    rateText = if (currency == CurrencyCode.VES) item.rateText else "",
                                )
                            }
                        },
                ),
            )
        }

        fun onItemAmountChange(
            key: Long,
            value: String,
        ) = _uiState.update { state ->
            recompute(
                state.copy(
                    items =
                        state.items.map { item ->
                            if (item.key == key) item.copy(amountText = value.filterInput(), amountError = false) else item
                        },
                ),
            )
        }

        fun onItemRateChange(
            key: Long,
            value: String,
        ) = _uiState.update { state ->
            recompute(
                state.copy(
                    items =
                        state.items.map { item ->
                            if (item.key == key) item.copy(rateText = value.filterInput(), rateError = false) else item
                        },
                ),
            )
        }

        // ---------- comprobante local (F9) ----------

        fun onReceiptPicked(uri: Uri) {
            viewModelScope.launch {
                val name = receipts.save(uri)
                if (name == null) {
                    _uiState.update { it.copy(receiptError = true) }
                    return@launch
                }
                val state = _uiState.value
                val previous = state.receiptPath
                // Si ya había una foto nueva sin guardar, se descarta.
                if (previous != null && previous != state.originalReceiptPath) receipts.delete(previous)
                _uiState.update { it.copy(receiptPath = name, receiptError = false) }
            }
        }

        fun onReceiptRemoved() {
            val state = _uiState.value
            val current = state.receiptPath ?: return
            if (current != state.originalReceiptPath) {
                viewModelScope.launch { receipts.delete(current) }
            }
            _uiState.update { it.copy(receiptPath = null, receiptError = false) }
        }

        // ---------- IA: leer factura (F13) ----------

        /**
         * Envía una foto/PDF al backend y vuelca el borrador en el formulario.
         * Nunca guarda el gasto: la persona revisa y pulsa Guardar.
         */
        fun scanReceipt(uri: Uri) {
            val state = _uiState.value
            if (!state.aiAvailable || state.aiScanning) return
            _uiState.update { it.copy(aiScanning = true, aiError = null, aiWarnings = emptyList()) }
            viewModelScope.launch {
                val upload = aiFiles.stage(uri)
                if (upload == null) {
                    _uiState.update {
                        it.copy(
                            aiScanning = false,
                            aiError = AiException("file", "No se pudo preparar el archivo"),
                        )
                    }
                    return@launch
                }
                try {
                    val draft = ai.scanReceipt(upload)
                    applyReceiptDraft(draft)
                } catch (throwable: Throwable) {
                    _uiState.update {
                        it.copy(
                            aiScanning = false,
                            aiError = throwable as? AiException ?: AiException(null, throwable.message),
                        )
                    }
                } finally {
                    aiFiles.cleanup(listOf(upload))
                }
            }
        }

        fun dismissAiError() = _uiState.update { it.copy(aiError = null) }

        fun dismissAiWarnings() = _uiState.update { it.copy(aiWarnings = emptyList()) }

        private fun refreshAiAvailability() {
            viewModelScope.launch {
                val ready =
                    runCatching {
                        ai.settings().setting?.let { it.ready && it.supportsVision } == true
                    }.getOrDefault(false)
                _uiState.update { it.copy(aiAvailable = ready) }
            }
        }

        private fun applyReceiptDraft(draft: AiReceiptDraft) {
            _uiState.update { state ->
                val categoryId = draft.categoryId?.takeIf { id -> state.categories.any { it.id == id } }
                val sourceId = draft.paymentSourceId?.takeIf { id -> state.sources.any { it.id == id } }
                val currency = draft.currency ?: state.currency
                val rate = draft.exchangeRate
                val amount = draft.amount?.toCanonicalString() ?: state.amountText
                recompute(
                    state.copy(
                        amountText = amount,
                        currency = currency,
                        paymentMethod =
                            if (currency == CurrencyCode.VES) {
                                draft.paymentMethod ?: state.paymentMethod
                            } else {
                                null
                            },
                        commissionText = if (currency == CurrencyCode.VES) state.commissionText else null,
                        rateText = rate?.toCanonicalString() ?: state.rateText,
                        rateProvider = if (rate != null) RateProvider.CUSTOM else state.rateProvider,
                        rateBadge = if (rate != null) null else state.rateBadge,
                        rateEdited = rate != null || state.rateEdited,
                        categoryId = categoryId ?: state.categoryId,
                        sourceId = sourceId ?: state.sourceId,
                        date = draft.spentAt ?: state.date,
                        description = draft.description ?: state.description,
                        note = draft.note ?: state.note,
                        aiScanning = false,
                        aiError = null,
                        aiWarnings = draft.warnings,
                        aiDraftApplied = true,
                    ),
                )
            }
        }

        private fun applyPrefill(prefill: AiExpensePrefill) {
            _uiState.update { state ->
                val categoryId = prefill.categoryId?.takeIf { id -> state.categories.any { it.id == id } }
                val sourceId = prefill.paymentSourceId?.takeIf { id -> state.sources.any { it.id == id } }
                val rate = prefill.exchangeRate
                recompute(
                    state.copy(
                        amountText = prefill.amount.toCanonicalString(),
                        currency = prefill.currency,
                        paymentMethod =
                            if (prefill.currency == CurrencyCode.VES) {
                                prefill.paymentMethod ?: state.paymentMethod
                            } else {
                                null
                            },
                        commissionText = if (prefill.currency == CurrencyCode.VES) state.commissionText else null,
                        rateText = rate?.toCanonicalString() ?: state.rateText,
                        rateProvider = if (rate != null) RateProvider.CUSTOM else state.rateProvider,
                        rateBadge = if (rate != null) null else state.rateBadge,
                        rateEdited = rate != null || state.rateEdited,
                        categoryId = categoryId ?: state.categoryId,
                        sourceId = sourceId ?: state.sourceId,
                        date = prefill.spentAt,
                        description = prefill.description,
                        note = prefill.note ?: state.note,
                        aiDraftApplied = true,
                    ),
                )
            }
        }

        fun save() {
            val state = _uiState.value
            if (state.saving || state.saved) return

            val amount = Money.parseOrNull(state.amountText)
            val rate = state.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)

            var itemsInvalid = false
            val itemDrafts = mutableListOf<ExpenseItemDraft>()
            val itemForms =
                state.items.map { item ->
                    val itemAmount = Money.parseOrNull(item.amountText)
                    val itemRate = item.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
                    val badAmount = itemAmount == null || itemAmount.value.signum() <= 0
                    val badRate = item.currency == CurrencyCode.VES && itemRate == null
                    if (badAmount || badRate) {
                        itemsInvalid = true
                    } else {
                        itemDrafts +=
                            ExpenseItemDraft(
                                currency = item.currency,
                                amount = itemAmount,
                                exchangeRate = itemRate.takeIf { item.currency == CurrencyCode.VES },
                            )
                    }
                    item.copy(amountError = badAmount, rateError = badRate)
                }
            if (itemsInvalid) {
                _uiState.update { it.copy(items = itemForms) }
                return
            }
            _uiState.update { it.copy(items = itemForms) }

            val invalidAmount = amount == null || amount.value.signum() <= 0
            val invalidRate = state.currency == CurrencyCode.VES && rate == null
            val invalidDescription = state.description.isBlank()
            val invalidCategory = state.categoryId == null
            val invalidSource = state.sourceId == null
            if (invalidAmount || invalidRate || invalidDescription || invalidCategory || invalidSource) {
                _uiState.update {
                    it.copy(
                        amountError = invalidAmount,
                        rateError = invalidRate,
                        descriptionError = invalidDescription,
                        categoryError = invalidCategory,
                        sourceError = invalidSource,
                    )
                }
                return
            }

            val draft =
                ExpenseDraft(
                    categoryId = state.categoryId,
                    paymentSourceId = state.sourceId,
                    currency = state.currency,
                    paymentMethod = state.paymentMethod.takeIf { state.currency == CurrencyCode.VES },
                    commission = state.commission.takeIf { state.currency == CurrencyCode.VES },
                    amount = amount,
                    exchangeRate = rate.takeIf { state.currency == CurrencyCode.VES },
                    rateProvider = state.rateProvider,
                    description = state.description.trim(),
                    note = state.note.trim().takeIf { text -> text.isNotBlank() },
                    spentAt = state.date ?: clock.todayIn(TimeZone.currentSystemDefault()),
                    items = itemDrafts,
                    receiptPath = state.receiptPath,
                )

            _uiState.update { it.copy(saving = true, saveError = false) }
            viewModelScope.launch {
                try {
                    val editingId = state.editingId
                    if (editingId == null) {
                        expenses.save(draft)
                    } else {
                        expenses.update(editingId, draft)
                    }
                    _uiState.update { it.copy(saving = false, saved = true) }
                } catch (t: Throwable) {
                    if (t is CancellationException) throw t
                    _uiState.update { it.copy(saving = false, saveError = true) }
                }
            }
        }

        // ---------- helpers ----------

        /** Recalcula la comisión solo si el usuario no la ha tocado (ADR-006). */
        private fun autoCommission(state: ExpenseFormUiState): ExpenseFormUiState {
            if (state.currency != CurrencyCode.VES || state.commissionEdited) return state
            val settings = settings ?: return state
            val amount = Money.parseOrNull(state.amountText) ?: return state.copy(commissionText = null)
            val method = state.paymentMethod ?: return state.copy(commissionText = null)
            val commission = commissionCalculator.calculate(amount, settings.minCommission, settings.ratePercent)
            return state.copy(commissionText = commission.toCanonicalString())
        }

        private fun recompute(state: ExpenseFormUiState): ExpenseFormUiState {
            val amount = Money.parseOrNull(state.amountText) ?: return state.copy(previewUsd = null)
            val rate = state.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            val main =
                try {
                    conversion.convert(state.currency, amount, state.commission, rate)
                } catch (expected: ConversionService.MissingRateException) {
                    return state.copy(previewUsd = null)
                }
            var total = main.usd
            for (item in state.items) {
                val itemAmount = Money.parseOrNull(item.amountText) ?: return state.copy(previewUsd = null)
                if (itemAmount.value.signum() <= 0) return state.copy(previewUsd = null)
                val itemRate = item.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
                val frozen =
                    try {
                        conversion.convert(item.currency, itemAmount, commission = null, rate = itemRate)
                    } catch (expected: ConversionService.MissingRateException) {
                        return state.copy(previewUsd = null)
                    }
                total += frozen.usd
            }
            return state.copy(previewUsd = total.toCanonicalString())
        }

        private fun ExpenseFormUiState.fromExpense(
            expense: Expense,
            cats: List<Category>,
            srcs: List<PaymentSource>,
            localMode: Boolean,
        ): ExpenseFormUiState {
            val itemForms =
                expense.items.map { item ->
                    ExpenseItemForm(
                        key = nextItemKey++,
                        currency = item.currency,
                        amountText = item.amount.toCanonicalString(),
                        rateText = item.exchangeRate?.toCanonicalString().orEmpty(),
                    )
                }
            return recompute(
                copy(
                    loading = false,
                    editingId = expense.id,
                    categories = cats,
                    sources = srcs,
                    localMode = localMode,
                    amountText = expense.amount.toCanonicalString(),
                    currency = expense.currency,
                    paymentMethod = expense.paymentMethod,
                    commissionText = expense.commission?.toCanonicalString(),
                    commissionEdited = expense.commission != null,
                    rateText = expense.exchangeRate?.toCanonicalString().orEmpty(),
                    rateBadge =
                        when (expense.rateProvider) {
                            RateProvider.BCV -> RateBadge.BCV
                            RateProvider.PARALELO -> RateBadge.PARALELO
                            RateProvider.USER, RateProvider.CUSTOM -> RateBadge.MANUAL
                            null -> null
                        },
                    rateProvider = expense.rateProvider,
                    categoryId = expense.categoryId,
                    sourceId = expense.paymentSourceId,
                    date = expense.spentAt,
                    description = expense.description,
                    note = expense.note.orEmpty(),
                    items = itemForms,
                    receiptPath = expense.receiptPath,
                    originalReceiptPath = expense.receiptPath,
                ),
            )
        }

        private fun RateSnapshot.badge(): RateBadge? =
            when {
                estimated -> RateBadge.ESTIMADA
                manual != null -> RateBadge.MANUAL
                bcv != null -> RateBadge.BCV
                paralelo != null -> RateBadge.PARALELO
                else -> null
            }

        private fun String.filterInput(): String = filter { c -> c.isDigit() || c == '.' || c == ',' }.replace(',', '.')

        private companion object {
            const val MAX_ITEMS = 6
        }
    }

private val ExpenseFormUiState.commission: Money?
    get() = commissionText?.let(Money::parseOrNull)
