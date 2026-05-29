package com.example.domain.repository

import com.example.domain.model.VideoJob
import com.example.domain.model.JobStatus
import com.example.domain.model.VideoMetadata
import kotlinx.coroutines.flow.Flow

interface VideoRepository {
    fun getAllJobs(): Flow<List<VideoJob>>
    suspend fun getJobById(id: String): VideoJob?
    suspend fun insertJob(job: VideoJob)
    suspend fun updateJobStatus(id: String, status: JobStatus, progress: Float = 0f)
    suspend fun updateJobOutputUri(id: String, outputUri: String)
    suspend fun deleteJobById(id: String)
}

interface MediaRepository {
    suspend fun getVideoMetadata(uri: String): Result<VideoMetadata>
    suspend fun exportToGallery(videoPath: String, displayName: String): Result<String>
}

interface JobScheduler {
    fun scheduleJob(jobId: String)
    fun cancelJob(jobId: String)
}
