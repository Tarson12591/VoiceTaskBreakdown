package com.voicetaskbreakdown.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {

    @Transaction
    @Query(
        """
        SELECT * FROM todo_items
        ORDER BY
            CASE WHEN deadlineEpochDay IS NULL THEN 1 ELSE 0 END ASC,
            deadlineEpochDay ASC,
            createdAtEpochMillis DESC
        """
    )
    fun observeAllWithMiniTasks(): Flow<List<TodoWithMiniTasks>>

    @Transaction
    @Query("SELECT * FROM todo_items WHERE id = :todoId")
    suspend fun getByIdWithMiniTasks(todoId: Long): TodoWithMiniTasks?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTodoItem(item: TodoItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMiniTasks(miniTasks: List<MiniTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMiniTask(miniTask: MiniTaskEntity): Long

    @Query("UPDATE todo_items SET deadlineEpochDay = :deadlineEpochDay WHERE id = :todoId")
    suspend fun updateDeadline(todoId: Long, deadlineEpochDay: Long?)

    @Query("UPDATE todo_items SET isCompleted = :isCompleted WHERE id = :todoId")
    suspend fun updateTodoCompleted(todoId: Long, isCompleted: Boolean)

    @Query("UPDATE todo_items SET breakdownSource = :source WHERE id = :todoId")
    suspend fun updateBreakdownSource(todoId: Long, source: String)

    @Query("UPDATE mini_tasks SET isCompleted = :isCompleted WHERE id = :miniTaskId")
    suspend fun updateMiniTaskCompleted(miniTaskId: Long, isCompleted: Boolean)

    @Query("DELETE FROM mini_tasks WHERE todoItemId = :todoId")
    suspend fun deleteMiniTasksForTodo(todoId: Long)

    @Query("DELETE FROM mini_tasks WHERE id = :miniTaskId")
    suspend fun deleteMiniTaskById(miniTaskId: Long)

    @Query("DELETE FROM todo_items WHERE id = :todoId")
    suspend fun deleteTodoItemById(todoId: Long)

    @Transaction
    suspend fun insertTodoWithMiniTasks(
        todo: TodoItemEntity,
        miniTasks: List<MiniTaskEntity>
    ): Long {
        val id = insertTodoItem(todo)
        if (miniTasks.isNotEmpty()) {
            insertMiniTasks(miniTasks.map { it.copy(todoItemId = id) })
        }
        return id
    }

    @Transaction
    suspend fun replaceMiniTasks(
        todoId: Long,
        newMiniTasks: List<MiniTaskEntity>,
        source: String
    ) {
        deleteMiniTasksForTodo(todoId)
        insertMiniTasks(newMiniTasks.map { it.copy(todoItemId = todoId) })
        updateBreakdownSource(todoId, source)
        updateTodoCompleted(todoId, false)
    }
}
