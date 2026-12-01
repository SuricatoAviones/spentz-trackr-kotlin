package io.github.suricatoaviones.spentztrackr.feature.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.domain.model.AiException

/** Mensaje localizado para un fallo de IA; el backend ya manda texto útil. */
@Composable
fun aiErrorText(error: AiException): String {
    val localized = stringResource(aiErrorRes(error.reason))
    return if (error.reason in SERVER_MESSAGE_REASONS && !error.serverMessage.isNullOrBlank()) {
        error.serverMessage
    } else {
        localized
    }
}

private fun aiErrorRes(reason: String?): Int =
    when (reason) {
        "network" -> R.string.ai_error_network
        "disabled" -> R.string.ai_error_disabled
        "invalid_key", "unauthorized" -> R.string.ai_error_invalid_key
        "rate_limited" -> R.string.ai_error_rate_limited
        "model_not_found" -> R.string.ai_error_model
        "timeout" -> R.string.ai_error_timeout
        "unavailable", "invalid_response", "refused" -> R.string.ai_error_unavailable
        "not_configured" -> R.string.ai_error_not_configured
        "key_required" -> R.string.ai_error_key_required
        "model_required" -> R.string.ai_error_model_required
        "base_url_required" -> R.string.ai_error_base_url_required
        "forbidden" -> R.string.ai_error_forbidden
        "file" -> R.string.ai_error_file
        "max_files" -> R.string.ai_error_max_files
        "upload_failed" -> R.string.ai_error_upload_failed
        else -> R.string.ai_error_generic
    }

private val SERVER_MESSAGE_REASONS =
    setOf(
        "invalid_key",
        "model_not_found",
        "rate_limited",
        "unavailable",
        "timeout",
        "bad_request",
        "unsupported_attachment",
        "refused",
        "invalid_response",
        "not_configured",
        "disabled",
    )

@Composable
fun AiErrorCard(
    error: AiException,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSettings: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = aiErrorText(error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                if (onSettings != null && error.reason in CONFIG_REASONS) {
                    TextButton(onClick = onSettings) { Text(stringResource(R.string.ai_open_settings)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.ai_dismiss)) }
            }
        }
    }
}

private val CONFIG_REASONS =
    setOf(
        "invalid_key",
        "unauthorized",
        "model_not_found",
        "not_configured",
        "key_required",
        "model_required",
        "base_url_required",
        "disabled",
    )

@Composable
fun aiWarningText(warning: String): String =
    stringResource(
        when (warning) {
            "not_receipt" -> R.string.ai_warn_not_receipt
            "no_total" -> R.string.ai_warn_no_total
            "low_confidence" -> R.string.ai_warn_low_confidence
            "date_future" -> R.string.ai_warn_date_future
            "not_statement" -> R.string.ai_warn_not_statement
            "truncated" -> R.string.ai_warn_truncated
            "no_rows" -> R.string.ai_warn_no_rows
            "invalid_date" -> R.string.ai_warn_invalid_date
            "no_currency" -> R.string.ai_warn_no_currency
            "no_rate" -> R.string.ai_warn_no_rate
            "duplicate" -> R.string.ai_warn_duplicate
            "type_not_tracked" -> R.string.ai_warn_type_not_tracked
            else -> R.string.ai_warn_generic
        },
    )
