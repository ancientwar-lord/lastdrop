package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quick_notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val content: String,
    val url: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false
)
