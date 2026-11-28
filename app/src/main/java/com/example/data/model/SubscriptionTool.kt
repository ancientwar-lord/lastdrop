package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscription_tools")
data class SubscriptionTool(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconName: String = "auto_awesome",
    val category: String = "AI & Code",
    val resetTime: Long, // timestamp in epoch milliseconds for next reset
    val cycleType: CycleType = CycleType.DAILY,
    val isUsed: Boolean = false,
    val dailyResetHour: Int = 0, // 0-23
    val dailyResetMinute: Int = 0, // 0-59
    val monthlyCost: Double = 20.0,
    val quotaDescription: String = "Daily limit reset",
    val notes: String = ""
)
