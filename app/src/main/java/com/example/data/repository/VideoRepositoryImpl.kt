package com.example.data.repository

import com.example.data.local.db.VideoJobDao
import com.example.data.local.mapper.JobEntityMapper
import com.example.domain.model.JobStatus
import com.example.domain.model.VideoJob
import com.example.domain.repository.VideoRepository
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
