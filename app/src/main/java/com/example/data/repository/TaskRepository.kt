package com.example.data.repository

import com.example.data.db.TaskDao
import com.example.data.model.Task
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()
    val currentFocusTask: Flow<Task?> = taskDao.getCurrentFocusTask()

    suspend fun insertTask(task: Task): Long = taskDao.insertTask(task)

    suspend fun insertTasks(tasks: List<Task>) = taskDao.insertTasks(tasks)

    suspend fun updateTask(task: Task) = taskDao.updateTask(task)

    suspend fun setCurrentFocus(taskId: Long) = taskDao.setCurrentFocus(taskId)

    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)
}
