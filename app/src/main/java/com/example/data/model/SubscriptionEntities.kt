package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(
    tableName = "plans",
    foreignKeys = [
        ForeignKey(
            entity = ProviderEntity::class,
            parentColumns = ["id"],
            childColumns = ["providerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("providerId")]
)
data class PlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val name: String
)

@Entity(
    tableName = "services",
    foreignKeys = [
        ForeignKey(
            entity = PlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId")]
)
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val name: String,
    val category: String = "AI & LLM",
    val visibility: VisibilityState = VisibilityState.HIDDEN,
    val displayOrder: Int = 0
)

@Entity(
    tableName = "quotas",
    foreignKeys = [
        ForeignKey(
            entity = ServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("serviceId")]
)
data class QuotaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: Long,
    val name: String,
    val quotaType: QuotaType,
    val cycleDurationHours: Double = 5.0,
    val referenceStartEpochMs: Long = System.currentTimeMillis(),
    val expectedEndEpochMs: Long = System.currentTimeMillis() + (5 * 3600 * 1000L),
    val isMarkedUsed: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 30,
    val userNote: String = "",
    val reminderTriggeredForCycleEndMs: Long = 0L
)
