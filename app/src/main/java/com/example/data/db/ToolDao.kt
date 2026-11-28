package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.SubscriptionTool
import kotlinx.coroutines.flow.Flow

@Dao
interface ToolDao {
    @Query("SELECT * FROM subscription_tools ORDER BY isUsed ASC, name ASC")
    fun getAllTools(): Flow<List<SubscriptionTool>>

    @Query("SELECT * FROM subscription_tools WHERE id = :id")
    suspend fun getToolById(id: Long): SubscriptionTool?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTool(tool: SubscriptionTool): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTools(tools: List<SubscriptionTool>)

    @Update
    suspend fun updateTool(tool: SubscriptionTool)

    @Query("UPDATE subscription_tools SET isUsed = :isUsed WHERE id = :id")
    suspend fun updateToolUsageState(id: Long, isUsed: Boolean)

    @Query("UPDATE subscription_tools SET resetTime = :nextResetTime, isUsed = :isUsed WHERE id = :id")
    suspend fun resetToolCycle(id: Long, nextResetTime: Long, isUsed: Boolean = false)

    @Delete
    suspend fun deleteTool(tool: SubscriptionTool)
}
