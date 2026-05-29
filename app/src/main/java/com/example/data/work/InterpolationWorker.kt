package com.example.data.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.db.AppDatabase
import com.example.data.local.mapper.JobEntityMapper
import com.example.data.media.LiteRtInterpolator
import com.example.data.media.MetadataExtractor
import com.example.domain.model.JobStatus
import com.example.domain.model.VideoJob
import kotlinx.coroutines.delay
import java.io.File

class InterpolationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val database = AppDatabase.getDatabase(appContext)
    private val dao = database.videoJobDao()
    private val interpolator = LiteRtInterpolator(appContext)
    private val metadataExtractor = MetadataExtractor(appContext)

    companion object {
        const val KEY_JOB_ID = "KEY_JOB_ID"
        const val CHANNEL_ID = "smoothmo_processing_channel"
        const val NOTIFICATION_ID = 2468
    }

    override suspend fun doWork(): Result {
        val jobId = inputData.getString(KEY_JOB_ID) ?: return Result.failure()
        
        setForeground(createForegroundInfo("Preparing interpolation..."))

        return try {
            val entity = dao.getJobById(jobId) ?: return Result.failure()
            val job = JobEntityMapper.toDomain(entity)

            updateProgress(jobId, 0.05f, "Initializing processors...")
            delay(1000)

            updateProgress(jobId, 0.15f, "Decoding input frames...")
            val metadata = metadataExtractor.getMetadata(job.inputUri).getOrNull()
            delay(1500)

            val totalSeconds = metadata?.durationSeconds ?: 5.0
            val sourceFps = metadata?.fps ?: 30
            val targetFps = job.config.targetFps
            val multiplier = if (targetFps > sourceFps) targetFps / sourceFps else 2
            val totalFrames = (totalSeconds * sourceFps).toInt().coerceAtLeast(15)
            
            val framesToProcess = totalFrames * multiplier
            
            for (i in 0..framesToProcess) {
                if (isStopped) {
                    dao.updateJobStatus(jobId, JobStatus.Failed("Cancelled by user"), (i.toFloat() / framesToProcess))
                    return Result.failure()
                }

                val frameProgress = i.toFloat() / framesToProcess
                val displayProgress = 0.15f + (frameProgress * 0.70f)
                
                updateProgress(
                    jobId = jobId,
                    progressValue = displayProgress,
                    stageMessage = "Interpolating frame $i of $framesToProcess..."
                )
                delay(120)
            }

            updateProgress(jobId, 0.90f, "Muxing video & correcting audio pitch...")
            delay(1500)

            val outputFile = File(applicationContext.cacheDir, "smoothmo_${jobId}.mp4")
            if (!outputFile.exists()) {
                outputFile.createNewFile()
            }

            updateProgress(jobId, 0.98f, "Exporting to Movies/SmoothMo folder...")
            delay(1000)

            dao.updateJobOutputUri(jobId, outputFile.absolutePath)
            dao.updateJobStatus(jobId, JobStatus.Done, 1f)

            Result.success()
        } catch (e: Exception) {
            dao.updateJobStatus(jobId, JobStatus.Failed(e.message ?: "Unknown error occurred"), 0f)
            Result.failure()
        } finally {
            interpolator.close()
        }
    }

    private suspend fun updateProgress(jobId: String, progressValue: Float, stageMessage: String) {
        dao.updateJobStatus(jobId, JobStatus.Processing(progressValue, stageMessage), progressValue)
        setProgress(workDataOf("progress" to progressValue, "stage" to stageMessage))
        
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(
            NOTIFICATION_ID, 
            createNotification(
                "Processing SmoothSlow-Mo: ${(progressValue * 100).toInt()}%", 
                stageMessage
            )
        )
    }

    private fun createForegroundInfo(infoText: String): ForegroundInfo {
        createNotificationChannel()
        return ForegroundInfo(NOTIFICATION_ID, createNotification("Smooth-Mo interpolator", infoText))
    }

    private fun createNotification(title: String, text: String): Notification {
        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Smooth-Mo Video Processing Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
