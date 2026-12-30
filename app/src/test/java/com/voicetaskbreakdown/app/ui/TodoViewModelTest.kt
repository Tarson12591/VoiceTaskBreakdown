package com.voicetaskbreakdown.app.ui

import com.voicetaskbreakdown.app.data.preferences.SettingsStore
import com.voicetaskbreakdown.app.data.repository.TodoRepository
import com.voicetaskbreakdown.app.domain.breakdown.OnDeviceTaskBreakdownService
import com.voicetaskbreakdown.app.domain.model.BreakdownSource
import com.voicetaskbreakdown.app.domain.model.MiniTask
import com.voicetaskbreakdown.app.domain.model.MiniTaskSuggestion
import com.voicetaskbreakdown.app.domain.model.TimelineCategory
import com.voicetaskbreakdown.app.domain.model.TodoItem
import com.voicetaskbreakdown.app.ui.theme.AppearanceSettings
import com.voicetaskbreakdown.app.ui.theme.ColorThemePreset
import com.voicetaskbreakdown.app.ui.theme.FontSizePreset
import com.voicetaskbreakdown.app.ui.theme.SurfaceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedToday: LocalDate = LocalDate.of(2026, 12, 30)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun queuesUndatedItemsForDeadlineQueryAndCategorizesDatedItemsImmediately() = runTest(testDispatcher) {
        val repo = FakeTodoRepository()
        val settings = FakeSettingsStore()
        val vm = TodoViewModel(
            repository = repo,
            breakdownService = OnDeviceTaskBreakdownService(),
            settingsStore = settings,
            todayProvider = { fixedToday }
        )

        val collectJob = launch { vm.uiState.collect() }

        vm.submitSpokenList("Clean garage by Saturday, renew my driver's license")
        advanceUntilIdle()

        // Dated item immediately broken down & filed under THIS_WEEK
        val stateAfterSubmit = vm.uiState.value
        assertEquals(1, stateAfterSubmit.totalCount)
        assertTrue(stateAfterSubmit.groupedTodos.containsKey(TimelineCategory.THIS_WEEK))
        assertEquals(4, stateAfterSubmit.groupedTodos[TimelineCategory.THIS_WEEK]!!.first().miniTasks.size)

        // Undated item queued for mandatory deadline prompt
        assertNotNull(stateAfterSubmit.activePendingDeadline)
        assertEquals("Renew my driver's license", stateAfterSubmit.activePendingDeadline!!.title)

        // User answers deadline prompt vocally ("in 14 days" -> THIS_MONTH)
        vm.submitSpokenDeadlineReply("in 14 days")
        advanceUntilIdle()

        val stateAfterReply = vm.uiState.value
        assertNull(stateAfterReply.activePendingDeadline)
        assertEquals(2, stateAfterReply.totalCount)
        assertTrue(stateAfterReply.groupedTodos.containsKey(TimelineCategory.THIS_MONTH))

        collectJob.cancel()
    }

    @Test
    fun updatesAndPersistsCustomFontSizeColorAndSurfaceMode() = runTest(testDispatcher) {
        val repo = FakeTodoRepository()
        val settings = FakeSettingsStore()
        val vm = TodoViewModel(
            repository = repo,
            breakdownService = OnDeviceTaskBreakdownService(),
            settingsStore = settings,
            todayProvider = { fixedToday }
        )

        val collectJob = launch { vm.uiState.collect() }

        vm.updateFontSize(FontSizePreset.EXTRA_LARGE)
        vm.updateColorTheme(ColorThemePreset.EMERALD)
        vm.updateSurfaceMode(SurfaceMode.DARK)
        advanceUntilIdle()

        val appearance = vm.uiState.value.appearance
        assertEquals(FontSizePreset.EXTRA_LARGE, appearance.fontSize)
        assertEquals(ColorThemePreset.EMERALD, appearance.colorTheme)
        assertEquals(SurfaceMode.DARK, appearance.surfaceMode)
        assertEquals(appearance, settings.loadAppearance())

        collectJob.cancel()
    }

    private class FakeSettingsStore : SettingsStore {
        override var geminiApiKey: String = ""
        override var geminiModel: String = "gemini-2.5-flash"
        private var storedAppearance = AppearanceSettings()
        override fun loadAppearance(): AppearanceSettings = storedAppearance
        override fun saveAppearance(settings: AppearanceSettings) {
            storedAppearance = settings
        }
    }

    private class FakeTodoRepository : TodoRepository {
        private val items = MutableStateFlow<List<TodoItem>>(emptyList())
        private var nextTodoId = 1L
        private var nextMiniId = 1L

        override fun observeTodos(): Flow<List<TodoItem>> = items

        override suspend fun getTodoById(todoId: Long): TodoItem? =
            items.value.firstOrNull { it.id == todoId }

        override suspend fun createTodoWithMiniTasks(
            title: String,
            rawSpokenInput: String,
            deadline: LocalDate?,
            source: BreakdownSource,
            miniTasks: List<MiniTaskSuggestion>
        ): Long {
            val id = nextTodoId++
            val steps = miniTasks.mapIndexed { idx, s ->
                MiniTask(
                    id = nextMiniId++,
                    todoItemId = id,
                    title = s.title,
                    estimatedMinutes = s.estimatedMinutes,
                    isCompleted = false,
                    sortOrder = idx
                )
            }
            items.value = items.value + TodoItem(
                id = id,
                title = title,
                rawSpokenInput = rawSpokenInput,
                deadline = deadline,
                breakdownSource = source,
                miniTasks = steps
            )
            return id
        }

        override suspend fun updateDeadline(todoId: Long, deadline: LocalDate?) {
            items.value = items.value.map { if (it.id == todoId) it.copy(deadline = deadline) else it }
        }

        override suspend fun toggleMiniTask(todoId: Long, miniTaskId: Long) {
            items.value = items.value.map { todo ->
                if (todo.id != todoId) todo else {
                    val updated = todo.miniTasks.map {
                        if (it.id == miniTaskId) it.copy(isCompleted = !it.isCompleted) else it
                    }
                    todo.copy(miniTasks = updated, isCompleted = updated.all { it.isCompleted })
                }
            }
        }

        override suspend fun addMiniTask(todoId: Long, title: String, estimatedMinutes: Int) {
            items.value = items.value.map { todo ->
                if (todo.id != todoId) todo else {
                    val step = MiniTask(
                        id = nextMiniId++,
                        todoItemId = todoId,
                        title = title,
                        estimatedMinutes = estimatedMinutes,
                        sortOrder = todo.miniTasks.size
                    )
                    todo.copy(miniTasks = todo.miniTasks + step, isCompleted = false)
                }
            }
        }

        override suspend fun deleteMiniTask(todoId: Long, miniTaskId: Long) {
            items.value = items.value.map { todo ->
                if (todo.id != todoId) todo else {
                    todo.copy(miniTasks = todo.miniTasks.filterNot { it.id == miniTaskId })
                }
            }
        }

        override suspend fun replaceMiniTasks(
            todoId: Long,
            miniTasks: List<MiniTaskSuggestion>,
            source: BreakdownSource
        ) {
            items.value = items.value.map { todo ->
                if (todo.id != todoId) todo else {
                    val steps = miniTasks.mapIndexed { idx, s ->
                        MiniTask(
                            id = nextMiniId++,
                            todoItemId = todoId,
                            title = s.title,
                            estimatedMinutes = s.estimatedMinutes,
                            sortOrder = idx
                        )
                    }
                    todo.copy(miniTasks = steps, breakdownSource = source, isCompleted = false)
                }
            }
        }

        override suspend fun deleteTodo(todoId: Long) {
            items.value = items.value.filterNot { it.id == todoId }
        }
    }
}
