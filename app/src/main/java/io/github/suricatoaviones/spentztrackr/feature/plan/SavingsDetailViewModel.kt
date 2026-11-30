package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContributionDraft
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoal
import io.github.suricatoaviones.spentztrackr.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlin.time.Clock

data class SavingsDetailUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val goal: SavingsGoal? = null,
    val deleted: Boolean = false,
    val actionError: Boolean = false,
    val today: LocalDate = LocalDate(1970, 1, 1),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SavingsDetailViewModel
    @Inject
    constructor(
        private val repository: SavingsGoalRepository,
        clock: Clock,
    ) : ViewModel() {
        private val today = clock.todayIn(TimeZone.currentSystemDefault())
        private val goalId = MutableStateFlow<Long?>(null)
        private val retryTick = MutableStateFlow(0)
        private val actionError = MutableStateFlow(false)
        private val deleted = MutableStateFlow(false)

        private val goalFlow =
            combine(goalId, retryTick) { id, _ -> id }
                .flatMapLatest { id ->
                    if (id == null) {
                        kotlinx.coroutines.flow.flowOf(Result(null, false))
                    } else {
                        repository
                            .observeAll()
                            .map { goals -> Result(goals.firstOrNull { it.id == id }, false) }
                            .catch { emit(Result(null, true)) }
                    }
                }

        val uiState: StateFlow<SavingsDetailUiState> =
            combine(goalFlow, actionError, deleted) { result, failedAction, isDeleted ->
                SavingsDetailUiState(
                    loading = false,
                    error = result.failed,
                    goal = result.goal,
                    deleted = isDeleted,
                    actionError = failedAction,
                    today = today,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = SavingsDetailUiState(today = today),
            )

        fun load(id: Long) {
            if (goalId.value == null) goalId.value = id
        }

        fun retry() {
            actionError.value = false
            retryTick.value += 1
        }

        fun addContribution(
            amountText: String,
            currency: CurrencyCode,
            rateText: String,
            date: LocalDate,
            note: String,
        ) {
            val id = goalId.value ?: return
            val amount = Money.parseOrNull(amountText)
            if (amount == null || amount.value.signum() <= 0) {
                actionError.value = true
                return
            }
            val rate = rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            if (currency == CurrencyCode.VES && rate == null) {
                actionError.value = true
                return
            }
            viewModelScope.launch {
                val result =
                    runCatching {
                        repository.addContribution(
                            id,
                            SavingsContributionDraft(
                                amount = amount,
                                currency = currency,
                                exchangeRate = rate.takeIf { currency == CurrencyCode.VES },
                                contributedAt = date,
                                note = note.trim().takeIf { it.isNotBlank() },
                            ),
                        )
                    }
                actionError.value = result.isFailure
                if (result.isSuccess) retryTick.value += 1
            }
        }

        fun deleteContribution(contributionId: Long) {
            val id = goalId.value ?: return
            viewModelScope.launch {
                val result = runCatching { repository.deleteContribution(id, contributionId) }
                actionError.value = result.isFailure
                if (result.isSuccess) retryTick.value += 1
            }
        }

        fun deleteGoal() {
            val id = goalId.value ?: return
            viewModelScope.launch {
                val result = runCatching { repository.delete(id) }
                if (result.isSuccess) {
                    deleted.value = true
                } else {
                    actionError.value = true
                }
            }
        }

        private data class Result(
            val goal: SavingsGoal?,
            val failed: Boolean,
        )
    }
