package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val logoKey: String = "google",
    val description: String = ""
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
    val name: String,
    val templateId: String,
    val templateVersion: Int = 1,
    val description: String = "",
    val isCustom: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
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
    val trackingEnabled: Boolean = true,
    val visibility: VisibilityState = VisibilityState.SHOW,
    val displayOrder: Int = 0,
    val notificationsEnabled: Boolean = true,
    val notes: String = ""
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
    val totalLimit: Double = 100.0,
    val unit: String = "%",
    val usedAmount: Double = 0.0,
    val cycleDurationHours: Double = 5.0,
    val referenceStartEpochMs: Long = System.currentTimeMillis(),
    val expectedEndEpochMs: Long = System.currentTimeMillis() + (5 * 3600 * 1000),
    val actualFinishedEpochMs: Long? = null,
    val status: CycleStatus = CycleStatus.ACTIVE,
    val verificationStatus: VerificationStatus = VerificationStatus.VERIFIED,
    val isTrackingEnabled: Boolean = true,
    val isMarkedUsed: Boolean = false
)

@Entity(
    tableName = "cycles",
    foreignKeys = [
        ForeignKey(
            entity = QuotaEntity::class,
            parentColumns = ["id"],
            childColumns = ["quotaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("quotaId")]
)
data class CycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotaId: Long,
    val serviceName: String,
    val quotaName: String,
    val cycleNumber: Int = 1,
    val startEpochMs: Long,
    val expectedEndEpochMs: Long,
    val actualFinishedEpochMs: Long? = null,
    val usedAmount: Double,
    val totalLimit: Double,
    val status: CycleStatus = CycleStatus.FINISHED,
    val notes: String = ""
)

@Entity(
    tableName = "credit_transactions",
    foreignKeys = [
        ForeignKey(
            entity = QuotaEntity::class,
            parentColumns = ["id"],
            childColumns = ["quotaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("quotaId")]
)
data class CreditTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotaId: Long,
    val serviceName: String,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val amount: Double, // e.g. -20.0 or +100.0
    val source: CreditSource = CreditSource.INCLUDED,
    val balanceAfter: Double,
    val description: String = ""
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotaId: Long? = null,
    val serviceName: String,
    val title: String,
    val message: String,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isActionable: Boolean = false
)
