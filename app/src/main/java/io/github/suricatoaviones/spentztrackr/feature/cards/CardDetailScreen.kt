package io.github.suricatoaviones.spentztrackr.feature.cards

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.util.DateText
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.CardCharge
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardDetail
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardPayment
import io.github.suricatoaviones.spentztrackr.domain.model.CreditCardStatement
import io.github.suricatoaviones.spentztrackr.feature.catalog.CatalogIcons
import io.github.suricatoaviones.spentztrackr.feature.plan.PlanDateField
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
    cardId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CardDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showStatement by remember { mutableStateOf(false) }
    var showPayment by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(cardId) { viewModel.load(cardId) }
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onBack() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cards_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    uiState.detail?.let {
                        IconButton(onClick = { onEdit(it.card.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.expense_detail_edit))
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cards_delete))
                        }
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

            uiState.error || uiState.detail == null ->
                Column(
                    modifier = Modifier.padding(padding).fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(stringResource(R.string.cards_error))
                    TextButton(onClick = viewModel::retry) { Text(stringResource(R.string.action_retry)) }
                }

            else -> {
                val detail = uiState.detail ?: return@Scaffold
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (uiState.actionError) {
                        item { Text(stringResource(R.string.plan_action_error), color = MaterialTheme.colorScheme.error) }
                    }
                    item { SummaryCard(detail) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showStatement = true }, modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.cards_add_statement))
                            }
                            OutlinedButton(onClick = { showPayment = true }, modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.cards_add_payment))
                            }
                        }
                    }
                    if (detail.recentCharges.isNotEmpty()) {
                        item { Text(stringResource(R.string.cards_recent_charges), style = MaterialTheme.typography.titleMedium) }
                        items(detail.recentCharges, key = { "charge-${it.id}" }) { charge ->
                            ChargeRow(charge)
                        }
                    }
                    if (detail.card.statements.isNotEmpty()) {
                        item { Text(stringResource(R.string.cards_statements), style = MaterialTheme.typography.titleMedium) }
                        items(detail.card.statements, key = { "statement-${it.id}" }) { statement ->
                            StatementRow(statement, onDelete = { viewModel.deleteStatement(statement.id) })
                        }
                    }
                    if (detail.card.payments.isNotEmpty()) {
                        item { Text(stringResource(R.string.cards_payments), style = MaterialTheme.typography.titleMedium) }
                        items(detail.card.payments, key = { "payment-${it.id}" }) { payment ->
                            PaymentRow(payment, onDelete = { viewModel.deletePayment(payment.id) })
                        }
                    }
                    item {
                        Text(
                            text =
                                stringResource(
                                    R.string.cards_usd_projected,
                                    MoneyFormat.withCurrency(detail.summary.usdProjectedUsed, CurrencyCode.USD),
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showStatement) {
        AddStatementDialog(
            today = uiState.today,
            isVes = uiState.detail?.card?.currency == CurrencyCode.VES,
            onDismiss = { showStatement = false },
            onAdd = { cut, closing, minimum, rate, note ->
                viewModel.addStatement(cut, null, closing, minimum, rate, note)
                showStatement = false
            },
        )
    }

    if (showPayment) {
        AddPaymentDialog(
            today = uiState.today,
            isVes = uiState.detail?.card?.currency == CurrencyCode.VES,
            statements =
                uiState.detail
                    ?.card
                    ?.statements
                    .orEmpty(),
            onDismiss = { showPayment = false },
            onAdd = { amount, date, statementId, rate, note ->
                viewModel.addPayment(amount, date, statementId, rate, note)
                showPayment = false
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.cards_delete_title)) },
            text = { Text(stringResource(R.string.cards_delete_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteCard()
                    },
                ) { Text(stringResource(R.string.cards_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun SummaryCard(detail: CreditCardDetail) {
    val card = detail.card
    val summary = detail.summary
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).background(CatalogIcons.colorFor(card.color), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CatalogIcons.vectorFor(card.icon),
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("${card.bank} · ${card.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = listOfNotNull(card.lastFour?.let { "•••• $it" }, card.brand.value.uppercase()).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (summary.balance.isEstimate) {
                    Text(stringResource(R.string.cards_estimated), color = MaterialTheme.colorScheme.tertiary)
                }
            }
            LinearProgressIndicator(
                progress = { summary.balance.usagePercent / 100f },
                modifier = Modifier.fillMaxWidth(),
                color =
                    if (summary.balance.usagePercent >= 80) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
            )
            Text(
                text =
                    stringResource(
                        R.string.cards_used_of_limit,
                        MoneyFormat.withCurrency(summary.balance.projectedUsed, card.currency),
                        MoneyFormat.withCurrency(card.creditLimit, card.currency),
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    stringResource(
                        R.string.cards_breakdown,
                        summary.balance.closing?.let { MoneyFormat.withCurrency(it, card.currency) } ?: "—",
                        MoneyFormat.withCurrency(summary.balance.chargesSinceCut, card.currency),
                        MoneyFormat.withCurrency(summary.balance.paymentsSinceCut, card.currency),
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    stringResource(
                        R.string.cards_cycle_dates,
                        DateText.formatShort(summary.cycle.lastCutDate),
                        DateText.formatShort(summary.cycle.nextCutDate),
                        DateText.formatShort(summary.cycle.nextDueDate),
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (summary.balance.foreignMovements > 0) {
                Text(
                    text = stringResource(R.string.cards_foreign_warning, summary.balance.foreignMovements),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun ChargeRow(charge: CardCharge) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(charge.description, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${DateText.formatShort(charge.spentAt)} · ${charge.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                MoneyFormat.withCurrency(charge.amount + (charge.commission ?: Money.ZERO), charge.currency),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun StatementRow(
    statement: CreditCardStatement,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(
                        R.string.cards_statement_line,
                        DateText.formatShort(statement.cutDate),
                        MoneyFormat.withCurrency(statement.closingBalance, statement.currency),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text =
                        stringResource(
                            if (statement.paidAt != null) R.string.cards_statement_paid else R.string.cards_statement_due,
                            DateText.formatShort(statement.dueDate),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statement.paidAt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cards_delete_statement))
            }
        }
    }
}

@Composable
private fun PaymentRow(
    payment: CreditCardPayment,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    MoneyFormat.withCurrency(payment.amount, payment.currency),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    DateText.formatShort(payment.paidAt) + (payment.note?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.cards_delete_payment))
            }
        }
    }
}

@Composable
private fun AddStatementDialog(
    today: LocalDate,
    isVes: Boolean,
    onDismiss: () -> Unit,
    onAdd: (LocalDate, String, String, String, String) -> Unit,
) {
    var cutDate by remember { mutableStateOf(today) }
    var closing by remember { mutableStateOf("") }
    var minimum by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cards_add_statement)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanDateField(
                    label = stringResource(R.string.cards_statement_cut),
                    date = cutDate,
                    onDate = { cutDate = it },
                )
                OutlinedTextField(
                    value = closing,
                    onValueChange = { closing = numeric(it) },
                    label = { Text(stringResource(R.string.cards_statement_closing)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = minimum,
                    onValueChange = { minimum = numeric(it) },
                    label = { Text(stringResource(R.string.cards_statement_minimum)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isVes) {
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = numeric(it) },
                        label = { Text(stringResource(R.string.expense_form_rate)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.expense_form_note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(cutDate, closing, minimum, rate, note) }) {
                Text(stringResource(R.string.cards_save_statement))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPaymentDialog(
    today: LocalDate,
    isVes: Boolean,
    statements: List<CreditCardStatement>,
    onDismiss: () -> Unit,
    onAdd: (String, LocalDate, Long?, String, String) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var statementId by remember { mutableStateOf<Long?>(null) }
    var rate by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val selected = statements.firstOrNull { it.id == statementId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cards_add_payment)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = numeric(it) },
                    label = { Text(stringResource(R.string.cards_payment_amount)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                PlanDateField(
                    label = stringResource(R.string.cards_payment_date),
                    date = date,
                    onDate = { date = it },
                )
                if (statements.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = selected?.let { DateText.formatShort(it.cutDate) }.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.cards_payment_statement)) },
                            placeholder = { Text(stringResource(R.string.cards_payment_statement_none)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.cards_payment_statement_none)) },
                                onClick = {
                                    statementId = null
                                    expanded = false
                                },
                            )
                            statements.forEach { statement ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${DateText.formatShort(
                                                statement.cutDate,
                                            )} · ${MoneyFormat.withCurrency(statement.closingBalance, statement.currency)}",
                                        )
                                    },
                                    onClick = {
                                        statementId = statement.id
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                if (isVes) {
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = numeric(it) },
                        label = { Text(stringResource(R.string.expense_form_rate)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.expense_form_note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(amount, date, statementId, rate, note) }) {
                Text(stringResource(R.string.cards_save_payment))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private fun numeric(value: String): String = value.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
