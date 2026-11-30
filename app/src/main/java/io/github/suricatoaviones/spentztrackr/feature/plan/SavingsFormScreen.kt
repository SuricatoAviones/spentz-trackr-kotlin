package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsFormScreen(
    editingId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SavingsFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(editingId) { viewModel.load(editingId) }
    LaunchedEffect(uiState.saved) { if (uiState.saved) onSaved() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (uiState.isEditing) R.string.savings_edit else R.string.savings_new))
                },
            )
        },
    ) { padding ->
        if (uiState.loading) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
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
                label = { Text(stringResource(R.string.savings_name)) },
                supportingText = { if (uiState.nameError) Text(stringResource(R.string.plan_required)) },
                isError = uiState.nameError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PlanAmountField(
                value = uiState.targetText,
                labelRes = R.string.savings_target_amount,
                error = uiState.targetError,
                errorTextRes = R.string.expense_form_amount_invalid,
                onValue = viewModel::onTargetChange,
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
            uiState.previewUsd?.let {
                Text(
                    text = stringResource(R.string.savings_preview_value, it),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            PlanDateField(
                label = stringResource(R.string.savings_deadline),
                date = uiState.deadline,
                onDate = viewModel::onDeadlineChange,
                onClear = { viewModel.onDeadlineChange(null) },
            )
            if (uiState.deadlineError) {
                Text(stringResource(R.string.savings_deadline_invalid), color = MaterialTheme.colorScheme.error)
            }
            PlanIconColorRow(uiState.icon, uiState.color, viewModel::onIconChange, viewModel::onColorChange)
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
                    Text(stringResource(if (uiState.isEditing) R.string.savings_update else R.string.savings_save))
                }
            }
            if (uiState.saveError) {
                Text(stringResource(R.string.plan_save_error), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
