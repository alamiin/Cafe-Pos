package com.alamiin345.cafepos.ui.sales

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.alamiin345.cafepos.ui.common.OtherButton
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DAY = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
fun DayButton(day: LocalDate, onDay: (LocalDate) -> Unit, onToday: () -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    OtherButton(day.format(DAY)) { choosing = true }
    if (choosing) DayPicker(day, onDay, onToday) { choosing = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPicker(day: LocalDate, onDay: (LocalDate) -> Unit, onToday: () -> Unit, onClose: () -> Unit) {
    val picker = rememberDatePickerState(day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton({
                picker.selectedDateMillis?.let { onDay(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onClose()
            }) { Text("Show day") }
        },
        dismissButton = {
            TextButton({
                onToday()
                onClose()
            }) { Text("Today") }
        },
    ) { DatePicker(picker) }
}
