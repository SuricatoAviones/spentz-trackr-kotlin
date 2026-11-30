package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringFrequency
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.CategoryRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.RateRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.RecurringPaymentRepository
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlin.time.Clock

data class RecurringFormUiState(
    val editingId: Long? = null,
    val loading: Boolean = true,
    val name: String = "",
    val amountText: String = "",
    val currency: CurrencyCode = CurrencyCode.USD,
    val rateText: String = "",
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val nextDueDate: LocalDate? = null,
    val categoryId: Long? = null,
    val categories: List<Category> = emptyList(),
    val icon: String = "wallet",
    val color: String = "#10B981",
    val active: Boolean = true,
    val note: String = "",
    val previewUsd: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val nameError: Boolean = false,
    val amountError: Boolean = false,
    val rateError: Boolean = false,
    val dateError: Boolean = false,
    val saveError: Boolean = false,
) {
    val isEditing: Boolean get() = editingId != null
}

@HiltViewModel
class RecurringFormViewModel
    @Inject
    constructor(
        private val repository: RecurringPaymentRepository,
        private val categoriesRepo: CategoryRepository,
        private val rates: RateRepository,
        private val conversion: ConversionService,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(RecurringFormUiState())
        val uiState: StateFlow<RecurringFormUiState> = _uiState.asStateFlow()

        fun load(editingId: Long?) {
            if (!_uiState.value.loading) return
            viewModelScope.launch {
                val categories = runCatching { categoriesRepo.observe(CategoryType.EXPENSE).first() }.getOrDefault(emptyList())
                val rate =
                    runCatching {
                        rates
                            .snapshot()
                            .preferred()
                            ?.toCanonicalString()
                            .orEmpty()
                    }.getOrDefault("")
                val existing = editingId?.let { runCatching { repository.find(it) }.getOrNull() }
                val today = clock.todayIn(TimeZone.currentSystemDefault())
                _uiState.update {
                    if (existing != null) {
                        recompute(
                            it.copy(
                                loading = false,
                                editingId = existing.id,
                                name = existing.name,
                                amountText = existing.amount.toCanonicalString(),
                                currency = existing.currency,
                                rateText = existing.exchangeRate?.toCanonicalString().orEmpty(),
                                frequency = existing.frequency,
                                nextDueDate = existing.nextDueDate,
                                categoryId = existing.categoryId,
                                categories = categories,
                                icon = existing.icon,
                                color = existing.color,
                                active = existing.active,
                                note = existing.note.orEmpty(),
                            ),
                        )
                    } else {
                        recompute(
                            it.copy(
                                loading = false,
                                categories = categories,
                                rateText = rate,
                                nextDueDate = today,
                            ),
                        )
                    }
                }
            }
        }

        fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = false) }

        fun onAmountChange(value: String) = _uiState.update { recompute(it.copy(amountText = filterInput(value), amountError = false)) }

        fun onCurrencyChange(currency: CurrencyCode) =
            _uiState.update {
                recompute(
                    it.copy(
                        currency = currency,
                        rateText = if (currency == CurrencyCode.VES) it.rateText else "",
                        rateError = false,
                    ),
                )
            }

        fun onRateChange(value: String) = _uiState.update { recompute(it.copy(rateText = filterInput(value), rateError = false)) }

        fun onFrequencyChange(value: RecurringFrequency) = _uiState.update { it.copy(frequency = value) }

        fun onDateChange(date: LocalDate) = _uiState.update { it.copy(nextDueDate = date, dateError = false) }

        fun onCategoryChange(id: Long?) = _uiState.update { it.copy(categoryId = id) }

        fun onIconChange(icon: String) = _uiState.update { it.copy(icon = icon) }

        fun onColorChange(color: String) = _uiState.update { it.copy(color = color) }

        fun onActiveChange(active: Boolean) = _uiState.update { it.copy(active = active) }

        fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }

        fun save() {
            val state = _uiState.value
            if (state.saving || state.saved) return
            val amount = Money.parseOrNull(state.amountText)
            val rate = state.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            val nameError = state.name.isBlank()
            val amountError = amount == null || amount.value.signum() <= 0
            val rateError = state.currency == CurrencyCode.VES && rate == null
            val dateError = state.nextDueDate == null
            if (nameError || amountError || rateError || dateError) {
                _uiState.update {
                    it.copy(
                        nameError = nameError,
                        amountError = amountError,
                        rateError = rateError,
                        dateError = dateError,
                    )
                }
                return
            }
            val draft =
                RecurringPaymentDraft(
                    name = state.name.trim(),
                    amount = amount,
                    currency = state.currency,
                    exchangeRate = rate.takeIf { state.currency == CurrencyCode.VES },
                    frequency = state.frequency,
                    nextDueDate = state.nextDueDate,
                    categoryId = state.categoryId,
                    icon = state.icon,
                    color = state.color,
                    active = state.active,
                    note = state.note.trim().takeIf { it.isNotBlank() },
                )
            _uiState.update { it.copy(saving = true, saveError = false) }
            viewModelScope.launch {
                val result =
                    runCatching {
                        if (state.editingId == null) repository.save(draft) else repository.update(state.editingId, draft)
                    }
                _uiState.update { it.copy(saving = false, saved = result.isSuccess, saveError = result.isFailure) }
            }
        }

        private fun recompute(state: RecurringFormUiState): RecurringFormUiState {
            val amount = Money.parseOrNull(state.amountText) ?: return state.copy(previewUsd = null)
            val rate = state.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            val frozen =
                runCatching { conversion.convert(state.currency, amount, null, rate) }.getOrElse {
                    return state.copy(previewUsd = null)
                }
            return state.copy(previewUsd = frozen.usd.toCanonicalString())
        }

        private fun filterInput(value: String): String = value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
    }
