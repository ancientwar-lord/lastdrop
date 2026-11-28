package com.example.data.repository

import com.example.data.db.ToolDao
import com.example.data.model.SubscriptionTool
import kotlinx.coroutines.flow.Flow

class ToolRepository(private val toolDao: ToolDao) {
    val allTools: Flow<List<SubscriptionTool>> = toolDao.getAllTools()

    suspend fun getToolById(id: Long): SubscriptionTool? = toolDao.getToolById(id)

    suspend fun insertTool(tool: SubscriptionTool): Long = toolDao.insertTool(tool)

    suspend fun insertTools(tools: List<SubscriptionTool>) = toolDao.insertTools(tools)

    suspend fun updateTool(tool: SubscriptionTool) = toolDao.updateTool(tool)

    suspend fun updateToolUsageState(id: Long, isUsed: Boolean) = toolDao.updateToolUsageState(id, isUsed)

    suspend fun resetToolCycle(id: Long, nextResetTime: Long, isUsed: Boolean = false) =
        toolDao.resetToolCycle(id, nextResetTime, isUsed)

    suspend fun deleteTool(tool: SubscriptionTool) = toolDao.deleteTool(tool)
}
