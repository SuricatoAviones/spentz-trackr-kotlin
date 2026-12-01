package io.github.suricatoaviones.spentztrackr.feature.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.data.backup.BackupError
import io.github.suricatoaviones.spentztrackr.data.backup.BackupScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var confirmImport by remember { mutableStateOf(false) }

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            uri?.let(viewModel::export)
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                pendingImport = it
                confirmImport = true
            }
        }

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backup_title)) },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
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
                Card(modifier = Modifier.padding(padding).padding(16.dp).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.backup_local_only_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.backup_local_only_body), style = MaterialTheme.typography.bodyMedium)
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
                    Text(stringResource(R.string.backup_intro), style = MaterialTheme.typography.bodyMedium)

                    Text(stringResource(R.string.backup_scope), style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        BackupScope.entries.forEachIndexed { index, scope ->
                            SegmentedButton(
                                selected = uiState.scope == scope,
                                onClick = { viewModel.onScope(scope) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = BackupScope.entries.size),
                            ) {
                                Text(
                                    stringResource(
                                        if (scope == BackupScope.ALL) R.string.backup_scope_all else R.string.backup_scope_movements,
                                    ),
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val date = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            exportLauncher.launch("spentz-backup-$date.zip")
                        },
                        enabled = !uiState.exporting && !uiState.importing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (uiState.exporting) {
                            CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.backup_export))
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(
                                arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"),
                            )
                        },
                        enabled = !uiState.exporting && !uiState.importing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (uiState.importing) {
                            CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.backup_import))
                        }
                    }

                    uiState.exportResult?.let { result ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(stringResource(R.string.backup_export_done), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text =
                                        stringResource(
                                            R.string.backup_counts,
                                            result.counts.expenses,
                                            result.counts.incomes,
                                            result.counts.receipts,
                                            result.bytes,
                                        ),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                TextButton(onClick = viewModel::dismissMessage) {
                                    Text(stringResource(R.string.ai_dismiss))
                                }
                            }
                        }
                    }

                    uiState.importResult?.let { result ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(stringResource(R.string.backup_import_done), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text =
                                        stringResource(
                                            R.string.backup_counts_import,
                                            result.counts.expenses,
                                            result.counts.incomes,
                                            result.counts.receipts,
                                        ),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                TextButton(onClick = viewModel::dismissMessage) {
                                    Text(stringResource(R.string.ai_dismiss))
                                }
                            }
                        }
                    }

                    uiState.error?.let { error ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors =
                                androidx.compose.material3.CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(backupErrorRes(error)),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                TextButton(onClick = viewModel::dismissMessage) {
                                    Text(stringResource(R.string.ai_dismiss))
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.backup_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = {
                confirmImport = false
                pendingImport = null
            },
            title = { Text(stringResource(R.string.backup_import_confirm_title)) },
            text = { Text(stringResource(R.string.backup_import_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmImport = false
                        pendingImport?.let(viewModel::import)
                        pendingImport = null
                    },
                ) {
                    Text(stringResource(R.string.backup_import_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmImport = false
                        pendingImport = null
                    },
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

private fun backupErrorRes(error: BackupError): Int =
    when (error) {
        BackupError.INVALID_FORMAT -> R.string.backup_error_format
        BackupError.UNSUPPORTED_VERSION -> R.string.backup_error_version
        BackupError.WRONG_MODE -> R.string.backup_error_mode
        BackupError.CORRUPTED -> R.string.backup_error_corrupted
        BackupError.EMPTY -> R.string.backup_error_empty
        BackupError.TOO_LARGE -> R.string.backup_error_too_large
        BackupError.IO -> R.string.backup_error_io
    }
