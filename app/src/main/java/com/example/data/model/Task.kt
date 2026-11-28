package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Deep Work", // "Deep Work", "Break", "Work", "Meeting", "Personal"
    val startTime: String = "09:00",
    val endTime: String = "10:30",
    val durationMinutes: Int = 90,
    val isCompleted: Boolean = false,
    val isCurrentFocus: Boolean = false,
    val priority: Int = 1
)
