package io.github.suricatoaviones.spentztrackr.feature.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.domain.model.CardBrand
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.CreditCardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class CardFormUiState(
    val editingId: Long? = null,
    val loading: Boolean = true,
    val bank: String = "",
    val name: String = "",
    val lastFour: String = "",
    val brand: CardBrand = CardBrand.OTHER,
    val currency: CurrencyCode = CurrencyCode.VES,
    val limitText: String = "",
    val cutDayText: String = "15",
    val dueDayText: String = "5",
    val interestText: String = "",
    val minimumRateText: String = "",
    val icon: String = "credit-card",
    val color: String = "#8B5CF6",
    val active: Boolean = true,
    val note: String = "",
    val saving: Boolean = false,
    val saved: Boolean = false,
    val bankError: Boolean = false,
    val nameError: Boolean = false,
    val limitError: Boolean = false,
    val cutDayError: Boolean = false,
    val dueDayError: Boolean = false,
    val lastFourError: Boolean = false,
    val saveError: Boolean = false,
) {
    val isEditing: Boolean get() = editingId != null
}

@HiltViewModel
class CardFormViewModel
    @Inject
    constructor(
        private val repository: CreditCardRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(CardFormUiState())
        val uiState: StateFlow<CardFormUiState> = _uiState.asStateFlow()

        fun load(editingId: Long?) {
            if (!_uiState.value.loading) return
            viewModelScope.launch {
                val existing = editingId?.let { runCatching { repository.find(it)?.card }.getOrNull() }
                _uiState.update { state ->
                    if (existing == null) {
                        state.copy(loading = false)
                    } else {
                        state.copy(
                            loading = false,
                            editingId = existing.id,
                            bank = existing.bank,
                            name = existing.name,
                            lastFour = existing.lastFour.orEmpty(),
                            brand = existing.brand,
                            currency = existing.currency,
                            limitText = existing.creditLimit.toCanonicalString(),
                            cutDayText = existing.cutDay.toString(),
                            dueDayText = existing.dueDay.toString(),
                            interestText = existing.annualInterestRate?.toPlainString().orEmpty(),
                            minimumRateText = existing.minimumPaymentRate?.toPlainString().orEmpty(),
                            icon = existing.icon,
                            color = existing.color,
                            active = existing.active,
                            note = existing.note.orEmpty(),
                        )
                    }
                }
            }
        }

        fun onBank(value: String) = _uiState.update { it.copy(bank = value, bankError = false) }

        fun onName(value: String) = _uiState.update { it.copy(name = value, nameError = false) }

        fun onLastFour(value: String) = _uiState.update { it.copy(lastFour = value.filter(Char::isDigit).take(4), lastFourError = false) }

        fun onBrand(value: CardBrand) = _uiState.update { it.copy(brand = value) }

        fun onCurrency(value: CurrencyCode) = _uiState.update { it.copy(currency = value) }

        fun onLimit(value: String) = _uiState.update { it.copy(limitText = filterInput(value), limitError = false) }

        fun onCutDay(value: String) = _uiState.update { it.copy(cutDayText = value.filter(Char::isDigit).take(2), cutDayError = false) }

        fun onDueDay(value: String) = _uiState.update { it.copy(dueDayText = value.filter(Char::isDigit).take(2), dueDayError = false) }

        fun onInterest(value: String) = _uiState.update { it.copy(interestText = filterInput(value)) }

        fun onMinimumRate(value: String) = _uiState.update { it.copy(minimumRateText = filterInput(value)) }

        fun onIcon(value: String) = _uiState.update { it.copy(icon = value) }

        fun onColor(value: String) = _uiState.update { it.copy(color = value) }

        fun onActive(value: Boolean) = _uiState.update { it.copy(active = value) }

        fun onNote(value: String) = _uiState.update { it.copy(note = value) }

        fun save() {
            val state = _uiState.value
            if (state.saving || state.saved) return
            val limit = Money.parseOrNull(state.limitText)
            val cutDay = state.cutDayText.toIntOrNull()
            val dueDay = state.dueDayText.toIntOrNull()
            val bankError = state.bank.isBlank()
            val nameError = state.name.isBlank()
            val limitError = limit == null || limit.value.signum() <= 0
            val cutDayError = cutDay == null || cutDay !in 1..31
            val dueDayError = dueDay == null || dueDay !in 1..31
            val lastFourError = state.lastFour.isNotEmpty() && state.lastFour.length != 4
            if (bankError || nameError || limitError || cutDayError || dueDayError || lastFourError) {
                _uiState.update {
                    it.copy(
                        bankError = bankError,
                        nameError = nameError,
                        limitError = limitError,
                        cutDayError = cutDayError,
                        dueDayError = dueDayError,
                        lastFourError = lastFourError,
                    )
                }
                return
            }
            val draft =
                CreditCardDraft(
                    bank = state.bank.trim(),
                    name = state.name.trim(),
                    lastFour = state.lastFour.takeIf { it.isNotEmpty() },
                    brand = state.brand,
                    currency = state.currency,
                    creditLimit = limit,
                    cutDay = cutDay,
                    dueDay = dueDay,
                    annualInterestRate = state.interestText.takeIf { it.isNotBlank() }?.toBigDecimalOrNull(),
                    minimumPaymentRate = state.minimumRateText.takeIf { it.isNotBlank() }?.toBigDecimalOrNull(),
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

        private fun filterInput(value: String): String = value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
    }

private fun BigDecimal.toPlain(): String = toPlainString()
