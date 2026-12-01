package io.github.suricatoaviones.spentztrackr.feature.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R
import java.text.DateFormat
import java.util.Date

/** Estado de la cola remota en Ajustes: pendientes, último sync y error. */
@Composable
fun SyncCard(
    modifier: Modifier = Modifier,
    viewModel: SyncSettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.sync_title), style = MaterialTheme.typography.titleMedium)

            if (uiState.localMode) {
                Text(
                    text = stringResource(R.string.sync_local_only),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            Text(
                text =
                    when (uiState.status.pending) {
                        0 -> stringResource(R.string.sync_pending_none)
                        1 -> stringResource(R.string.sync_pending_one)
                        else -> stringResource(R.string.sync_pending, uiState.status.pending)
                    },
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    uiState.status.lastSyncAt?.let { millis ->
                        stringResource(
                            R.string.sync_last,
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(millis)),
                        )
                    } ?: stringResource(R.string.sync_never),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (uiState.status.offline) {
                Text(
                    text = stringResource(R.string.sync_offline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                uiState.status.lastError?.let { error ->
                    Text(
                        text = stringResource(R.string.sync_error, error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            OutlinedButton(
                onClick = viewModel::syncNow,
                enabled = !uiState.syncing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (uiState.syncing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.sync_now))
                }
            }
        }
    }
}
