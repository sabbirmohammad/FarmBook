package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.Note
import com.farmbook.app.domain.model.OwnerType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

interface FarmRepository {
    fun observePrimaryFarm(): Flow<Farm?>
    suspend fun getPrimaryFarm(): Farm?
    suspend fun saveFarm(farm: Farm)

    fun observeAllProjects(): Flow<List<Project>>
    fun observeProject(projectId: String): Flow<Project?>
    suspend fun getProject(projectId: String): Project?
    suspend fun saveProject(project: Project)
    suspend fun deleteProject(projectId: String)

    fun observeAllTasks(): Flow<List<TaskItem>>
    fun observeProjectTasks(projectId: String): Flow<List<TaskItem>>
    suspend fun saveTask(task: TaskItem)
    suspend fun updateTaskStatus(taskId: String, status: TaskStatus)
    suspend fun deleteTask(taskId: String)

    fun observeNotes(ownerType: OwnerType, ownerId: String): Flow<List<Note>>
    suspend fun saveNote(note: Note)
}
