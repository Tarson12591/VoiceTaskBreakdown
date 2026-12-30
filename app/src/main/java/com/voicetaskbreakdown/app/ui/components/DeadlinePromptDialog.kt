package com.voicetaskbreakdown.app.ui.components

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeadlinePromptDialog(
    taskTitle: String,
    queueRemainingCount: Int,
    errorMessage: String?,
    allowDefer: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onSpokenDeadline: (String) -> Unit,
    onDeferOrCancel: () -> Unit
) {
    var showCalendarPicker by remember { mutableStateOf(false) }
    var localSpeechError by remember { mutableStateOf<String?>(null) }

    val today = remember { LocalDate.now() }
    val weekendDate = remember(today) { today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)) }
    val endOfMonth = remember(today) { today.withDayOfMonth(today.lengthOfMonth()) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = VoiceRecognizerHelper.extractSpokenText(result.resultCode, result.data)
        if (spoken != null) {
            localSpeechError = null
            onSpokenDeadline(spoken)
        }
    }

    if (showCalendarPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = today
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showCalendarPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        showCalendarPicker = false
                        if (selectedMillis != null) {
                            val chosen = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onSelectDate(chosen)
                        }
                    }
                ) {
                    Text("Set Deadline")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Dialog(
        onDismissRequest = { if (!allowDefer) onDeferOrCancel() },
        properties = DialogProperties(
            dismissOnBackPress = !allowDefer,
            dismissOnClickOutside = !allowDefer,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val badgeText = if (queueRemainingCount > 1) {
                    "Deadline Needed · $queueRemainingCount items remaining"
                } else {
                    "Deadline Needed"
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "When is this task due?",
                    style = MaterialTheme.typography.titleLarge
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = taskTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = {
                        localSpeechError = null
                        try {
                            speechLauncher.launch(
                                VoiceRecognizerHelper.buildSpeechIntent(
                                    "Say a deadline (e.g. tomorrow, next Friday, Jan 20)"
                                )
                            )
                        } catch (_: ActivityNotFoundException) {
                            localSpeechError = "Speech recognizer unavailable. Pick a date below."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Speak deadline",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Speak Deadline")
                }

                val combinedError = localSpeechError ?: errorMessage
                if (combinedError != null) {
                    Text(
                        text = combinedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "Quick Select",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SuggestionChip(
                        onClick = { onSelectDate(today) },
                        label = { Text("Today") }
                    )
                    SuggestionChip(
                        onClick = { onSelectDate(today.plusDays(1)) },
                        label = { Text("Tomorrow") }
                    )
                    SuggestionChip(
                        onClick = { onSelectDate(weekendDate) },
                        label = { Text("This Weekend") }
                    )
                    SuggestionChip(
                        onClick = { onSelectDate(today.plusDays(7)) },
                        label = { Text("Next Week") }
                    )
                    SuggestionChip(
                        onClick = { onSelectDate(endOfMonth) },
                        label = { Text("End of Month") }
                    )
                }

                FilledTonalButton(
                    onClick = { showCalendarPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Exact Calendar Date")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDeferOrCancel) {
                        Text(if (allowDefer) "Skip for Now" else "Cancel")
                    }
                }
            }
        }
    }
}
