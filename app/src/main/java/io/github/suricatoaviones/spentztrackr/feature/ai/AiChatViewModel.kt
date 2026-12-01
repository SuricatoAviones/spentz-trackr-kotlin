package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.data.local.AiExpenseHandoff
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AiChatMessage
import io.github.suricatoaviones.spentztrackr.domain.model.AiException
import io.github.suricatoaviones.spentztrackr.domain.model.AiExpensePrefill
import io.github.suricatoaviones.spentztrackr.domain.model.AiExpenseProposal
import io.github.suricatoaviones.spentztrackr.domain.model.AiRole
import io.github.suricatoaviones.spentztrackr.domain.model.AiSetting
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.repository.AiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiChatUiState(
    val loading: Boolean = true,
    val localMode: Boolean = false,
    val setting: AiSetting? = null,
    val messages: List<AiChatMessage> = emptyList(),
    val proposals: List<AiExpenseProposal> = emptyList(),
    val input: String = "",
    val sending: Boolean = false,
    val error: AiException? = null,
    val navigateToExpense: Boolean = false,
)

@HiltViewModel
class AiChatViewModel
    @Inject
    constructor(
        private val ai: AiRepository,
        private val settings: SettingsStore,
        private val handoff: AiExpenseHandoff,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AiChatUiState())
        val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

        fun load() {
            viewModelScope.launch {
                val mode = runCatching { settings.snapshot().mode }.getOrNull()
                if (mode != AppMode.REMOTE) {
                    _uiState.update { it.copy(loading = false, localMode = true) }
                    return@launch
                }
                runCatching { ai.settings() }
                    .onSuccess { catalog ->
                        _uiState.update {
                            it.copy(loading = false, setting = catalog.setting, localMode = false, error = null)
                        }
                    }.onFailure { throwable ->
                        _uiState.update {
                            it.copy(
                                loading = false,
                                localMode = false,
                                error = throwable as? AiException ?: AiException(null, throwable.message),
                            )
                        }
                    }
            }
        }

        fun retryLoad() {
            _uiState.update { it.copy(loading = true, error = null) }
            load()
        }

        fun onInput(value: String) {
            _uiState.update { it.copy(input = value.take(MAX_MESSAGE)) }
        }

        fun send(prompt: String? = null) {
            val state = _uiState.value
            if (state.sending || state.setting?.ready != true) return
            val content = (prompt ?: state.input).trim().take(MAX_MESSAGE)
            if (content.isBlank()) return

            val userMessage = AiChatMessage(AiRole.USER, content)
            val history = (state.messages + userMessage).takeLast(MAX_HISTORY)
            _uiState.update {
                it.copy(
                    messages = history,
                    input = "",
                    sending = true,
                    error = null,
                )
            }

            viewModelScope.launch {
                runCatching { ai.chat(history) }
                    .onSuccess { reply ->
                        _uiState.update { current ->
                            current.copy(
                                sending = false,
                                messages =
                                    if (reply.reply.isBlank()) {
                                        current.messages
                                    } else {
                                        current.messages + AiChatMessage(AiRole.ASSISTANT, reply.reply)
                                    },
                                proposals = current.proposals + reply.proposals,
                            )
                        }
                    }.onFailure { throwable ->
                        _uiState.update {
                            it.copy(
                                sending = false,
                                error = throwable as? AiException ?: AiException(null, throwable.message),
                            )
                        }
                    }
            }
        }

        fun dismissError() {
            _uiState.update { it.copy(error = null) }
        }

        fun dismissProposal(proposal: AiExpenseProposal) {
            _uiState.update { it.copy(proposals = it.proposals - proposal) }
        }

        /** Deja el borrador en el puente y pide navegar al formulario de gasto. */
        fun reviewProposal(proposal: AiExpenseProposal) {
            handoff.offer(
                AiExpensePrefill(
                    description = proposal.description,
                    amount = proposal.amount,
                    currency = proposal.currency,
                    spentAt = proposal.spentAt,
                    categoryId = proposal.categoryId,
                    paymentSourceId = proposal.paymentSourceId,
                    paymentMethod = proposal.paymentMethod,
                    exchangeRate = null,
                    note = proposal.note,
                ),
            )
            _uiState.update {
                it.copy(proposals = it.proposals - proposal, navigateToExpense = true)
            }
        }

        fun consumeNavigation() {
            _uiState.update { it.copy(navigateToExpense = false) }
        }

        private companion object {
            const val MAX_MESSAGE = 4_000
            const val MAX_HISTORY = 30
        }
    }
