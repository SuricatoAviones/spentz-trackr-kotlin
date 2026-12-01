package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.util.DateText
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.AiRowType
import io.github.suricatoaviones.spentztrackr.domain.model.PaymentSource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiImportScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiImportViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            viewModel.onFilesPicked(uris)
        }

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ai_import_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.ai_open_settings))
                    }
                },
            )
        },
    ) { padding ->
        when {
            uiState.loading ->
                Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

            uiState.localMode ->
                AiLocalUnavailable(modifier = Modifier.padding(padding).padding(16.dp))

            uiState.setting?.ready != true ->
                Column(
                    modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AiSetupCard(setting = uiState.setting, onOpenSettings = onOpenSettings)
                    uiState.error?.let { error ->
                        AiErrorCard(error = error, onDismiss = viewModel::dismissError, onSettings = onOpenSettings)
                    }
                }

            else ->
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.ai_import_intro),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    uiState.result?.let { result ->
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.ai_import_done_title),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text =
                                            stringResource(
                                                R.string.ai_import_done,
                                                result.expenses,
                                                result.incomes,
                                            ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    OutlinedButton(onClick = viewModel::reset) {
                                        Text(stringResource(R.string.ai_import_again))
                                    }
                                }
                            }
                        }
                    }

                    uiState.error?.let { error ->
                        item {
                            AiErrorCard(error = error, onDismiss = viewModel::dismissError, onSettings = onOpenSettings)
                        }
                    }

                    if (uiState.scan == null && uiState.result == null) {
                        item {
                            Button(
                                onClick = { picker.launch(arrayOf("image/*", "application/pdf")) },
                                enabled = !uiState.scanning,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (uiState.scanning) {
                                    CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                                    Text(
                                        text = stringResource(R.string.ai_import_pick),
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }
                            }
                        }
                        item {
                            Text(
                                text = stringResource(R.string.ai_import_privacy),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    uiState.scan?.let { scan ->
                        scan.warnings.forEach { warning ->
                            item {
                                Text(
                                    text = "• ${aiWarningText(warning)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }

                        if (uiState.sources.isNotEmpty()) {
                            item {
                                SourceDropdown(
                                    sources = uiState.sources,
                                    selectedId = uiState.sourceId,
                                    onSelect = viewModel::setSource,
                                    isRequired = uiState.needsSource,
                                )
                            }
                        }

                        items(uiState.rows, key = { it.row.key }) { item ->
                            ImportRowCard(
                                item = item,
                                categories = viewModel.categoriesFor(item.row.type),
                                onToggle = { viewModel.toggleRow(item.row.key) },
                                onCategory = { id -> viewModel.setCategory(item.row.key, id) },
                            )
                        }

                        item {
                            OutlinedButton(
                                onClick = viewModel::reset,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.ai_import_again))
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (uiState.selectedRows.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.ai_import_none_selected),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (uiState.categoryMissing) {
                                    Text(
                                        text = stringResource(R.string.ai_import_category_required),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                if (uiState.needsSource && uiState.sourceId == null) {
                                    Text(
                                        text = stringResource(R.string.ai_import_source_required),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                Button(
                                    onClick = viewModel::import,
                                    enabled = uiState.canImport,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (uiState.importing) {
                                        CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text(
                                            stringResource(
                                                R.string.ai_import_action,
                                                uiState.selectedRows.size,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceDropdown(
    sources: List<PaymentSource>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    isRequired: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = sources.firstOrNull { it.id == selectedId }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = {
                Text(
                    stringResource(
                        if (isRequired) R.string.ai_import_source_required_label else R.string.ai_import_source_label,
                    ),
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            sources.forEach { source ->
                DropdownMenuItem(
                    text = { Text(source.name) },
                    onClick = {
                        onSelect(source.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportRowCard(
    item: AiImportRowUi,
    categories: List<io.github.suricatoaviones.spentztrackr.domain.model.Category>,
    onToggle: () -> Unit,
    onCategory: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val row = item.row
    val selectedCategory = categories.firstOrNull { it.id == item.categoryId }
    val selectable = row.date != null && row.currency != null

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.selected,
                    onCheckedChange = { onToggle() },
                    enabled = selectable,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.description,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text =
                            listOfNotNull(
                                stringResource(
                                    if (row.type == AiRowType.EXPENSE) {
                                        R.string.ai_import_type_expense
                                    } else {
                                        R.string.ai_import_type_income
                                    },
                                ),
                                row.date?.let { DateText.formatShort(it) },
                                row.duplicateOf?.let { stringResource(R.string.ai_import_duplicate) },
                            ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text =
                        if (row.currency != null) {
                            MoneyFormat.withCurrency(row.amount, row.currency)
                        } else {
                            row.amount.toCanonicalString()
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = selectedCategory?.name.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.ai_import_category)) },
                    placeholder = { Text(stringResource(R.string.ai_import_category_none)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name) },
                            onClick = {
                                onCategory(category.id)
                                expanded = false
                            },
                        )
                    }
                }
            }

            row.warnings.forEach { warning ->
                Text(
                    text = "• ${aiWarningText(warning)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            if (!selectable) {
                Text(
                    text = stringResource(R.string.ai_import_row_incomplete),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
