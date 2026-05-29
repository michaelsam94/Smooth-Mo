package com.example.domain.usecase

import com.example.domain.model.VideoJob
import com.example.domain.model.InterpolationConfig
import com.example.domain.model.JobStatus
import com.example.domain.model.VideoMetadata
import com.example.domain.repository.VideoRepository
import com.example.domain.repository.MediaRepository
import com.example.domain.repository.JobScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class EnqueueJobUseCase(
    private val videoRepository: VideoRepository,
    private val jobScheduler: JobScheduler
) {
    suspend operator fun invoke(inputUri: String, config: InterpolationConfig): Result<VideoJob> {
        return runCatching {
            val jobId = UUID.randomUUID().toString()
            val job = VideoJob(
                id = jobId,
                inputUri = inputUri,
                outputUri = null,
                config = config,
                status = JobStatus.Queued,
                progress = 0f
            )
            videoRepository.insertJob(job)
            jobScheduler.scheduleJob(jobId)
            job
        }
    }
}

class GetJobListUseCase(private val videoRepository: VideoRepository) {
    operator fun invoke(): Flow<List<VideoJob>> = videoRepository.getAllJobs()
}

class CancelJobUseCase(
    private val videoRepository: VideoRepository,
    private val jobScheduler: JobScheduler
) {
    suspend operator fun invoke(jobId: String): Result<Unit> {
        return runCatching {
            jobScheduler.cancelJob(jobId)
            videoRepository.updateJobStatus(jobId, JobStatus.Failed("Cancelled by user"), 0f)
        }
    }
}

class GetVideoMetadataUseCase(private val mediaRepository: MediaRepository) {
    suspend operator fun invoke(uri: String): Result<VideoMetadata> {
        return mediaRepository.getVideoMetadata(uri)
    }
}

class ObserveJobProgressUseCase(private val videoRepository: VideoRepository) {
    operator fun invoke(jobId: String): Flow<VideoJob?> {
        return videoRepository.getAllJobs().map { list ->
            list.find { it.id == jobId }
        }
    }
}
