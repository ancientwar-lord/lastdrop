package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "boredom_activities")
data class BoredomActivity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Micro-Learning", // "Micro-Learning", "Hobby", "Creative Pursuit", "Physical", "Mindfulness"
    val durationMinutes: Int = 15,
    val description: String = "",
    val tags: String = "Quick, High Focus",
    val completedCount: Int = 0,
    val isFavorite: Boolean = false
)
