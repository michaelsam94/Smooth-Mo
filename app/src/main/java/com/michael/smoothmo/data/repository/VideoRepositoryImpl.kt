package com.michael.smoothmo.data.repository

import com.michael.smoothmo.data.local.db.VideoJobDao
import com.michael.smoothmo.data.local.mapper.JobEntityMapper
import com.michael.smoothmo.domain.model.JobStatus
import com.michael.smoothmo.domain.model.VideoJob
import com.michael.smoothmo.domain.repository.VideoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class VideoRepositoryImpl(private val videoJobDao: VideoJobDao) : VideoRepository {
    override fun getAllJobs(): Flow<List<VideoJob>> {
        return videoJobDao.getAllJobs().map { list ->
            list.map { JobEntityMapper.toDomain(it) }
        }
    }

    override suspend fun getJobById(id: String): VideoJob? {
        return videoJobDao.getJobById(id)?.let { JobEntityMapper.toDomain(it) }
    }

    override suspend fun insertJob(job: VideoJob) {
        videoJobDao.insertJob(JobEntityMapper.toEntity(job))
    }

    override suspend fun updateJobStatus(id: String, status: JobStatus, progress: Float) {
        videoJobDao.updateJobStatus(id, status, progress)
    }

    override suspend fun updateJobOutputUri(id: String, outputUri: String) {
        videoJobDao.updateJobOutputUri(id, outputUri)
    }

    override suspend fun deleteJobById(id: String) {
        videoJobDao.deleteJobById(id)
    }
}
