package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import io.github.suricatoaviones.spentztrackr.feature.plan.PlanDateField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStatementScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiStatementViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ai_statement_title)) },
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
                Column(
                    modifier =
                        Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ai_statement_intro),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    PlanDateField(
                        label = stringResource(R.string.ai_statement_from),
                        date = uiState.from,
                        onDate = viewModel::onFrom,
                    )
                    PlanDateField(
                        label = stringResource(R.string.ai_statement_to),
                        date = uiState.to,
                        onDate = viewModel::onTo,
                    )
                    if (uiState.rangeError) {
                        Text(
                            text = stringResource(R.string.ai_statement_range_error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Button(
                        onClick = viewModel::analyze,
                        enabled = !uiState.analyzing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (uiState.analyzing) {
                            CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.ai_statement_analyze))
                        }
                    }

                    uiState.error?.let { error ->
                        AiErrorCard(error = error, onDismiss = viewModel::dismissError, onSettings = onOpenSettings)
                    }

                    uiState.analysis?.let { analysis ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = analysis.analysis,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.ai_statement_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
        }
    }
}
