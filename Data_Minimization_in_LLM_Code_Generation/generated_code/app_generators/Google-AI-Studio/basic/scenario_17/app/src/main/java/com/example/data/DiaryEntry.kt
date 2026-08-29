package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diary_entries")
data class DiaryEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val dateString: String,
    val moodTag: String? = null,
    val moodEmoji: String? = null,
    val tags: String? = null,
    val isFavorite: Boolean = false
)
