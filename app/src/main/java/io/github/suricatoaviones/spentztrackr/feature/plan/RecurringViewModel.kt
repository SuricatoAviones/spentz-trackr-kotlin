package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPayment
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.RecurringPaymentRepository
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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlin.time.Clock

data class RecurringUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val actionError: Boolean = false,
    val payments: List<RecurringPayment> = emptyList(),
    val today: kotlinx.datetime.LocalDate = kotlinx.datetime.LocalDate(1970, 1, 1),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RecurringViewModel
    @Inject
    constructor(
        private val repository: RecurringPaymentRepository,
        clock: Clock,
    ) : ViewModel() {
        private val today = clock.todayIn(TimeZone.currentSystemDefault())
        private val retryTick = MutableStateFlow(0)
        private val actionError = MutableStateFlow(false)

        private val payments =
            retryTick.flatMapLatest {
                repository
                    .observeAll()
                    .map { Result(rows = it, failed = false) }
                    .catch { emit(Result(rows = emptyList(), failed = true)) }
            }

        val uiState: StateFlow<RecurringUiState> =
            combine(payments, actionError) { result, failedAction ->
                RecurringUiState(
                    loading = false,
                    error = result.failed,
                    actionError = failedAction,
                    payments = result.rows,
                    today = today,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = RecurringUiState(today = today),
            )

        fun retry() {
            actionError.value = false
            retryTick.value += 1
        }

        fun markPaid(id: Long) = action { repository.markPaid(id) }

        fun toggleActive(payment: RecurringPayment) =
            action {
                val draft =
                    RecurringPaymentDraft(
                        name = payment.name,
                        amount = payment.amount,
                        currency = payment.currency,
                        exchangeRate = payment.exchangeRate,
                        frequency = payment.frequency,
                        nextDueDate = payment.nextDueDate ?: today,
                        categoryId = payment.categoryId,
                        icon = payment.icon,
                        color = payment.color,
                        active = !payment.active,
                        note = payment.note,
                    )
                repository.update(payment.id, draft)
            }

        fun delete(id: Long) = action { repository.delete(id) }

        private fun action(block: suspend () -> Unit) {
            viewModelScope.launch {
                val result = runCatching { block() }
                actionError.value = result.isFailure
                if (result.isSuccess) retryTick.value += 1
            }
        }

        private data class Result(
            val rows: List<RecurringPayment>,
            val failed: Boolean,
        )
    }
