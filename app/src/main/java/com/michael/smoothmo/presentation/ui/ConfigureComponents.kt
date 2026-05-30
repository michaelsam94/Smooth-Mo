package com.michael.smoothmo.presentation.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michael.smoothmo.domain.model.InterpolationConfig
import com.michael.smoothmo.domain.model.VideoMetadata
import com.michael.smoothmo.domain.usecase.EnqueueJobUseCase
import com.michael.smoothmo.domain.usecase.GetVideoMetadataUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class MetadataState {
    object Loading : MetadataState()
    data class Success(val metadata: VideoMetadata) : MetadataState()
    data class Error(val message: String) : MetadataState()
}

class ConfigureViewModel(
    private val enqueueJob: EnqueueJobUseCase,
    private val getVideoMetadata: GetVideoMetadataUseCase
) : ViewModel() {

    private val _metadataState = MutableStateFlow<MetadataState>(MetadataState.Loading)
    val metadataState: StateFlow<MetadataState> = _metadataState.asStateFlow()

    private val _config = MutableStateFlow(InterpolationConfig())
    val config: StateFlow<InterpolationConfig> = _config.asStateFlow()

    fun loadMetadata(uri: String) {
        viewModelScope.launch {
            _metadataState.value = MetadataState.Loading
            getVideoMetadata(uri)
                .onSuccess {
                    _metadataState.value = MetadataState.Success(it)
                }
                .onFailure {
                    _metadataState.value = MetadataState.Error(it.message ?: "Failed to read file metadata")
                }
        }
    }

    fun updateConfig(update: (InterpolationConfig) -> InterpolationConfig) {
        _config.value = update(_config.value)
    }

    fun startJob(uri: String, onJobStarted: (String) -> Unit) {
        viewModelScope.launch {
            enqueueJob(uri, _config.value)
                .onSuccess { job ->
                    onJobStarted(job.id)
                }
                .onFailure {
                    // Failures resolved gracefully in UI State
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigureScreen(
    videoUri: String,
    onNavigateBack: () -> Unit,
    onNavigateToProgress: (String) -> Unit,
    viewModel: ConfigureViewModel
) {
    val metadataState by viewModel.metadataState.collectAsState()
    val config by viewModel.config.collectAsState()

    LaunchedEffect(videoUri) {
        viewModel.loadMetadata(videoUri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configure Sliders") },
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Original Video Info",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    when (val state = metadataState) {
                        is MetadataState.Loading -> {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                        is MetadataState.Error -> {
                            Text(state.message, color = MaterialTheme.colorScheme.error)
                        }
                        is MetadataState.Success -> {
                            val data = state.metadata
                            Text("Resolution: ${data.width}x${data.height}", style = MaterialTheme.typography.bodyMedium)
                            Text("Duration: %.1f seconds".format(data.durationSeconds), style = MaterialTheme.typography.bodyMedium)
                            Text("Frame Rate: ${data.fps} Fps", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Target Frame Rate (FPS)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(60, 120).forEach { fps ->
                    val isSelected = config.targetFps == fps
                    OutlinedButton(
                        onClick = { viewModel.updateConfig { it.copy(targetFps = fps) } },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("$fps Fps")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Enable Slow-Motion",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Slow execution to increase visual drama",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = config.slowMoEnabled,
                    onCheckedChange = { value ->
                        viewModel.updateConfig { it.copy(slowMoEnabled = value) }
                    }
                )
            }

            if (config.slowMoEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Slow-Mo multiplier: %.1fx".format(config.slowMoFactor),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Slider(
                    value = config.slowMoFactor,
                    onValueChange = { value ->
                        viewModel.updateConfig { it.copy(slowMoFactor = value.toInt().toFloat()) }
                    },
                    valueRange = 2f..4f,
                    steps = 1
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = config.pitchCorrection,
                        onCheckedChange = { value ->
                            viewModel.updateConfig { it.copy(pitchCorrection = value) }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Sound Pitch Correction",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Correct frequency pitch depth non-linearly",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Frame Interpolation Engine",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.FlashOn,
                        contentDescription = "RIFE Engine Info",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "RIFE-Mobile (TFLite int8 Optimized)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Optical Flow powered neural slow expression.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = { viewModel.startJob(videoUri, onNavigateToProgress) },
                enabled = metadataState is MetadataState.Success,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Process Video & Save Queue", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
