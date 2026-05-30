package com.michael.smoothmo.domain.repository

import com.michael.smoothmo.domain.model.VideoJob
import com.michael.smoothmo.domain.model.JobStatus
import com.michael.smoothmo.domain.model.VideoMetadata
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
