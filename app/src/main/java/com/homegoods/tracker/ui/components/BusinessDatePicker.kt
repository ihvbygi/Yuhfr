package com.homegoods.tracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val displayDateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")

fun formatBusinessDateLabel(isoDate: String): String {
    val parsed = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    val today = LocalDate.now()
    return when (parsed) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> parsed.format(displayDateFmt)
    }
}

/**
 * Reusable business-date picker (Problem 1).
 * Stores and returns Gregorian ISO `yyyy-MM-dd` strings, defaulting to today.
 * Touch target is at least 48dp for one-handed shop use.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessDatePickerButton(
    businessDate: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    labelPrefix: String? = null
) {
    var open by remember { mutableStateOf(false) }
    val parsedDate = remember(businessDate) {
        runCatching { LocalDate.parse(businessDate) }.getOrDefault(LocalDate.now())
    }
    val today = LocalDate.now()
    val display = formatBusinessDateLabel(businessDate)
    val isPast = parsedDate.isBefore(today)

    OutlinedButton(
        onClick = { open = true },
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = "Pick business date",
                modifier = Modifier.size(16.dp),
                tint = if (isPast) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (labelPrefix != null) "$labelPrefix: $display" else display,
                style = MaterialTheme.typography.labelLarge,
                color = if (isPast) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
            )
        }
    }

    if (open) {
        val initialMillis = parsedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = state.selectedDateMillis?.let { millis ->
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        } ?: parsedDate
                        onDateSelected(selected.toString())
                        open = false
                    }
                ) {
                    Text("Use date")
                }
            },
            dismissButton = {
                Row {
                    if (parsedDate != today) {
                        TextButton(onClick = {
                            onDateSelected(today.toString())
                            open = false
                        }) {
                            Text("Today")
                        }
                    }
                    TextButton(onClick = { open = false }) {
                        Text("Cancel")
                    }
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
