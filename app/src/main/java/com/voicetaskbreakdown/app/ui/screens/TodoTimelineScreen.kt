package com.voicetaskbreakdown.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voicetaskbreakdown.app.domain.model.MiniTask
import com.voicetaskbreakdown.app.domain.model.TimelineCategory
import com.voicetaskbreakdown.app.domain.model.TodoItem
import com.voicetaskbreakdown.app.ui.TodoUiState
import com.voicetaskbreakdown.app.ui.components.AppearanceAndSettingsDialog
import com.voicetaskbreakdown.app.ui.components.DeadlinePromptDialog
import com.voicetaskbreakdown.app.ui.components.VoiceCaptureDialog
import com.voicetaskbreakdown.app.ui.theme.ColorThemePreset
import com.voicetaskbreakdown.app.ui.theme.FontSizePreset
import com.voicetaskbreakdown.app.ui.theme.SurfaceMode
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoTimelineScreen(
    uiState: TodoUiState,
    onOpenCapture: () -> Unit,
    onCloseCapture: () -> Unit,
    onSubmitTranscript: (String) -> Unit,
    onConfirmPendingDeadline: (LocalDate) -> Unit,
    onSpokenPendingDeadline: (String) -> Unit,
    onDeferPendingDeadline: () -> Unit,
    onStartEditingDeadline: (Long) -> Unit,
    onCancelEditingDeadline: () -> Unit,
    onUpdateExistingDeadline: (Long, LocalDate) -> Unit,
    onSpokenExistingDeadline: (Long, String) -> Unit,
    onSelectFilter: (TimelineCategory?) -> Unit,
    onToggleMiniTask: (Long, Long) -> Unit,
    onAddManualMiniTask: (Long, String) -> Unit,
    onDeleteMiniTask: (Long, Long) -> Unit,
    onRegenerateMiniTasks: (Long) -> Unit,
    onDeleteTodo: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onSelectFontSize: (FontSizePreset) -> Unit,
    onSelectColorTheme: (ColorThemePreset) -> Unit,
    onSelectSurfaceMode: (SurfaceMode) -> Unit,
    onSaveGeminiConfig: (String, String) -> Unit,
    onDismissBanner: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBanner) {
        val message = uiState.statusBanner
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onDismissBanner()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "VoiceTask",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (uiState.isGeminiConfigured) {
                                "${uiState.totalCount} overarching tasks · Gemini AI"
                            } else {
                                "${uiState.totalCount} overarching tasks · Offline Breakdown"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Customize font, color, and settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenCapture,
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Speak to-do list"
                    )
                },
                text = { Text("Speak Tasks") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isProcessing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            TimelineFilterRow(
                selectedFilter = uiState.selectedFilter,
                totalCount = uiState.totalCount,
                categoryCounts = uiState.categoryCounts,
                onSelectFilter = onSelectFilter
            )

            if (uiState.groupedTodos.isEmpty()) {
                EmptyTimelineState(
                    isFiltered = uiState.selectedFilter != null,
                    onClearFilter = { onSelectFilter(null) },
                    onOpenCapture = onOpenCapture
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uiState.groupedTodos.forEach { (category, todosInBucket) ->
                        item(key = "header_${category.name}") {
                            TimelineSectionHeader(
                                category = category,
                                count = todosInBucket.size
                            )
                        }
                        items(
                            items = todosInBucket,
                            key = { it.id }
                        ) { todo ->
                            OverarchingTodoCard(
                                todo = todo,
                                onEditDeadline = { onStartEditingDeadline(todo.id) },
                                onToggleMiniTask = { miniId -> onToggleMiniTask(todo.id, miniId) },
                                onAddManualMiniTask = { title -> onAddManualMiniTask(todo.id, title) },
                                onDeleteMiniTask = { miniId -> onDeleteMiniTask(todo.id, miniId) },
                                onRegenerate = { onRegenerateMiniTasks(todo.id) },
                                onDeleteTodo = { onDeleteTodo(todo.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showCaptureSheet) {
        VoiceCaptureDialog(
            onDismiss = onCloseCapture,
            onSubmitTranscript = onSubmitTranscript
        )
    }

    val pending = uiState.activePendingDeadline
    val editingExisting = uiState.editingDeadlineTodo
    if (pending != null) {
        DeadlinePromptDialog(
            taskTitle = pending.title,
            queueRemainingCount = uiState.pendingDeadlineQueue.size,
            errorMessage = uiState.deadlinePromptError,
            allowDefer = true,
            onSelectDate = onConfirmPendingDeadline,
            onSpokenDeadline = onSpokenPendingDeadline,
            onDeferOrCancel = onDeferPendingDeadline
        )
    } else if (editingExisting != null) {
        DeadlinePromptDialog(
            taskTitle = editingExisting.title,
            queueRemainingCount = 1,
            errorMessage = uiState.deadlinePromptError,
            allowDefer = false,
            onSelectDate = { date -> onUpdateExistingDeadline(editingExisting.id, date) },
            onSpokenDeadline = { spoken -> onSpokenExistingDeadline(editingExisting.id, spoken) },
            onDeferOrCancel = onCancelEditingDeadline
        )
    }

    if (uiState.showSettingsDialog) {
        AppearanceAndSettingsDialog(
            appearance = uiState.appearance,
            currentApiKey = uiState.geminiApiKey,
            currentModel = uiState.geminiModel,
            onSelectFontSize = onSelectFontSize,
            onSelectColorTheme = onSelectColorTheme,
            onSelectSurfaceMode = onSelectSurfaceMode,
            onSaveGeminiConfig = onSaveGeminiConfig,
            onDismiss = onCloseSettings
        )
    }
}

@Composable
private fun TimelineFilterRow(
    selectedFilter: TimelineCategory?,
    totalCount: Int,
    categoryCounts: Map<TimelineCategory, Int>,
    onSelectFilter: (TimelineCategory?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedFilter == null,
            onClick = { onSelectFilter(null) },
            label = { Text("All ($totalCount)") }
        )

        TimelineCategory.entries.forEach { category ->
            val count = categoryCounts[category] ?: 0
            if (count > 0 || selectedFilter == category) {
                FilterChip(
                    selected = selectedFilter == category,
                    onClick = { onSelectFilter(category) },
                    label = { Text("${category.displayTitle} ($count)") }
                )
            }
        }
    }
}

@Composable
private fun TimelineSectionHeader(
    category: TimelineCategory,
    count: Int
) {
    val accentColor = timelineAccentColor(category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Text(
            text = category.displayTitle,
            style = MaterialTheme.typography.titleMedium,
            color = accentColor
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = accentColor.copy(alpha = 0.14f)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun OverarchingTodoCard(
    todo: TodoItem,
    onEditDeadline: () -> Unit,
    onToggleMiniTask: (Long) -> Unit,
    onAddManualMiniTask: (String) -> Unit,
    onDeleteMiniTask: (Long) -> Unit,
    onRegenerate: () -> Unit,
    onDeleteTodo: () -> Unit
) {
    var expanded by rememberSaveable(todo.id) { mutableStateOf(true) }
    var showAddStep by remember(todo.id) { mutableStateOf(false) }
    var newStepDraft by remember(todo.id) { mutableStateOf("") }

    val category = todo.timelineCategory()
    val accent = timelineAccentColor(category)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = todo.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onEditDeadline,
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Change deadline",
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (todo.deadline == null) {
                                        "Set Deadline"
                                    } else {
                                        TimelineCategory.formatDeadlineBadge(todo.deadline)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = "${todo.completedMiniTaskCount}/${todo.miniTasks.size} steps · ${todo.breakdownSource.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse mini-tasks" else "Expand mini-tasks"
                    )
                }
            }

            LinearProgressIndicator(
                progress = { todo.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    todo.miniTasks.forEach { step ->
                        MiniTaskRow(
                            miniTask = step,
                            onToggle = { onToggleMiniTask(step.id) },
                            onDelete = { onDeleteMiniTask(step.id) }
                        )
                    }

                    if (showAddStep) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = newStepDraft,
                                onValueChange = { newStepDraft = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Add a mini-task...") },
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    onAddManualMiniTask(newStepDraft)
                                    newStepDraft = ""
                                    showAddStep = false
                                },
                                enabled = newStepDraft.isNotBlank()
                            ) {
                                Text("Add")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showAddStep = !showAddStep }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showAddStep) "Hide Input" else "Add Step")
                        }

                        Row {
                            IconButton(onClick = onRegenerate) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Regenerate mini-tasks",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onDeleteTodo) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete overarching task",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTaskRow(
    miniTask: MiniTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = miniTask.isCompleted,
            onCheckedChange = { onToggle() }
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = miniTask.title,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (miniTask.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                color = if (miniTask.isCompleted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = "~${miniTask.estimatedMinutes} min",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove mini-task",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun EmptyTimelineState(
    isFiltered: Boolean,
    onClearFilter: () -> Unit,
    onOpenCapture: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = if (isFiltered) "No tasks in this timeline" else "Speak Your To-Do List",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (isFiltered) {
                    "Switch back to All to see your other categorized tasks."
                } else {
                    "Say your goals out loud — VoiceTask breaks each item into small mini-tasks, sorts them by deadline, and asks whenever a deadline is missing."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isFiltered) {
                Button(onClick = onClearFilter) {
                    Text("Show All Timelines")
                }
            } else {
                Button(onClick = onOpenCapture) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Voice Input")
                }
            }
        }
    }
}

@Composable
private fun timelineAccentColor(category: TimelineCategory): Color {
    return when (category) {
        TimelineCategory.OVERDUE -> Color(0xFFDC2626)
        TimelineCategory.TODAY -> Color(0xFFEA580C)
        TimelineCategory.THIS_WEEK -> MaterialTheme.colorScheme.primary
        TimelineCategory.THIS_MONTH -> MaterialTheme.colorScheme.secondary
        TimelineCategory.LATER -> Color(0xFF64748B)
        TimelineCategory.NEEDS_DEADLINE -> Color(0xFFD97706)
    }
}
