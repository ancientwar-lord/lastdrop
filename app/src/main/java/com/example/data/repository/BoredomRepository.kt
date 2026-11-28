package com.example.data.repository

import com.example.data.db.BoredomDao
import com.example.data.model.BoredomActivity
import kotlinx.coroutines.flow.Flow

class BoredomRepository(private val boredomDao: BoredomDao) {
    val allActivities: Flow<List<BoredomActivity>> = boredomDao.getAllActivities()

    fun getActivitiesForDuration(maxMinutes: Int): Flow<List<BoredomActivity>> =
        boredomDao.getActivitiesForDuration(maxMinutes)

    suspend fun insertActivity(activity: BoredomActivity): Long = boredomDao.insertActivity(activity)

    suspend fun insertActivities(activities: List<BoredomActivity>) = boredomDao.insertActivities(activities)

    suspend fun updateActivity(activity: BoredomActivity) = boredomDao.updateActivity(activity)

    suspend fun deleteActivity(activity: BoredomActivity) = boredomDao.deleteActivity(activity)
}
