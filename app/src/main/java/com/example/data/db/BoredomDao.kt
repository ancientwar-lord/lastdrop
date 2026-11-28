package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BoredomActivity
import kotlinx.coroutines.flow.Flow

@Dao
interface BoredomDao {
    @Query("SELECT * FROM boredom_activities ORDER BY title ASC")
    fun getAllActivities(): Flow<List<BoredomActivity>>

    @Query("SELECT * FROM boredom_activities WHERE durationMinutes <= :maxMinutes ORDER BY durationMinutes DESC")
    fun getActivitiesForDuration(maxMinutes: Int): Flow<List<BoredomActivity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: BoredomActivity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<BoredomActivity>)

    @Update
    suspend fun updateActivity(activity: BoredomActivity)

    @Delete
    suspend fun deleteActivity(activity: BoredomActivity)
}
