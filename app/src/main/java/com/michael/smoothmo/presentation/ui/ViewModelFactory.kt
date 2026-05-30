package com.michael.smoothmo.presentation.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.michael.smoothmo.AppContainer

class ViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(
                    getJobList = container.getJobListUseCase,
                    cancelJob = container.cancelJobUseCase,
                    videoRepository = container.videoRepository
                ) as T
            }
            modelClass.isAssignableFrom(ConfigureViewModel::class.java) -> {
                ConfigureViewModel(
                    enqueueJob = container.enqueueJobUseCase,
                    getVideoMetadata = container.getVideoMetadataUseCase
                ) as T
            }
            modelClass.isAssignableFrom(ProgressViewModel::class.java) -> {
                ProgressViewModel(
                    observeProgress = container.observeJobProgressUseCase,
                    cancelJob = container.cancelJobUseCase
                ) as T
            }
            modelClass.isAssignableFrom(ResultViewModel::class.java) -> {
                ResultViewModel(
                    observeProgress = container.observeJobProgressUseCase,
                    mediaRepository = container.mediaRepository
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
