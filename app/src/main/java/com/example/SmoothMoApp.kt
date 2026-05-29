package com.example

import android.app.Application
import com.example.data.local.db.AppDatabase
import com.example.data.media.MetadataExtractor
import com.example.data.repository.MediaRepositoryImpl
import com.example.data.repository.VideoRepositoryImpl
import com.example.data.work.WorkManagerScheduler
import com.example.domain.usecase.CancelJobUseCase
import com.example.domain.usecase.EnqueueJobUseCase
import com.example.domain.usecase.GetJobListUseCase
import com.example.domain.usecase.GetVideoMetadataUseCase
import com.example.domain.usecase.ObserveJobProgressUseCase

class AppContainer(private val application: Application) {
    private val database by lazy { AppDatabase.getDatabase(application) }
    private val videoJobDao by lazy { database.videoJobDao() }
    
    private val metadataExtractor by lazy { MetadataExtractor(application) }
    
    val videoRepository by lazy { VideoRepositoryImpl(videoJobDao) }
    val mediaRepository by lazy { MediaRepositoryImpl(application, metadataExtractor) }
    val jobScheduler by lazy { WorkManagerScheduler(application) }
    
    val enqueueJobUseCase by lazy { EnqueueJobUseCase(videoRepository, jobScheduler) }
    val getJobListUseCase by lazy { GetJobListUseCase(videoRepository) }
    val cancelJobUseCase by lazy { CancelJobUseCase(videoRepository, jobScheduler) }
    val getVideoMetadataUseCase by lazy { GetVideoMetadataUseCase(mediaRepository) }
    val observeJobProgressUseCase by lazy { ObserveJobProgressUseCase(videoRepository) }
}

class SmoothMoApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
