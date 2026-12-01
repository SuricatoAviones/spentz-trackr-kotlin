package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.suricatoaviones.spentztrackr.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiSettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDisconnect by remember { mutableStateOf(false) }
    var providerExpanded by remember { mutableStateOf(false) }
    var modelExpanded by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ai_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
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

            else -> {
                val provider = uiState.selectedProvider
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
                        text = stringResource(R.string.ai_settings_intro),
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    uiState.error?.let { error ->
                        AiErrorCard(error = error, onDismiss = viewModel::dismissError)
                    }
                    if (uiState.providers.isEmpty()) {
                        OutlinedButton(onClick = viewModel::retry) { Text(stringResource(R.string.action_retry)) }
                    }

                    if (uiState.providers.isNotEmpty()) {
                        ExposedDropdownMenuBox(expanded = providerExpanded, onExpandedChange = { providerExpanded = it }) {
                            OutlinedTextField(
                                value = provider?.label.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.ai_provider)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(providerExpanded) },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                            )
                            ExposedDropdownMenu(expanded = providerExpanded, onDismissRequest = { providerExpanded = false }) {
                                uiState.providers.forEach { info ->
                                    DropdownMenuItem(
                                        text = { Text(if (info.available) info.label else "${info.label} (no disponible)") },
                                        enabled = info.available,
                                        onClick = {
                                            viewModel.onProviderChange(info.value)
                                            providerExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        if (provider != null) {
                            ExposedDropdownMenuBox(expanded = modelExpanded, onExpandedChange = { modelExpanded = it }) {
                                OutlinedTextField(
                                    value = uiState.model,
                                    onValueChange = viewModel::onModelChange,
                                    label = { Text(stringResource(R.string.ai_model)) },
                                    supportingText = {
                                        val default = provider.defaultModel
                                        if (default != null && default != uiState.model) {
                                            Text(stringResource(R.string.ai_model_default, default))
                                        }
                                    },
                                    singleLine = true,
                                    trailingIcon = {
                                        if (provider.models.isNotEmpty()) {
                                            ExposedDropdownMenuDefaults.TrailingIcon(modelExpanded)
                                        }
                                    },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                                )
                                ExposedDropdownMenu(expanded = modelExpanded, onDismissRequest = { modelExpanded = false }) {
                                    provider.models.forEach { model ->
                                        DropdownMenuItem(
                                            text = { Text(model) },
                                            onClick = {
                                                viewModel.onModelChange(model)
                                                modelExpanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            if (provider.endpointOptions.isNotEmpty()) {
                                Text(stringResource(R.string.ai_endpoint), style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    provider.endpointOptions.forEach { option ->
                                        FilterChip(
                                            selected = uiState.baseUrl == option.value,
                                            onClick = { viewModel.onEndpointChange(option.value) },
                                            label = { Text(option.key.uppercase()) },
                                        )
                                    }
                                }
                            }

                            if (provider.requiresBaseUrl) {
                                OutlinedTextField(
                                    value = uiState.baseUrl,
                                    onValueChange = viewModel::onBaseUrlChange,
                                    label = { Text(stringResource(R.string.ai_base_url)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            OutlinedTextField(
                                value = uiState.apiKey,
                                onValueChange = viewModel::onApiKeyChange,
                                label = { Text(stringResource(R.string.ai_api_key)) },
                                supportingText = {
                                    Text(
                                        uiState.setting?.maskedKey?.let {
                                            stringResource(R.string.ai_key_saved, it)
                                        } ?: stringResource(
                                            if (provider.requiresKey) R.string.ai_key_required_hint else R.string.ai_key_optional_hint,
                                        ),
                                    )
                                },
                                singleLine = true,
                                visualTransformation =
                                    if (uiState.showKey) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = viewModel::toggleKeyVisibility) {
                                        Icon(
                                            imageVector = if (uiState.showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = stringResource(R.string.ai_toggle_key),
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            provider.keyUrl?.let { url ->
                                TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                    Text(stringResource(R.string.ai_get_key))
                                }
                            }

                            uiState.setting?.let { setting ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text =
                                                stringResource(
                                                    if (setting.ready) R.string.ai_status_ready else R.string.ai_status_not_ready,
                                                ),
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text =
                                                stringResource(
                                                    R.string.ai_status_provider,
                                                    setting.providerLabel,
                                                    setting.resolvedModel,
                                                ),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        setting.lastVerifiedAt?.let {
                                            Text(
                                                text = stringResource(R.string.ai_status_verified, it),
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.save(testAfter = false) },
                            enabled = !uiState.saving && !uiState.testing && provider != null,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.ai_save))
                        }
                        OutlinedButton(
                            onClick = { viewModel.save(testAfter = true) },
                            enabled = !uiState.saving && !uiState.testing && provider != null,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (uiState.testing) {
                                CircularProgressIndicator(modifier = Modifier.padding(2.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.ai_test))
                            }
                        }
                    }

                    if (uiState.saved) {
                        Text(stringResource(R.string.ai_saved), color = MaterialTheme.colorScheme.primary)
                    }
                    if (uiState.testPassed == true) {
                        Text(stringResource(R.string.ai_test_ok), color = MaterialTheme.colorScheme.primary)
                    }
                    if (uiState.disconnected) {
                        Text(stringResource(R.string.ai_disconnected), color = MaterialTheme.colorScheme.primary)
                    }

                    if (uiState.setting != null) {
                        TextButton(onClick = { confirmDisconnect = true }) {
                            Text(stringResource(R.string.ai_disconnect), color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Text(
                        text = stringResource(R.string.ai_privacy_settings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (confirmDisconnect) {
        AlertDialog(
            onDismissRequest = { confirmDisconnect = false },
            title = { Text(stringResource(R.string.ai_disconnect_title)) },
            text = { Text(stringResource(R.string.ai_disconnect_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDisconnect = false
                        viewModel.disconnect()
                    },
                ) {
                    Text(stringResource(R.string.ai_disconnect), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisconnect = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}
