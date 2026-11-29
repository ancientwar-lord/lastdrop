package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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

    // Plans
    @Query("SELECT * FROM plans ORDER BY id ASC")
    fun getAllPlans(): Flow<List<PlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: PlanEntity): Long

    @Delete
    suspend fun deletePlan(plan: PlanEntity)

    // Services
    @Query("SELECT * FROM services ORDER BY displayOrder ASC, id ASC")
    fun getAllServices(): Flow<List<ServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: ServiceEntity): Long

    @Query("UPDATE services SET visibility = :visibility WHERE id = :serviceId")
    suspend fun updateServiceVisibility(serviceId: Long, visibility: VisibilityState)

    @Query("UPDATE services SET trackingEnabled = :tracking WHERE id = :serviceId")
    suspend fun updateServiceTracking(serviceId: Long, tracking: Boolean)

    @Delete
    suspend fun deleteService(service: ServiceEntity)

    // Quotas
    @Query("SELECT * FROM quotas ORDER BY id ASC")
    fun getAllQuotas(): Flow<List<QuotaEntity>>

    @Query("SELECT * FROM quotas ORDER BY id ASC")
    suspend fun getAllQuotasList(): List<QuotaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuota(quota: QuotaEntity): Long

    @Update
    suspend fun updateQuota(quota: QuotaEntity)

    @Query("UPDATE quotas SET isMarkedUsed = :isMarkedUsed WHERE id = :quotaId")
    suspend fun updateQuotaMarkedUsed(quotaId: Long, isMarkedUsed: Boolean)

    // Cycles
    @Query("SELECT * FROM cycles ORDER BY expectedEndEpochMs DESC")
    fun getAllCycles(): Flow<List<CycleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: CycleEntity): Long

    // Credit Transactions
    @Query("SELECT * FROM credit_transactions ORDER BY timestampEpochMs DESC")
    fun getAllCreditTransactions(): Flow<List<CreditTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransaction(transaction: CreditTransactionEntity): Long
}
