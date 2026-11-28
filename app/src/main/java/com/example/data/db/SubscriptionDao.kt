package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AppNotificationEntity
import com.example.data.model.CreditTransactionEntity
import com.example.data.model.CycleEntity
import com.example.data.model.PlanEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.QuotaEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.VisibilityState
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    // Providers
    @Query("SELECT * FROM providers ORDER BY id ASC")
    fun getAllProviders(): Flow<List<ProviderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProvider(provider: ProviderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProviders(providers: List<ProviderEntity>): List<Long>

    @Delete
    suspend fun deleteProvider(provider: ProviderEntity)

    // Plans
    @Query("SELECT * FROM plans ORDER BY id ASC")
    fun getAllPlans(): Flow<List<PlanEntity>>

    @Query("SELECT * FROM plans WHERE providerId = :providerId")
    fun getPlansForProvider(providerId: Long): Flow<List<PlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: PlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlans(plans: List<PlanEntity>): List<Long>

    @Delete
    suspend fun deletePlan(plan: PlanEntity)

    // Services
    @Query("SELECT * FROM services ORDER BY displayOrder ASC, id ASC")
    fun getAllServices(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services WHERE planId = :planId ORDER BY displayOrder ASC")
    fun getServicesForPlan(planId: Long): Flow<List<ServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: ServiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServices(services: List<ServiceEntity>): List<Long>

    @Update
    suspend fun updateService(service: ServiceEntity)

    @Query("UPDATE services SET visibility = :visibility WHERE id = :serviceId")
    suspend fun updateServiceVisibility(serviceId: Long, visibility: VisibilityState)

    @Query("UPDATE services SET trackingEnabled = :tracking WHERE id = :serviceId")
    suspend fun updateServiceTracking(serviceId: Long, tracking: Boolean)

    @Query("UPDATE services SET displayOrder = :order WHERE id = :serviceId")
    suspend fun updateServiceOrder(serviceId: Long, order: Int)

    @Delete
    suspend fun deleteService(service: ServiceEntity)

    // Quotas
    @Query("SELECT * FROM quotas ORDER BY id ASC")
    fun getAllQuotas(): Flow<List<QuotaEntity>>

    @Query("SELECT * FROM quotas ORDER BY id ASC")
    suspend fun getAllQuotasList(): List<QuotaEntity>

    @Query("SELECT * FROM quotas WHERE serviceId = :serviceId")
    fun getQuotasForService(serviceId: Long): Flow<List<QuotaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuota(quota: QuotaEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotas(quotas: List<QuotaEntity>): List<Long>

    @Update
    suspend fun updateQuota(quota: QuotaEntity)

    @Query("UPDATE quotas SET isMarkedUsed = :isMarkedUsed WHERE id = :quotaId")
    suspend fun updateQuotaMarkedUsed(quotaId: Long, isMarkedUsed: Boolean)

    @Delete
    suspend fun deleteQuota(quota: QuotaEntity)

    // Cycles
    @Query("SELECT * FROM cycles ORDER BY expectedEndEpochMs DESC")
    fun getAllCycles(): Flow<List<CycleEntity>>

    @Query("SELECT * FROM cycles WHERE quotaId = :quotaId ORDER BY expectedEndEpochMs DESC")
    fun getCyclesForQuota(quotaId: Long): Flow<List<CycleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: CycleEntity): Long

    // Credit Transactions
    @Query("SELECT * FROM credit_transactions ORDER BY timestampEpochMs DESC")
    fun getAllCreditTransactions(): Flow<List<CreditTransactionEntity>>

    @Query("SELECT * FROM credit_transactions WHERE quotaId = :quotaId ORDER BY timestampEpochMs DESC")
    fun getTransactionsForQuota(quotaId: Long): Flow<List<CreditTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransaction(transaction: CreditTransactionEntity): Long

    // Notifications
    @Query("SELECT * FROM app_notifications ORDER BY timestampEpochMs DESC")
    fun getAllNotifications(): Flow<List<AppNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity): Long

    @Query("UPDATE app_notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationAsRead(notificationId: Long)

    @Query("DELETE FROM app_notifications WHERE id = :notificationId")
    suspend fun deleteNotification(notificationId: Long)

    @Query("DELETE FROM app_notifications")
    suspend fun clearAllNotifications()
}
