package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
import javax.inject.Inject

data class SavingsUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val actionError: Boolean = false,
    val goals: List<SavingsGoal> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SavingsViewModel
    @Inject
    constructor(
        private val repository: SavingsGoalRepository,
    ) : ViewModel() {
        private val retryTick = MutableStateFlow(0)
        private val actionError = MutableStateFlow(false)

        private val goals =
            retryTick.flatMapLatest {
                repository
                    .observeAll()
                    .map { Result(rows = it, failed = false) }
                    .catch { emit(Result(rows = emptyList(), failed = true)) }
            }

        val uiState: StateFlow<SavingsUiState> =
            combine(goals, actionError) { result, failedAction ->
                SavingsUiState(
                    loading = false,
                    error = result.failed,
                    actionError = failedAction,
                    goals = result.rows,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = SavingsUiState(),
            )

        fun retry() {
            actionError.value = false
            retryTick.value += 1
        }

        fun delete(id: Long) {
            viewModelScope.launch {
                val result = runCatching { repository.delete(id) }
                actionError.value = result.isFailure
                if (result.isSuccess) retryTick.value += 1
            }
        }

        private data class Result(
            val rows: List<SavingsGoal>,
            val failed: Boolean,
        )
    }
