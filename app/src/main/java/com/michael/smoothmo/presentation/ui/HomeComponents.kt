package com.michael.smoothmo.presentation.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michael.smoothmo.domain.model.JobStatus
import com.michael.smoothmo.domain.model.VideoJob
import com.michael.smoothmo.domain.repository.VideoRepository
import com.michael.smoothmo.domain.usecase.CancelJobUseCase
import com.michael.smoothmo.domain.usecase.GetJobListUseCase
import com.michael.smoothmo.presentation.components.EmptyQueuePlaceholder
import com.michael.smoothmo.presentation.components.JobCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val error: String? = null
)

class HomeViewModel(
    private val getJobList: GetJobListUseCase,
    private val cancelJob: CancelJobUseCase,
    private val videoRepository: VideoRepository
) : ViewModel() {

    val jobs: StateFlow<List<VideoJob>> = getJobList()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun cancelOrDeleteJob(jobId: String) {
        viewModelScope.launch {
            val job = jobs.value.find { it.id == jobId } ?: return@launch
            if (job.status is JobStatus.Processing || job.status is JobStatus.Queued) {
                cancelJob(jobId)
            } else {
                videoRepository.deleteJobById(jobId)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToPicker: () -> Unit,
    onNavigateToProgress: (String) -> Unit,
    onNavigateToResult: (String) -> Unit,
    viewModel: HomeViewModel
) {
    val jobs by viewModel.jobs.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Smooth-Mo") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("Add Video") },
                icon = { Icon(Icons.Filled.Add, null) },
                onClick = onNavigateToPicker
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + 16.dp,
                bottom = paddingValues.calculateBottomPadding() + 88.dp // FAB clearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (jobs.isEmpty()) {
                item {
                    EmptyQueuePlaceholder(onAddVideo = onNavigateToPicker)
                }
            } else {
                items(jobs, key = { it.id }) { job ->
                    JobCard(
                        job = job,
                        onCancel = { viewModel.cancelOrDeleteJob(job.id) },
                        onClick = {
                            when (job.status) {
                                is JobStatus.Processing -> onNavigateToProgress(job.id)
                                is JobStatus.Done -> onNavigateToResult(job.id)
                                else -> {}
                            }
                        }
                    )
                }
            }
        }
    }
}
