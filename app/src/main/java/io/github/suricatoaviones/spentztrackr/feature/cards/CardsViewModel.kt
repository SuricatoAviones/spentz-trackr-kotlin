package io.github.suricatoaviones.spentztrackr.feature.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardWithSummary
import io.github.suricatoaviones.spentztrackr.domain.repository.CreditCardRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class CardsUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val cards: List<CreditCardWithSummary> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CardsViewModel
    @Inject
    constructor(
        repository: CreditCardRepository,
    ) : ViewModel() {
        private val retryTick = MutableStateFlow(0)
        private var entered = false

        val uiState: StateFlow<CardsUiState> =
            retryTick
                .flatMapLatest {
                    repository
                        .observeAll()
                        .map { CardsUiState(loading = false, error = false, cards = it) }
                        .catch { emit(CardsUiState(loading = false, error = true)) }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = CardsUiState(),
                )

        fun retry() {
            retryTick.value += 1
        }

        /** Refresca al volver a la pantalla (el modo remoto no observa Room). */
        fun onScreenEntered() {
            if (entered) retryTick.value += 1 else entered = true
        }

        private data class Result(
            val cards: List<CreditCardWithSummary>,
            val failed: Boolean,
        )
    }
