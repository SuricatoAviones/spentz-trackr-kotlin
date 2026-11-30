package io.github.suricatoaviones.spentztrackr.feature.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.suricatoaviones.spentztrackr.R
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.core.util.DateText
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringFrequency
import io.github.suricatoaviones.spentztrackr.feature.catalog.CatalogIconPickerDialog
import io.github.suricatoaviones.spentztrackr.feature.catalog.CatalogIcons
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

@Composable
fun PlanCurrencySelector(
    currency: CurrencyCode,
    onCurrency: (CurrencyCode) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.expense_form_currency),
            style = MaterialTheme.typography.labelLarge,
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            CurrencyCode.entries.forEachIndexed { index, code ->
                SegmentedButton(
                    selected = currency == code,
                    onClick = { onCurrency(code) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = CurrencyCode.entries.size),
                ) {
                    Text(code.value.uppercase())
                }
            }
        }
    }
}

@Composable
fun PlanAmountField(
    value: String,
    labelRes: Int,
    error: Boolean,
    errorTextRes: Int,
    onValue: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(stringResource(labelRes)) },
        supportingText = { if (error) Text(stringResource(errorTextRes)) },
        isError = error,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun FrequencyChips(
    selected: RecurringFrequency,
    onSelect: (RecurringFrequency) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.recurring_frequency),
            style = MaterialTheme.typography.labelLarge,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RecurringFrequency.entries.forEach { frequency ->
                FilterChip(
                    selected = selected == frequency,
                    onClick = { onSelect(frequency) },
                    label = { Text(stringResource(frequency.labelRes())) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun RecurringFrequency.labelRes(): Int =
    when (this) {
        RecurringFrequency.DAILY -> R.string.recurring_freq_daily
        RecurringFrequency.WEEKLY -> R.string.recurring_freq_weekly
        RecurringFrequency.MONTHLY -> R.string.recurring_freq_monthly
        RecurringFrequency.QUARTERLY -> R.string.recurring_freq_quarterly
        RecurringFrequency.YEARLY -> R.string.recurring_freq_yearly
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanDateField(
    label: String,
    date: LocalDate?,
    onDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
) {
    var showPicker by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = date?.let { DateText.formatLong(it) }.orEmpty(),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        trailingIcon = {
            Row {
                if (date != null && onClear != null) {
                    TextButton(onClick = onClear) { Text(stringResource(R.string.plan_clear)) }
                }
                TextButton(onClick = { showPicker = true }) {
                    Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = label)
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
    if (showPicker) {
        val initial = date ?: LocalDate.parse("2000-01-01")
        val pickerState =
            rememberDatePickerState(
                initialSelectedDateMillis = initial.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDate(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date)
                        }
                        showPicker = false
                    },
                ) { Text(stringResource(R.string.action_ok)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun PlanIconColorRow(
    icon: String,
    color: String,
    onIcon: (String) -> Unit,
    onColor: (String) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .background(CatalogIcons.colorFor(color), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CatalogIcons.vectorFor(icon),
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = stringResource(R.string.plan_icon_color),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
        OutlinedButton(onClick = { showPicker = true }) {
            Text(stringResource(R.string.plan_change))
        }
    }
    if (showPicker) {
        CatalogIconPickerDialog(
            selectedIcon = icon,
            selectedColor = color,
            onIconPick = onIcon,
            onColorPick = onColor,
            onDismiss = { showPicker = false },
        )
    }
}
