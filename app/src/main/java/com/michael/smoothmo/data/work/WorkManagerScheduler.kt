package com.michael.smoothmo.data.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.michael.smoothmo.domain.repository.JobScheduler
import java.util.concurrent.TimeUnit

class WorkManagerScheduler(private val context: Context) : JobScheduler {
    private val workManager = WorkManager.getInstance(context)

    override fun scheduleJob(jobId: String) {
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<InterpolationWorker>()
            .setInputData(workDataOf(InterpolationWorker.KEY_JOB_ID to jobId))
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(jobId)
            .build()

        workManager.enqueueUniqueWork(
            jobId,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    override fun cancelJob(jobId: String) {
        workManager.cancelAllWorkByTag(jobId)
    }
}
