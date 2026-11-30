package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringFormScreen(
    editingId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecurringFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(editingId) { viewModel.load(editingId) }
    LaunchedEffect(uiState.saved) { if (uiState.saved) onSaved() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (uiState.isEditing) R.string.recurring_edit else R.string.recurring_new))
                },
            )
        },
    ) { padding ->
        if (uiState.loading) {
            androidx.compose.foundation.layout.Box(
                Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.recurring_name)) },
                supportingText = { if (uiState.nameError) Text(stringResource(R.string.plan_required)) },
                isError = uiState.nameError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PlanAmountField(
                value = uiState.amountText,
                labelRes = R.string.recurring_amount,
                error = uiState.amountError,
                errorTextRes = R.string.expense_form_amount_invalid,
                onValue = viewModel::onAmountChange,
            )
            PlanCurrencySelector(uiState.currency, viewModel::onCurrencyChange)
            if (uiState.currency == CurrencyCode.VES) {
                OutlinedTextField(
                    value = uiState.rateText,
                    onValueChange = viewModel::onRateChange,
                    label = { Text(stringResource(R.string.expense_form_rate)) },
                    isError = uiState.rateError,
                    supportingText = { if (uiState.rateError) Text(stringResource(R.string.expense_form_rate_invalid)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            FrozenPlanPreview(uiState.previewUsd)
            FrequencyChips(uiState.frequency, viewModel::onFrequencyChange)
            PlanDateField(
                label = stringResource(R.string.recurring_next_due_label),
                date = uiState.nextDueDate,
                onDate = viewModel::onDateChange,
            )
            OptionalCategoryDropdown(uiState, viewModel)
            PlanIconColorRow(uiState.icon, uiState.color, viewModel::onIconChange, viewModel::onColorChange)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.recurring_active_label),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = uiState.active, onCheckedChange = viewModel::onActiveChange)
            }
            OutlinedTextField(
                value = uiState.note,
                onValueChange = viewModel::onNoteChange,
                label = { Text(stringResource(R.string.expense_form_note)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = viewModel::save,
                enabled = !uiState.saving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (uiState.saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(if (uiState.isEditing) R.string.recurring_update else R.string.recurring_save))
                }
            }
            if (uiState.saveError) {
                Text(stringResource(R.string.plan_save_error), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun FrozenPlanPreview(preview: String?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.recurring_preview_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    preview?.let { stringResource(R.string.recurring_preview_value, it) }
                        ?: stringResource(R.string.expense_form_preview_pending),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionalCategoryDropdown(
    uiState: RecurringFormUiState,
    viewModel: RecurringFormViewModel,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = uiState.categories.firstOrNull { it.id == uiState.categoryId }
    Column {
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = selected?.name.orEmpty(),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.recurring_category)) },
                placeholder = { Text(stringResource(R.string.recurring_category_none)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.recurring_category_none)) },
                    onClick = {
                        viewModel.onCategoryChange(null)
                        expanded = false
                    },
                )
                uiState.categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.name) },
                        onClick = {
                            viewModel.onCategoryChange(category.id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
