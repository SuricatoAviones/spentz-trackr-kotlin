package io.github.suricatoaviones.spentztrackr.feature.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.domain.model.CardBrand
import io.github.suricatoaviones.spentztrackr.feature.plan.PlanCurrencySelector
import io.github.suricatoaviones.spentztrackr.feature.plan.PlanIconColorRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardFormScreen(
    editingId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CardFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(editingId) { viewModel.load(editingId) }
    LaunchedEffect(uiState.saved) { if (uiState.saved) onSaved() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (uiState.isEditing) R.string.cards_edit else R.string.cards_new)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = uiState.bank,
                onValueChange = viewModel::onBank,
                label = { Text(stringResource(R.string.cards_bank)) },
                isError = uiState.bankError,
                supportingText = { if (uiState.bankError) Text(stringResource(R.string.plan_required)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onName,
                label = { Text(stringResource(R.string.cards_name)) },
                isError = uiState.nameError,
                supportingText = { if (uiState.nameError) Text(stringResource(R.string.plan_required)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.lastFour,
                    onValueChange = viewModel::onLastFour,
                    label = { Text(stringResource(R.string.cards_last_four)) },
                    isError = uiState.lastFourError,
                    supportingText = { if (uiState.lastFourError) Text(stringResource(R.string.cards_last_four_error)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = uiState.limitText,
                    onValueChange = viewModel::onLimit,
                    label = { Text(stringResource(R.string.cards_limit)) },
                    isError = uiState.limitError,
                    supportingText = { if (uiState.limitError) Text(stringResource(R.string.expense_form_amount_invalid)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(stringResource(R.string.cards_brand), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardBrand.entries.forEach { brand ->
                    FilterChip(
                        selected = uiState.brand == brand,
                        onClick = { viewModel.onBrand(brand) },
                        label = { Text(brandLabel(brand)) },
                    )
                }
            }
            PlanCurrencySelector(uiState.currency, viewModel::onCurrency)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.cutDayText,
                    onValueChange = viewModel::onCutDay,
                    label = { Text(stringResource(R.string.cards_cut_day)) },
                    isError = uiState.cutDayError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = uiState.dueDayText,
                    onValueChange = viewModel::onDueDay,
                    label = { Text(stringResource(R.string.cards_due_day)) },
                    isError = uiState.dueDayError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.interestText,
                    onValueChange = viewModel::onInterest,
                    label = { Text(stringResource(R.string.cards_interest)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = uiState.minimumRateText,
                    onValueChange = viewModel::onMinimumRate,
                    label = { Text(stringResource(R.string.cards_minimum_rate)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            PlanIconColorRow(uiState.icon, uiState.color, viewModel::onIcon, viewModel::onColor)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.recurring_active_label), modifier = Modifier.weight(1f))
                Switch(checked = uiState.active, onCheckedChange = viewModel::onActive)
            }
            OutlinedTextField(
                value = uiState.note,
                onValueChange = viewModel::onNote,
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
                    Text(stringResource(if (uiState.isEditing) R.string.cards_update else R.string.cards_save))
                }
            }
            if (uiState.saveError) {
                Text(stringResource(R.string.plan_save_error), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun brandLabel(brand: CardBrand): String =
    when (brand) {
        CardBrand.VISA -> "Visa"
        CardBrand.MASTERCARD -> "Mastercard"
        CardBrand.AMEX -> "Amex"
        CardBrand.OTHER -> stringResource(R.string.cards_brand_other)
    }
