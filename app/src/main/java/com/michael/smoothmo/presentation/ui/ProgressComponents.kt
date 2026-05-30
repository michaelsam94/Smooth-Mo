package com.michael.smoothmo.presentation.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michael.smoothmo.domain.model.JobStatus
import com.michael.smoothmo.domain.model.VideoJob
import com.michael.smoothmo.domain.usecase.CancelJobUseCase
import com.michael.smoothmo.domain.usecase.ObserveJobProgressUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ProgressViewModel(
    private val observeProgress: ObserveJobProgressUseCase,
    private val cancelJob: CancelJobUseCase
) : ViewModel() {

    private val _jobState = MutableStateFlow<VideoJob?>(null)
    val jobState: StateFlow<VideoJob?> = _jobState.asStateFlow()

    fun startObserving(jobId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            observeProgress(jobId).collectLatest { job ->
                _jobState.value = job
                if (job?.status is JobStatus.Done) {
                    onDone()
                }
            }
        }
    }

    fun cancelActiveJob(jobId: String) {
        viewModelScope.launch {
            cancelJob(jobId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    jobId: String,
    onNavigateBack: () -> Unit,
    onNavigateToResult: (String) -> Unit,
    viewModel: ProgressViewModel
) {
    val job by viewModel.jobState.collectAsState()

    LaunchedEffect(jobId) {
        viewModel.startObserving(jobId) {
            onNavigateToResult(jobId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Processing Video") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val currentProgress = job?.progress ?: 0f
            val status = job?.status ?: JobStatus.Queued

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(180.dp)
            ) {
                CircularProgressIndicator(
                    progress = { currentProgress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 12.dp
                )
                Text(
                    text = "${(currentProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            val currentStage = remember(status) {
                when (status) {
                    is JobStatus.Queued -> "Queued on background pipeline..."
                    is JobStatus.Processing -> status.stage
                    is JobStatus.Done -> "Completed successfully!"
                    is JobStatus.Failed -> "Failed: ${status.error}"
                }
            }

            Text(
                text = currentStage,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Keep Smooth-Mo open in foreground background to ensure continuous GPU accelerated processing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(64.dp))

            Button(
                onClick = { 
                    viewModel.cancelActiveJob(jobId) 
                    onNavigateBack()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Cancel Processing")
            }
        }
    }
}
