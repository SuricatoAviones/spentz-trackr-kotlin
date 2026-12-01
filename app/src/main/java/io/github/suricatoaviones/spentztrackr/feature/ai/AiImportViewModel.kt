package io.github.suricatoaviones.spentztrackr.feature.ai

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.suricatoaviones.spentztrackr.data.local.AiFileStager
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AiException
import io.github.suricatoaviones.spentztrackr.domain.model.AiImportRequest
import io.github.suricatoaviones.spentztrackr.domain.model.AiImportResult
import io.github.suricatoaviones.spentztrackr.domain.model.AiImportRow
import io.github.suricatoaviones.spentztrackr.domain.model.AiRowType
import io.github.suricatoaviones.spentztrackr.domain.model.AiSetting
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementRow
import io.github.suricatoaviones.spentztrackr.domain.model.AiStatementScan
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.Category
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource
import io.github.suricatoaviones.spentztrackr.domain.repository.AiRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.CategoryRepository
import io.github.suricatoaviones.spentztrackr.domain.repository.PaymentSourceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiImportRowUi(
    val row: AiStatementRow,
    val selected: Boolean,
    val categoryId: Long?,
)

data class AiImportUiState(
    val loading: Boolean = true,
    val localMode: Boolean = false,
    val setting: AiSetting? = null,
    val categories: List<Category> = emptyList(),
    val sources: List<PaymentSource> = emptyList(),
    val sourceId: Long? = null,
    val scan: AiStatementScan? = null,
    val rows: List<AiImportRowUi> = emptyList(),
    val scanning: Boolean = false,
    val importing: Boolean = false,
    val result: AiImportResult? = null,
    val error: AiException? = null,
) {
    val selectedRows: List<AiImportRowUi> get() = rows.filter { it.selected }
    val needsSource: Boolean get() = selectedRows.any { it.row.type == AiRowType.EXPENSE }
    val categoryMissing: Boolean get() = selectedRows.any { it.categoryId == null }
    val canImport: Boolean
        get() =
            !importing &&
                selectedRows.isNotEmpty() &&
                !categoryMissing &&
                (!needsSource || sourceId != null)
}

@HiltViewModel
class AiImportViewModel
    @Inject
    constructor(
        private val ai: AiRepository,
        private val categoriesRepo: CategoryRepository,
        private val sourcesRepo: PaymentSourceRepository,
        private val settings: SettingsStore,
        private val files: AiFileStager,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AiImportUiState())
        val uiState: StateFlow<AiImportUiState> = _uiState.asStateFlow()

        fun load() {
            viewModelScope.launch {
                val mode = runCatching { settings.snapshot().mode }.getOrNull()
                if (mode != AppMode.REMOTE) {
                    _uiState.update { it.copy(loading = false, localMode = true) }
                    return@launch
                }
                try {
                    val categories = categoriesRepo.observe().first()
                    val sources = sourcesRepo.observe().first()
                    val catalog = ai.settings()
                    _uiState.update {
                        it.copy(
                            loading = false,
                            categories = categories,
                            sources = sources,
                            setting = catalog.setting,
                            error = null,
                        )
                    }
                } catch (throwable: Throwable) {
                    _uiState.update {
                        it.copy(loading = false, error = throwable.asAiException())
                    }
                }
            }
        }

        fun retry() {
            _uiState.update { it.copy(loading = true, error = null) }
            load()
        }

        fun onFilesPicked(uris: List<Uri>) {
            if (uris.isEmpty()) return
            if (uris.size > MAX_FILES) {
                _uiState.update { it.copy(error = AiException("file", "max_files")) }
                return
            }
            _uiState.update {
                it.copy(
                    scanning = true,
                    error = null,
                    result = null,
                    scan = null,
                    rows = emptyList(),
                )
            }
            viewModelScope.launch {
                val uploads = uris.mapNotNull { files.stage(it) }
                if (uploads.size != uris.size) {
                    files.cleanup(uploads)
                    _uiState.update {
                        it.copy(
                            scanning = false,
                            error = AiException("file", "upload_failed"),
                        )
                    }
                    return@launch
                }
                try {
                    val scan = ai.scanStatement(uploads)
                    _uiState.update {
                        it.copy(
                            scanning = false,
                            scan = scan,
                            sourceId = scan.paymentSourceId,
                            rows =
                                scan.rows.map { row ->
                                    AiImportRowUi(
                                        row = row,
                                        selected = row.selected && row.date != null && row.currency != null,
                                        categoryId = row.categoryId,
                                    )
                                },
                        )
                    }
                } catch (throwable: Throwable) {
                    _uiState.update {
                        it.copy(
                            scanning = false,
                            error = throwable.asAiException(),
                        )
                    }
                } finally {
                    files.cleanup(uploads)
                }
            }
        }

        fun toggleRow(key: Int) {
            _uiState.update { state ->
                state.copy(
                    rows =
                        state.rows.map { item ->
                            if (item.row.key != key || item.row.date == null || item.row.currency == null) {
                                item
                            } else {
                                item.copy(selected = !item.selected)
                            }
                        },
                )
            }
        }

        fun setCategory(
            key: Int,
            categoryId: Long?,
        ) {
            _uiState.update { state ->
                state.copy(
                    rows =
                        state.rows.map { item ->
                            if (item.row.key == key) item.copy(categoryId = categoryId) else item
                        },
                )
            }
        }

        fun setSource(sourceId: Long?) = _uiState.update { it.copy(sourceId = sourceId) }

        fun import() {
            val state = _uiState.value
            if (!state.canImport) return
            val rows =
                state.selectedRows.mapNotNull { item ->
                    val row = item.row
                    val date = row.date ?: return@mapNotNull null
                    val currency = row.currency ?: return@mapNotNull null
                    val categoryId = item.categoryId ?: return@mapNotNull null
                    AiImportRow(
                        type = row.type,
                        date = date,
                        description = row.description,
                        amount = row.amount,
                        currency = currency,
                        categoryId = categoryId,
                        paymentMethod = row.paymentMethod,
                        exchangeRate = row.exchangeRate,
                        rateProvider = row.rateProvider,
                        note = row.note,
                    )
                }
            if (rows.isEmpty()) return

            _uiState.update { it.copy(importing = true, error = null) }
            viewModelScope.launch {
                runCatching { ai.importStatement(AiImportRequest(state.sourceId, rows)) }
                    .onSuccess { result ->
                        _uiState.update {
                            it.copy(
                                importing = false,
                                result = result,
                                scan = null,
                                rows = emptyList(),
                            )
                        }
                    }.onFailure { throwable ->
                        _uiState.update {
                            it.copy(importing = false, error = throwable.asAiException())
                        }
                    }
            }
        }

        fun reset() {
            _uiState.update {
                it.copy(
                    scan = null,
                    rows = emptyList(),
                    result = null,
                    error = null,
                    sourceId = null,
                )
            }
        }

        fun dismissError() = _uiState.update { it.copy(error = null) }

        fun categoriesFor(type: AiRowType): List<Category> =
            _uiState.value.categories.filter { category ->
                category.type == if (type == AiRowType.EXPENSE) CategoryType.EXPENSE else CategoryType.INCOME
            }

        private companion object {
            const val MAX_FILES = 5
        }
    }
