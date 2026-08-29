package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Priority {
    LOW,
    MEDIUM,
    HIGH
}

enum class Category {
    WORK,
    PERSONAL,
    SHOPPING,
    HEALTH,
    GENERAL
}

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val category: Category = Category.GENERAL,
    val isCompleted: Boolean = false,
    val dueDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
