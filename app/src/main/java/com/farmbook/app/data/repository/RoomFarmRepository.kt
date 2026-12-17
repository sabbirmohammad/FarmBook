package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.FarmDao
import com.farmbook.app.data.local.dao.TaskNoteDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.Note
import com.farmbook.app.domain.model.OwnerType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskStatus
import com.farmbook.app.domain.repository.FarmRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomFarmRepository @Inject constructor(private val farmDao: FarmDao, private val taskNoteDao: TaskNoteDao) :
    FarmRepository {

    override fun observePrimaryFarm(): Flow<Farm?> = farmDao.observePrimaryFarm().map { it?.toDomain() }

    override suspend fun getPrimaryFarm(): Farm? = farmDao.getPrimaryFarm()?.toDomain()

    override suspend fun saveFarm(farm: Farm) {
        farmDao.upsertFarm(farm.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeAllProjects(): Flow<List<Project>> =
        farmDao.observeAllProjects().map { list -> list.map { it.toDomain() } }

    override fun observeProject(projectId: String): Flow<Project?> =
        farmDao.observeProject(projectId).map { it?.toDomain() }

    override suspend fun getProject(projectId: String): Project? = farmDao.getProject(projectId)?.toDomain()

    override suspend fun saveProject(project: Project) {
        farmDao.upsertProject(project.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteProject(projectId: String) {
        farmDao.softDeleteProject(projectId, System.currentTimeMillis())
    }

    override fun observeAllTasks(): Flow<List<TaskItem>> =
        taskNoteDao.observeAllTasks().map { list -> list.map { it.toDomain() } }

    override fun observeProjectTasks(projectId: String): Flow<List<TaskItem>> =
        taskNoteDao.observeProjectTasks(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveTask(task: TaskItem) {
        taskNoteDao.upsertTask(task.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun updateTaskStatus(taskId: String, status: TaskStatus) {
        taskNoteDao.updateTaskStatus(taskId, status, System.currentTimeMillis())
    }

    override suspend fun deleteTask(taskId: String) {
        taskNoteDao.softDeleteTask(taskId, System.currentTimeMillis())
    }

    override fun observeNotes(ownerType: OwnerType, ownerId: String): Flow<List<Note>> =
        taskNoteDao.observeNotes(ownerType, ownerId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveNote(note: Note) {
        taskNoteDao.upsertNote(note.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }
}
