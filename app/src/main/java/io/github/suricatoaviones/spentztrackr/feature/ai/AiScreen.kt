package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.util.DateText
import io.github.suricatoaviones.spentztrackr.core.util.MoneyFormat
import io.github.suricatoaviones.spentztrackr.domain.model.AiChatMessage
import io.github.suricatoaviones.spentztrackr.domain.model.AiExpenseProposal
import io.github.suricatoaviones.spentztrackr.domain.model.AiRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStatement: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenExpenseForm: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiChatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(uiState.navigateToExpense) {
        if (uiState.navigateToExpense) {
            onOpenExpenseForm()
            viewModel.consumeNavigation()
        }
    }
    LaunchedEffect(uiState.messages.size, uiState.proposals.size) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }

    Scaffold(
        modifier = modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ai_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenStatement, enabled = uiState.setting?.ready == true) {
                        Icon(Icons.Filled.Analytics, stringResource(R.string.ai_open_statement))
                    }
                    IconButton(onClick = onOpenImport, enabled = uiState.setting?.ready == true) {
                        Icon(Icons.Filled.UploadFile, stringResource(R.string.ai_import_title))
                    }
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
                AiLocalUnavailable(
                    modifier = Modifier.padding(padding).padding(16.dp),
                )

            uiState.setting?.ready != true ->
                Column(
                    modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AiSetupCard(
                        setting = uiState.setting,
                        onOpenSettings = onOpenSettings,
                    )
                    uiState.error?.let { error ->
                        AiErrorCard(error = error, onDismiss = viewModel::dismissError, onSettings = onOpenSettings)
                    }
                }

            else ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (uiState.messages.isEmpty()) {
                            item { AiWelcomeCard() }
                        }
                        itemsIndexed(uiState.messages) { _, message ->
                            MessageBubble(message)
                        }
                        itemsIndexed(uiState.proposals) { _, proposal ->
                            ProposalCard(
                                proposal = proposal,
                                onReview = { viewModel.reviewProposal(proposal) },
                                onDismiss = { viewModel.dismissProposal(proposal) },
                            )
                        }
                        if (uiState.sending) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.padding(8.dp), strokeWidth = 2.dp)
                                    Text(stringResource(R.string.ai_thinking), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    uiState.error?.let { error ->
                        AiErrorCard(
                            error = error,
                            onDismiss = viewModel::dismissError,
                            onSettings = onOpenSettings,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = uiState.input,
                            onValueChange = viewModel::onInput,
                            placeholder = { Text(stringResource(R.string.ai_input_hint)) },
                            enabled = !uiState.sending,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { viewModel.send() }),
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = { viewModel.send() },
                            enabled = !uiState.sending && uiState.input.isNotBlank(),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.ai_send))
                        }
                    }
                }
        }
    }
}

@Composable
private fun AiWelcomeCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Text(
                    text = stringResource(R.string.ai_welcome_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(
                text = stringResource(R.string.ai_welcome_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.ai_privacy_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AiSetupCard(
    setting: io.github.suricatoaviones.spentztrackr.domain.model.AiSetting?,
    onOpenSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.ai_not_ready_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                    setting?.let {
                        stringResource(R.string.ai_not_ready_body, it.providerLabel)
                    } ?: stringResource(R.string.ai_not_configured_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onOpenSettings) {
                Text(stringResource(R.string.ai_open_settings))
            }
        }
    }
}

@Composable
fun AiLocalUnavailable(modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.ai_local_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.ai_local_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun MessageBubble(message: AiChatMessage) {
    val isUser = message.role == AiRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color =
                if (isUser) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            androidx.compose.foundation.text.selection.SelectionContainer {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        if (isUser) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ProposalCard(
    proposal: AiExpenseProposal,
    onReview: () -> Unit,
    onDismiss: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.ai_proposal_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(proposal.description, style = MaterialTheme.typography.titleMedium)
            Text(
                text = MoneyFormat.withCurrency(proposal.amount, proposal.currency),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text =
                    listOfNotNull(
                        DateText.formatShort(proposal.spentAt),
                        proposal.categoryName,
                        proposal.sourceName,
                    ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            proposal.note?.takeIf { it.isNotBlank() }?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onReview) { Text(stringResource(R.string.ai_proposal_review)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.ai_proposal_dismiss)) }
            }
        }
    }
}
