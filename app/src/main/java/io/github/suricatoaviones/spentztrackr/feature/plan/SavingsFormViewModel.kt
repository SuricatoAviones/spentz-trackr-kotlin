package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoalDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.RateRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.SavingsGoalRepository
import io.github.suricatoaviones.spentztrackr.domain.service.ConversionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlin.time.Clock

data class SavingsFormUiState(
    val editingId: Long? = null,
    val loading: Boolean = true,
    val name: String = "",
    val targetText: String = "",
    val currency: CurrencyCode = CurrencyCode.USD,
    val rateText: String = "",
    val deadline: LocalDate? = null,
    val icon: String = "wallet",
    val color: String = "#10B981",
    val note: String = "",
    val previewUsd: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val nameError: Boolean = false,
    val targetError: Boolean = false,
    val rateError: Boolean = false,
    val deadlineError: Boolean = false,
    val saveError: Boolean = false,
) {
    val isEditing: Boolean get() = editingId != null
}

@HiltViewModel
class SavingsFormViewModel
    @Inject
    constructor(
        private val repository: SavingsGoalRepository,
        private val rates: RateRepository,
        private val conversion: ConversionService,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SavingsFormUiState())
        val uiState: StateFlow<SavingsFormUiState> = _uiState.asStateFlow()

        fun load(editingId: Long?) {
            if (!_uiState.value.loading) return
            viewModelScope.launch {
                val rate =
                    runCatching {
                        rates
                            .snapshot()
                            .preferred()
                            ?.toCanonicalString()
                            .orEmpty()
                    }.getOrDefault("")
                val existing = editingId?.let { runCatching { repository.find(it) }.getOrNull() }
                _uiState.update {
                    if (existing != null) {
                        recompute(
                            it.copy(
                                loading = false,
                                editingId = existing.id,
                                name = existing.name,
                                targetText = existing.targetAmount.toCanonicalString(),
                                currency = existing.currency,
                                rateText = existing.exchangeRate?.toCanonicalString().orEmpty(),
                                deadline = existing.deadline,
                                icon = existing.icon,
                                color = existing.color,
                                note = existing.note.orEmpty(),
                            ),
                        )
                    } else {
                        recompute(it.copy(loading = false, rateText = rate))
                    }
                }
            }
        }

        fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = false) }

        fun onTargetChange(value: String) = _uiState.update { recompute(it.copy(targetText = filterInput(value), targetError = false)) }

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

        fun onDeadlineChange(date: LocalDate?) = _uiState.update { it.copy(deadline = date, deadlineError = false) }

        fun onIconChange(icon: String) = _uiState.update { it.copy(icon = icon) }

        fun onColorChange(color: String) = _uiState.update { it.copy(color = color) }

        fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }

        fun save() {
            val state = _uiState.value
            if (state.saving || state.saved) return
            val target = Money.parseOrNull(state.targetText)
            val rate = state.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            val nameError = state.name.isBlank()
            val targetError = target == null || target.value.signum() <= 0
            val rateError = state.currency == CurrencyCode.VES && rate == null
            val today = clock.todayIn(TimeZone.currentSystemDefault())
            val deadlineError = state.deadline != null && state.deadline < today
            if (nameError || targetError || rateError || deadlineError) {
                _uiState.update {
                    it.copy(
                        nameError = nameError,
                        targetError = targetError,
                        rateError = rateError,
                        deadlineError = deadlineError,
                    )
                }
                return
            }
            val draft =
                SavingsGoalDraft(
                    name = state.name.trim(),
                    targetAmount = target,
                    currency = state.currency,
                    exchangeRate = rate.takeIf { state.currency == CurrencyCode.VES },
                    icon = state.icon,
                    color = state.color,
                    deadline = state.deadline,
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

        private fun recompute(state: SavingsFormUiState): SavingsFormUiState {
            val target = Money.parseOrNull(state.targetText) ?: return state.copy(previewUsd = null)
            val rate = state.rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            val frozen =
                runCatching { conversion.convert(state.currency, target, null, rate) }.getOrElse {
                    return state.copy(previewUsd = null)
                }
            return state.copy(previewUsd = frozen.usd.toCanonicalString())
        }

        private fun filterInput(value: String): String = value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
    }
