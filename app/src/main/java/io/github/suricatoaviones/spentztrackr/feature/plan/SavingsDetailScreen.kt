package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import io.github.suricatoaviones.spentztrackr.core.util.DateText
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsContribution
import io.github.suricatoaviones.spentztrackr.domain.model.SavingsGoal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsDetailScreen(
    goalId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SavingsDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(goalId) { viewModel.load(goalId) }
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onBack() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.savings_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    uiState.goal?.let { goal ->
                        IconButton(onClick = { onEdit(goal.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.expense_detail_edit))
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.savings_delete))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState.goal != null) {
                FloatingActionButton(onClick = { showAdd = true }) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.savings_add_contribution))
                }
            }
        },
    ) { padding ->
        when {
            uiState.loading ->
                Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

            uiState.error || uiState.goal == null ->
                Column(
                    modifier = Modifier.padding(padding).fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(stringResource(R.string.savings_error))
                    TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.action_retry)) }
                }

            else -> {
                val goal = uiState.goal ?: return@Scaffold
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (uiState.actionError) {
                        item { Text(stringResource(R.string.plan_action_error), color = MaterialTheme.colorScheme.error) }
                    }
                    item { GoalProgressCard(goal) }
                    item {
                        Text(
                            text = stringResource(R.string.savings_contributions),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    if (goal.contributions.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.savings_no_contributions),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(goal.contributions, key = { it.id }) { contribution ->
                            ContributionRow(contribution, onDelete = { viewModel.deleteContribution(contribution.id) })
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddContributionDialog(
            today = uiState.today,
            onDismiss = { showAdd = false },
            onAdd = { amount, currency, rate, date, note ->
                viewModel.addContribution(amount, currency, rate, date, note)
                showAdd = false
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.savings_delete_title)) },
            text = { Text(stringResource(R.string.savings_delete_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteGoal()
                    },
                ) { Text(stringResource(R.string.savings_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun GoalProgressCard(goal: SavingsGoal) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .background(
                                io.github.suricatoaviones.spentztrackr.feature.catalog.CatalogIcons
                                    .colorFor(goal.color),
                                CircleShape,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector =
                            io.github.suricatoaviones.spentztrackr.feature.catalog.CatalogIcons
                                .vectorFor(goal.icon),
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(goal.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    goal.deadline?.let {
                        Text(
                            text = stringResource(R.string.savings_deadline_short, DateText.formatShort(it)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (goal.achieved) {
                    Text(stringResource(R.string.savings_achieved), color = MaterialTheme.colorScheme.primary)
                }
            }
            LinearProgressIndicator(
                progress = { goal.percent / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = if (goal.achieved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            )
            Text(
                text =
                    stringResource(
                        R.string.savings_saved_of,
                        MoneyFormat.withCurrency(goal.savedUsd, CurrencyCode.USD),
                        MoneyFormat.withCurrency(goal.targetUsdAmount, CurrencyCode.USD),
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.savings_percent, goal.percent),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            goal.note?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ContributionRow(
    contribution: SavingsContribution,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = MoneyFormat.withCurrency(contribution.amount, contribution.currency),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text =
                        DateText.formatShort(contribution.contributedAt) + " · " +
                            MoneyFormat.withCurrency(contribution.usdAmount, CurrencyCode.USD),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                contribution.note?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.savings_delete_contribution))
            }
        }
    }
}

@Composable
private fun AddContributionDialog(
    today: kotlinx.datetime.LocalDate,
    onDismiss: () -> Unit,
    onAdd: (String, CurrencyCode, String, kotlinx.datetime.LocalDate, String) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(CurrencyCode.USD) }
    var rate by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.savings_add_contribution)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { value -> amount = value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.') },
                    label = { Text(stringResource(R.string.savings_contribution_amount)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                PlanCurrencySelector(currency, { selected ->
                    currency = selected
                    if (selected != CurrencyCode.VES) rate = ""
                })
                if (currency == CurrencyCode.VES) {
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { value -> rate = value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.') },
                        label = { Text(stringResource(R.string.expense_form_rate)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                PlanDateField(
                    label = stringResource(R.string.savings_contribution_date),
                    date = date,
                    onDate = { date = it },
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.expense_form_note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(amount, currency, rate, date, note) }) {
                Text(stringResource(R.string.savings_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
