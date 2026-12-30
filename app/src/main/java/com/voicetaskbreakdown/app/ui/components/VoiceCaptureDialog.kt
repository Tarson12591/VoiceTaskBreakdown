package com.voicetaskbreakdown.app.ui.components

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.voicetaskbreakdown.app.domain.parser.SpokenTodoParser

@Composable
fun VoiceCaptureDialog(
    onDismiss: () -> Unit,
    onSubmitTranscript: (String) -> Unit
) {
    var transcript by remember { mutableStateOf("") }
    var speechError by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val spoken = VoiceRecognizerHelper.extractSpokenText(
            activityResult.resultCode,
            activityResult.data
        )
        if (spoken != null) {
            speechError = null
            transcript = if (transcript.isBlank()) spoken else "$transcript\n$spoken"
        }
    }

    val liveParsed = remember(transcript) {
        if (transcript.isBlank()) emptyList() else SpokenTodoParser.parseUtterance(transcript)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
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
                Text(
                    text = "Speak Your To-Do List",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Mention deadlines naturally (e.g. \"by Friday\", \"tomorrow\", \"Jan 15\"). Any item without a deadline will prompt you for one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        speechError = null
                        try {
                            speechLauncher.launch(
                                VoiceRecognizerHelper.buildSpeechIntent(
                                    "Say your tasks and deadlines..."
                                )
                            )
                        } catch (_: ActivityNotFoundException) {
                            speechError = "No speech recognizer found on this device. You can type your tasks below."
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Start voice input",
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (transcript.isBlank()) "Tap to Speak Tasks" else "Speak More Tasks",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (speechError != null) {
                    Text(
                        text = speechError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    label = { Text("Spoken or typed to-do list") },
                    placeholder = {
                        Text("Example: Clean the garage by Saturday, renew my license, and finish slides by Friday")
                    }
                )

                if (liveParsed.isNotEmpty()) {
                    val withDates = liveParsed.count { it.deadline != null }
                    val missingDates = liveParsed.size - withDates
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = buildString {
                                    append("Detected ${liveParsed.size} overarching item")
                                    if (liveParsed.size != 1) append("s")
                                    append(" · $withDates dated")
                                    if (missingDates > 0) {
                                        append(" · $missingDates will ask for deadline")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            liveParsed.take(4).forEach { item ->
                                val tag = item.deadline?.toString() ?: "Will ask deadline"
                                Text(
                                    text = "• ${item.title} ($tag)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            transcript = "Clean the garage by Saturday, renew my driver's license, and prepare presentation by Friday"
                        },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Text("Fill Sample List", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSubmitTranscript(transcript) },
                        enabled = transcript.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Break Down")
                    }
                }
            }
        }
    }
}
