package io.github.suricatoaviones.spentztrackr.feature.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.domain.model.CardPaymentDraft
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDetail
import io.github.suricatoaviones.spentztrackr.domain.model.StatementDraft
import io.github.suricatoaviones.spentztrackr.domain.repository.CreditCardRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlin.time.Clock

data class CardDetailUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val detail: CreditCardDetail? = null,
    val deleted: Boolean = false,
    val actionError: Boolean = false,
    val today: LocalDate = LocalDate(1970, 1, 1),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CardDetailViewModel
    @Inject
    constructor(
        private val repository: CreditCardRepository,
        clock: Clock,
    ) : ViewModel() {
        private val today = clock.todayIn(TimeZone.currentSystemDefault())
        private val cardId = MutableStateFlow<Long?>(null)
        private val retryTick = MutableStateFlow(0)
        private val actionError = MutableStateFlow(false)
        private val deleted = MutableStateFlow(false)

        private val detail =
            combine(cardId, retryTick) { id, _ -> id }
                .flatMapLatest { id ->
                    if (id == null) {
                        kotlinx.coroutines.flow.flowOf(Result(detail = null, failed = false))
                    } else {
                        kotlinx.coroutines.flow
                            .flow { emit(Result(repository.find(id), failed = false)) }
                            .catch { emit(Result(detail = null, failed = true)) }
                    }
                }

        val uiState: StateFlow<CardDetailUiState> =
            combine(detail, actionError, deleted) { result, failedAction, isDeleted ->
                CardDetailUiState(
                    loading = false,
                    error = result.failed,
                    detail = result.detail,
                    deleted = isDeleted,
                    actionError = failedAction,
                    today = today,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CardDetailUiState(today = today),
            )

        fun load(id: Long) {
            if (cardId.value == null) {
                cardId.value = id
            } else {
                // Al volver del formulario de edición el composable se recompone
                // y hay que refrescar la ficha.
                retryTick.value += 1
            }
        }

        fun retry() {
            actionError.value = false
            retryTick.value += 1
        }

        fun addStatement(
            cutDate: LocalDate,
            dueDate: LocalDate?,
            closingText: String,
            minimumText: String,
            rateText: String,
            note: String,
        ) {
            val id = cardId.value ?: return
            val closing = Money.parseOrNull(closingText)
            if (closing == null || closing.value.signum() < 0 || cutDate > today) {
                actionError.value = true
                return
            }
            if (dueDate != null && dueDate < cutDate) {
                actionError.value = true
                return
            }
            val rate = rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            if (uiState.value.detail
                    ?.card
                    ?.currency == CurrencyCode.VES &&
                rate == null
            ) {
                actionError.value = true
                return
            }
            action {
                repository.addStatement(
                    id,
                    StatementDraft(
                        cutDate = cutDate,
                        dueDate = dueDate,
                        closingBalance = closing,
                        minimumPayment = Money.parseOrNull(minimumText),
                        exchangeRate = rate,
                        note = note.trim().takeIf { it.isNotBlank() },
                    ),
                )
            }
        }

        fun deleteStatement(statementId: Long) {
            val id = cardId.value ?: return
            action { repository.deleteStatement(id, statementId) }
        }

        fun addPayment(
            amountText: String,
            paidAt: LocalDate,
            statementId: Long?,
            rateText: String,
            note: String,
        ) {
            val id = cardId.value ?: return
            val amount = Money.parseOrNull(amountText)
            if (amount == null || amount.value.signum() <= 0 || paidAt > today) {
                actionError.value = true
                return
            }
            val rate = rateText.takeIf { it.isNotBlank() }?.let(Rate::parseOrNull)
            if (uiState.value.detail
                    ?.card
                    ?.currency == CurrencyCode.VES &&
                rate == null
            ) {
                actionError.value = true
                return
            }
            action {
                repository.addPayment(
                    id,
                    CardPaymentDraft(
                        amount = amount,
                        paidAt = paidAt,
                        statementId = statementId,
                        exchangeRate = rate,
                        note = note.trim().takeIf { it.isNotBlank() },
                    ),
                )
            }
        }

        fun deletePayment(paymentId: Long) {
            val id = cardId.value ?: return
            action { repository.deletePayment(id, paymentId) }
        }

        fun deleteCard() {
            val id = cardId.value ?: return
            viewModelScope.launch {
                val result = runCatching { repository.delete(id) }
                if (result.isSuccess) deleted.value = true else actionError.value = true
            }
        }

        private fun action(block: suspend () -> Unit) {
            viewModelScope.launch {
                val result = runCatching { block() }
                actionError.value = result.isFailure
                if (result.isSuccess) retryTick.value += 1
            }
        }

        private data class Result(
            val detail: CreditCardDetail?,
            val failed: Boolean,
        )
    }
