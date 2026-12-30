package com.voicetaskbreakdown.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "todo_items")
data class TodoItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val rawSpokenInput: String,
    val deadlineEpochDay: Long?,
    val createdAtEpochMillis: Long,
    val breakdownSource: String,
    val isCompleted: Boolean
)

@Entity(
    tableName = "mini_tasks",
    foreignKeys = [
        ForeignKey(
            entity = TodoItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["todoItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["todoItemId"])]
)
data class MiniTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val todoItemId: Long,
    val title: String,
    val estimatedMinutes: Int,
    val isCompleted: Boolean,
    val sortOrder: Int
)

data class TodoWithMiniTasks(
    @Embedded
    val todoItem: TodoItemEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "todoItemId"
    )
    val miniTasks: List<MiniTaskEntity>
)
