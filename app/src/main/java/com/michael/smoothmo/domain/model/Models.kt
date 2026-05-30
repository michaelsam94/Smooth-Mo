package com.michael.smoothmo.domain.model

data class VideoJob(
    val id: String,
    val inputUri: String,
    val outputUri: String?,
    val config: InterpolationConfig,
    val status: JobStatus,
    val progress: Float,
    val timestamp: Long = System.currentTimeMillis()
)

data class InterpolationConfig(
    val targetFps: Int = 60,
    val slowMoEnabled: Boolean = false,
    val slowMoFactor: Float = 2.0f,
    val pitchCorrection: Boolean = true,
    val algorithm: String = "RIFE-Mobile"
)

sealed class JobStatus {
    object Queued : JobStatus()
    data class Processing(val progress: Float, val stage: String = "Initializing") : JobStatus()
    object Done : JobStatus()
    data class Failed(val error: String) : JobStatus()
}

data class VideoMetadata(
    val inputUri: String,
    val durationSeconds: Double,
    val fps: Int,
    val width: Int,
    val height: Int,
    val hasAudio: Boolean,
    val codec: String = "mp4"
)
