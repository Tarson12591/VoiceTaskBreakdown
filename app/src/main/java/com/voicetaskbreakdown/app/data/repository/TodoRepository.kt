package com.voicetaskbreakdown.app.data.repository

import com.voicetaskbreakdown.app.data.local.MiniTaskEntity
import com.voicetaskbreakdown.app.data.local.TodoDao
import com.voicetaskbreakdown.app.data.local.TodoItemEntity
import com.voicetaskbreakdown.app.data.local.TodoWithMiniTasks
import com.voicetaskbreakdown.app.domain.model.BreakdownSource
import com.voicetaskbreakdown.app.domain.model.MiniTask
import com.voicetaskbreakdown.app.domain.model.MiniTaskSuggestion
import com.voicetaskbreakdown.app.domain.model.TodoItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

interface TodoRepository {
    fun observeTodos(): Flow<List<TodoItem>>
    suspend fun getTodoById(todoId: Long): TodoItem?
    suspend fun createTodoWithMiniTasks(
        title: String,
        rawSpokenInput: String,
        deadline: LocalDate?,
        source: BreakdownSource,
        miniTasks: List<MiniTaskSuggestion>
    ): Long
    suspend fun updateDeadline(todoId: Long, deadline: LocalDate?)
    suspend fun toggleMiniTask(todoId: Long, miniTaskId: Long)
    suspend fun addMiniTask(todoId: Long, title: String, estimatedMinutes: Int = 15)
    suspend fun deleteMiniTask(todoId: Long, miniTaskId: Long)
    suspend fun replaceMiniTasks(todoId: Long, miniTasks: List<MiniTaskSuggestion>, source: BreakdownSource)
    suspend fun deleteTodo(todoId: Long)
}

class RoomTodoRepository(
    private val dao: TodoDao
) : TodoRepository {

    override fun observeTodos(): Flow<List<TodoItem>> =
        dao.observeAllWithMiniTasks().map { records -> records.map { mapRecordToDomain(it) } }

    override suspend fun getTodoById(todoId: Long): TodoItem? =
        dao.getByIdWithMiniTasks(todoId)?.let { mapRecordToDomain(it) }

    override suspend fun createTodoWithMiniTasks(
        title: String,
        rawSpokenInput: String,
        deadline: LocalDate?,
        source: BreakdownSource,
        miniTasks: List<MiniTaskSuggestion>
    ): Long {
        val parent = TodoItemEntity(
            title = title,
            rawSpokenInput = rawSpokenInput,
            deadlineEpochDay = deadline?.toEpochDay(),
            createdAtEpochMillis = System.currentTimeMillis(),
            breakdownSource = source.name,
            isCompleted = false
        )
        val children = miniTasks.mapIndexed { idx, step ->
            MiniTaskEntity(
                todoItemId = 0L,
                title = step.title,
                estimatedMinutes = step.estimatedMinutes,
                isCompleted = false,
                sortOrder = idx
            )
        }
        return dao.insertTodoWithMiniTasks(parent, children)
    }

    override suspend fun updateDeadline(todoId: Long, deadline: LocalDate?) {
        dao.updateDeadline(todoId, deadline?.toEpochDay())
    }

    override suspend fun toggleMiniTask(todoId: Long, miniTaskId: Long) {
        val record = dao.getByIdWithMiniTasks(todoId) ?: return
        val existing = record.miniTasks.find { it.id == miniTaskId } ?: return
        val flipped = !existing.isCompleted
        dao.updateMiniTaskCompleted(miniTaskId, flipped)

        val parentDone = record.miniTasks.all { item ->
            if (item.id == miniTaskId) flipped else item.isCompleted
        }
        dao.updateTodoCompleted(todoId, parentDone)
    }

    override suspend fun addMiniTask(todoId: Long, title: String, estimatedMinutes: Int) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val record = dao.getByIdWithMiniTasks(todoId) ?: return
        val order = (record.miniTasks.maxOfOrNull { it.sortOrder } ?: -1) + 1
        dao.insertMiniTask(
            MiniTaskEntity(
                todoItemId = todoId,
                title = trimmed,
                estimatedMinutes = estimatedMinutes.coerceIn(5, 240),
                isCompleted = false,
                sortOrder = order
            )
        )
        dao.updateTodoCompleted(todoId, false)
    }

    override suspend fun deleteMiniTask(todoId: Long, miniTaskId: Long) {
        dao.deleteMiniTaskById(miniTaskId)
        val refreshed = dao.getByIdWithMiniTasks(todoId) ?: return
        val parentDone = refreshed.miniTasks.isNotEmpty() && refreshed.miniTasks.all { it.isCompleted }
        dao.updateTodoCompleted(todoId, parentDone)
    }

    override suspend fun replaceMiniTasks(
        todoId: Long,
        miniTasks: List<MiniTaskSuggestion>,
        source: BreakdownSource
    ) {
        val children = miniTasks.mapIndexed { idx, step ->
            MiniTaskEntity(
                todoItemId = todoId,
                title = step.title,
                estimatedMinutes = step.estimatedMinutes,
                isCompleted = false,
                sortOrder = idx
            )
        }
        dao.replaceMiniTasks(todoId, children, source.name)
    }

    override suspend fun deleteTodo(todoId: Long) {
        dao.deleteTodoItemById(todoId)
    }

    private fun mapRecordToDomain(record: TodoWithMiniTasks): TodoItem {
        val breakdownSrc = runCatching { BreakdownSource.valueOf(record.todoItem.breakdownSource) }
            .getOrDefault(BreakdownSource.ON_DEVICE)
        return TodoItem(
            id = record.todoItem.id,
            title = record.todoItem.title,
            rawSpokenInput = record.todoItem.rawSpokenInput,
            deadline = record.todoItem.deadlineEpochDay?.let { LocalDate.ofEpochDay(it) },
            createdAtEpochMillis = record.todoItem.createdAtEpochMillis,
            breakdownSource = breakdownSrc,
            isCompleted = record.todoItem.isCompleted,
            miniTasks = record.miniTasks
                .sortedBy { it.sortOrder }
                .map { step ->
                    MiniTask(
                        id = step.id,
                        todoItemId = step.todoItemId,
                        title = step.title,
                        estimatedMinutes = step.estimatedMinutes,
                        isCompleted = step.isCompleted,
                        sortOrder = step.sortOrder
                    )
                }
        )
    }
}
