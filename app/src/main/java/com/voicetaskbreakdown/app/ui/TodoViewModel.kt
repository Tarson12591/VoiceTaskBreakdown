package com.voicetaskbreakdown.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.voicetaskbreakdown.app.data.preferences.SettingsStore
import com.voicetaskbreakdown.app.data.repository.TodoRepository
import com.voicetaskbreakdown.app.domain.breakdown.TaskBreakdownService
import com.voicetaskbreakdown.app.domain.model.PendingDeadlineItem
import com.voicetaskbreakdown.app.domain.model.TimelineCategory
import com.voicetaskbreakdown.app.domain.model.TodoItem
import com.voicetaskbreakdown.app.domain.parser.DeadlineParser
import com.voicetaskbreakdown.app.domain.parser.SpokenTodoParser
import com.voicetaskbreakdown.app.ui.theme.AppearanceSettings
import com.voicetaskbreakdown.app.ui.theme.ColorThemePreset
import com.voicetaskbreakdown.app.ui.theme.FontSizePreset
import com.voicetaskbreakdown.app.ui.theme.SurfaceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class TodoUiState(
    val groupedTodos: Map<TimelineCategory, List<TodoItem>> = emptyMap(),
    val categoryCounts: Map<TimelineCategory, Int> = emptyMap(),
    val totalCount: Int = 0,
    val selectedFilter: TimelineCategory? = null,
    val isProcessing: Boolean = false,
    val pendingDeadlineQueue: List<PendingDeadlineItem> = emptyList(),
    val deadlinePromptError: String? = null,
    val editingDeadlineTodo: TodoItem? = null,
    val showCaptureSheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val appearance: AppearanceSettings = AppearanceSettings(),
    val geminiApiKey: String = "",
    val geminiModel: String = "",
    val statusBanner: String? = null
) {
    val activePendingDeadline: PendingDeadlineItem?
        get() = pendingDeadlineQueue.firstOrNull()

    val isGeminiConfigured: Boolean
        get() = geminiApiKey.isNotBlank()
}

private data class MutableUiSignals(
    val selectedFilter: TimelineCategory? = null,
    val isProcessing: Boolean = false,
    val pendingDeadlineQueue: List<PendingDeadlineItem> = emptyList(),
    val deadlinePromptError: String? = null,
    val editingDeadlineTodoId: Long? = null,
    val showCaptureSheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val appearance: AppearanceSettings = AppearanceSettings(),
    val geminiApiKey: String = "",
    val geminiModel: String = "",
    val statusBanner: String? = null
)

class TodoViewModel(
    private val repository: TodoRepository,
    private val breakdownService: TaskBreakdownService,
    private val settingsStore: SettingsStore,
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val signals = MutableStateFlow(
        MutableUiSignals(
            appearance = settingsStore.loadAppearance(),
            geminiApiKey = settingsStore.geminiApiKey,
            geminiModel = settingsStore.geminiModel
        )
    )

    val uiState: StateFlow<TodoUiState> = combine(
        repository.observeTodos(),
        signals
    ) { allItems, sig ->
        val today = todayProvider()
        val counts = mutableMapOf<TimelineCategory, Int>()
        for (item in allItems) {
            val cat = item.timelineCategory(today)
            counts[cat] = (counts[cat] ?: 0) + 1
        }

        val filtered = if (sig.selectedFilter == null) {
            allItems
        } else {
            allItems.filter { it.timelineCategory(today) == sig.selectedFilter }
        }

        val grouped = filtered
            .groupBy { it.timelineCategory(today) }
            .toSortedMap(compareBy<TimelineCategory> { it.sortOrder })

        val editingItem = sig.editingDeadlineTodoId?.let { id ->
            allItems.firstOrNull { it.id == id }
        }

        TodoUiState(
            groupedTodos = grouped,
            categoryCounts = counts,
            totalCount = allItems.size,
            selectedFilter = sig.selectedFilter,
            isProcessing = sig.isProcessing,
            pendingDeadlineQueue = sig.pendingDeadlineQueue,
            deadlinePromptError = sig.deadlinePromptError,
            editingDeadlineTodo = editingItem,
            showCaptureSheet = sig.showCaptureSheet,
            showSettingsDialog = sig.showSettingsDialog,
            appearance = sig.appearance,
            geminiApiKey = sig.geminiApiKey,
            geminiModel = sig.geminiModel,
            statusBanner = sig.statusBanner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodoUiState(
            appearance = settingsStore.loadAppearance(),
            geminiApiKey = settingsStore.geminiApiKey,
            geminiModel = settingsStore.geminiModel
        )
    )

    fun openCaptureSheet() {
        signals.update { it.copy(showCaptureSheet = true) }
    }

    fun closeCaptureSheet() {
        signals.update { it.copy(showCaptureSheet = false) }
    }

    fun openSettingsDialog() {
        signals.update { it.copy(showSettingsDialog = true) }
    }

    fun closeSettingsDialog() {
        signals.update { it.copy(showSettingsDialog = false) }
    }

    fun dismissStatusBanner() {
        signals.update { it.copy(statusBanner = null) }
    }

    fun selectFilter(category: TimelineCategory?) {
        signals.update { it.copy(selectedFilter = category) }
    }

    /**
     * Parses spoken or typed to-do input into overarching tasks:
     * - Items with a detected deadline are immediately broken down into mini-tasks and stored.
     * - Items without a deadline are queued so the user is explicitly prompted for a deadline.
     */
    fun submitSpokenList(rawTranscript: String) {
        val parsedItems = SpokenTodoParser.parseUtterance(rawTranscript, todayProvider())
        if (parsedItems.isEmpty()) {
            signals.update {
                it.copy(statusBanner = "No tasks detected. Try speaking or typing at least one to-do item.")
            }
            return
        }

        val withDeadline = parsedItems.filter { it.deadline != null }
        val withoutDeadline = parsedItems.filter { it.deadline == null }

        signals.update {
            it.copy(
                showCaptureSheet = false,
                isProcessing = withDeadline.isNotEmpty(),
                pendingDeadlineQueue = it.pendingDeadlineQueue + withoutDeadline.map { item ->
                    PendingDeadlineItem(
                        id = UUID.randomUUID().toString(),
                        title = item.title,
                        rawSegment = item.rawSegment
                    )
                },
                deadlinePromptError = null
            )
        }

        if (withDeadline.isNotEmpty()) {
            viewModelScope.launch {
                try {
                    for (item in withDeadline) {
                        val breakdown = breakdownService.breakDownTask(item.title, item.deadline)
                        repository.createTodoWithMiniTasks(
                            title = item.title,
                            rawSpokenInput = item.rawSegment,
                            deadline = item.deadline,
                            source = breakdown.source,
                            miniTasks = breakdown.miniTasks
                        )
                    }
                    val banner = buildString {
                        append("Added ${withDeadline.size} task")
                        if (withDeadline.size != 1) append("s")
                        append(" with mini-tasks.")
                        if (withoutDeadline.isNotEmpty()) {
                            append(" Please set deadlines for ${withoutDeadline.size} more.")
                        }
                    }
                    signals.update { it.copy(isProcessing = false, statusBanner = banner) }
                } catch (_: Exception) {
                    signals.update {
                        it.copy(
                            isProcessing = false,
                            statusBanner = "Something went wrong while breaking down your tasks."
                        )
                    }
                }
            }
        }
    }

    /**
     * Resolves the currently prompted undated item with the user's chosen deadline,
     * breaks it into manageable mini-tasks, and files it into its timeline category.
     */
    fun confirmPendingDeadline(deadline: LocalDate) {
        val currentQueue = signals.value.pendingDeadlineQueue
        val pending = currentQueue.firstOrNull() ?: return
        val remaining = currentQueue.drop(1)

        signals.update {
            it.copy(
                pendingDeadlineQueue = remaining,
                deadlinePromptError = null,
                isProcessing = true
            )
        }

        viewModelScope.launch {
            try {
                val breakdown = breakdownService.breakDownTask(pending.title, deadline)
                repository.createTodoWithMiniTasks(
                    title = pending.title,
                    rawSpokenInput = pending.rawSegment,
                    deadline = deadline,
                    source = breakdown.source,
                    miniTasks = breakdown.miniTasks
                )
                val bucket = TimelineCategory.fromDeadline(deadline, todayProvider()).displayTitle
                signals.update {
                    it.copy(
                        isProcessing = false,
                        statusBanner = "\"${pending.title}\" broken into ${breakdown.miniTasks.size} mini-tasks ($bucket)."
                    )
                }
            } catch (_: Exception) {
                signals.update {
                    it.copy(
                        isProcessing = false,
                        statusBanner = "Could not save \"${pending.title}\"."
                    )
                }
            }
        }
    }

    /**
     * Allows answering the deadline prompt vocally (e.g., "by Friday", "in 4 days", "January 20").
     */
    fun submitSpokenDeadlineReply(spokenReply: String) {
        val parsedDate = DeadlineParser.parseDeadlineReply(spokenReply, todayProvider())
        if (parsedDate != null) {
            confirmPendingDeadline(parsedDate)
        } else {
            signals.update {
                it.copy(
                    deadlinePromptError = "Couldn't detect a date in \"$spokenReply\". Try \"tomorrow\", \"next Friday\", \"in 3 days\", or pick a date."
                )
            }
        }
    }

    /**
     * Lets the user explicitly defer a deadline while still breaking the task down and
     * placing it in the Needs Deadline section with a Set Deadline reminder.
     */
    fun deferPendingDeadline() {
        val currentQueue = signals.value.pendingDeadlineQueue
        val pending = currentQueue.firstOrNull() ?: return
        val remaining = currentQueue.drop(1)

        signals.update {
            it.copy(
                pendingDeadlineQueue = remaining,
                deadlinePromptError = null,
                isProcessing = true
            )
        }

        viewModelScope.launch {
            try {
                val breakdown = breakdownService.breakDownTask(pending.title, null)
                repository.createTodoWithMiniTasks(
                    title = pending.title,
                    rawSpokenInput = pending.rawSegment,
                    deadline = null,
                    source = breakdown.source,
                    miniTasks = breakdown.miniTasks
                )
                signals.update {
                    it.copy(
                        isProcessing = false,
                        statusBanner = "Saved \"${pending.title}\" under Needs Deadline."
                    )
                }
            } catch (_: Exception) {
                signals.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun startEditingDeadline(todoId: Long) {
        signals.update { it.copy(editingDeadlineTodoId = todoId, deadlinePromptError = null) }
    }

    fun cancelEditingDeadline() {
        signals.update { it.copy(editingDeadlineTodoId = null, deadlinePromptError = null) }
    }

    fun updateExistingDeadline(todoId: Long, newDeadline: LocalDate) {
        signals.update { it.copy(editingDeadlineTodoId = null, deadlinePromptError = null) }
        viewModelScope.launch {
            repository.updateDeadline(todoId, newDeadline)
            val bucket = TimelineCategory.fromDeadline(newDeadline, todayProvider()).displayTitle
            signals.update { it.copy(statusBanner = "Deadline updated · moved to $bucket.") }
        }
    }

    fun submitSpokenDeadlineForExisting(todoId: Long, spokenReply: String) {
        val parsed = DeadlineParser.parseDeadlineReply(spokenReply, todayProvider())
        if (parsed != null) {
            updateExistingDeadline(todoId, parsed)
        } else {
            signals.update {
                it.copy(
                    deadlinePromptError = "Couldn't detect a date in \"$spokenReply\". Try \"tomorrow\", \"next Monday\", or pick a date."
                )
            }
        }
    }

    fun toggleMiniTask(todoId: Long, miniTaskId: Long) {
        viewModelScope.launch {
            repository.toggleMiniTask(todoId, miniTaskId)
        }
    }

    fun addManualMiniTask(todoId: Long, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.addMiniTask(todoId, clean)
        }
    }

    fun deleteMiniTask(todoId: Long, miniTaskId: Long) {
        viewModelScope.launch {
            repository.deleteMiniTask(todoId, miniTaskId)
        }
    }

    fun regenerateMiniTasks(todoId: Long) {
        viewModelScope.launch {
            val existing = repository.getTodoById(todoId) ?: return@launch
            signals.update { it.copy(isProcessing = true) }
            try {
                val breakdown = breakdownService.breakDownTask(existing.title, existing.deadline)
                repository.replaceMiniTasks(todoId, breakdown.miniTasks, breakdown.source)
                signals.update {
                    it.copy(
                        isProcessing = false,
                        statusBanner = "Refreshed mini-tasks via ${breakdown.source.label}."
                    )
                }
            } catch (_: Exception) {
                signals.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun deleteTodo(todoId: Long) {
        viewModelScope.launch {
            repository.deleteTodo(todoId)
        }
    }

    fun updateFontSize(preset: FontSizePreset) {
        val updated = signals.value.appearance.copy(fontSize = preset)
        settingsStore.saveAppearance(updated)
        signals.update { it.copy(appearance = updated) }
    }

    fun updateColorTheme(preset: ColorThemePreset) {
        val updated = signals.value.appearance.copy(colorTheme = preset)
        settingsStore.saveAppearance(updated)
        signals.update { it.copy(appearance = updated) }
    }

    fun updateSurfaceMode(mode: SurfaceMode) {
        val updated = signals.value.appearance.copy(surfaceMode = mode)
        settingsStore.saveAppearance(updated)
        signals.update { it.copy(appearance = updated) }
    }

    fun saveGeminiConfig(apiKey: String, model: String) {
        settingsStore.geminiApiKey = apiKey.trim()
        settingsStore.geminiModel = model.trim()
        signals.update {
            it.copy(
                geminiApiKey = settingsStore.geminiApiKey,
                geminiModel = settingsStore.geminiModel,
                statusBanner = if (settingsStore.geminiApiKey.isNotBlank()) {
                    "Gemini AI breakdown enabled (${settingsStore.geminiModel})."
                } else {
                    "Using offline on-device mini-task breakdown."
                }
            )
        }
    }
}

class TodoViewModelFactory(
    private val repository: TodoRepository,
    private val breakdownService: TaskBreakdownService,
    private val settingsStore: SettingsStore
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
            return TodoViewModel(
                repository = repository,
                breakdownService = breakdownService,
                settingsStore = settingsStore
            ) as T
        }
        throw IllegalArgumentException("Unsupported ViewModel class: ${modelClass.name}")
    }
}
