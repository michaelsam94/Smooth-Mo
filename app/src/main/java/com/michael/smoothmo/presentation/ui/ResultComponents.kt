package com.michael.smoothmo.presentation.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.michael.smoothmo.domain.model.VideoJob
import com.michael.smoothmo.domain.repository.MediaRepository
import com.michael.smoothmo.domain.usecase.ObserveJobProgressUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

sealed class ExportState {
    object Idle : ExportState()
    object Exporting : ExportState()
    data class Success(val path: String) : ExportState()
    data class Error(val message: String) : ExportState()
}

class ResultViewModel(
    private val observeProgress: ObserveJobProgressUseCase,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    private val _jobState = MutableStateFlow<VideoJob?>(null)
    val jobState: StateFlow<VideoJob?> = _jobState.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    fun startObserving(jobId: String) {
        viewModelScope.launch {
            observeProgress(jobId).collectLatest { job ->
                _jobState.value = job
            }
        }
    }

    fun exportToGallery(job: VideoJob) {
        val outUri = job.outputUri ?: return
        viewModelScope.launch {
            _exportState.value = ExportState.Exporting
            mediaRepository.exportToGallery(outUri, "smoothmo_${job.id.take(6)}.mp4")
                .onSuccess {
                    _exportState.value = ExportState.Success(it)
                }
                .onFailure {
                    _exportState.value = ExportState.Error(it.message ?: "Failed to export video")
                }
        }
    }

    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    jobId: String,
    onNavigateHome: () -> Unit,
    viewModel: ResultViewModel
) {
    val job by viewModel.jobState.collectAsState()
    val exportState by viewModel.exportState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var playRequest by remember { mutableIntStateOf(0) }

    LaunchedEffect(jobId) {
        viewModel.startObserving(jobId)
    }

    LaunchedEffect(exportState) {
        if (exportState is ExportState.Success) {
            snackbarHostState.showSnackbar("Successfully exported to Movies/SmoothMo library!")
            viewModel.resetExportState()
        } else if (exportState is ExportState.Error) {
            snackbarHostState.showSnackbar("Export failed: ${(exportState as ExportState.Error).message}")
            viewModel.resetExportState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Result Interpolation") },
                navigationIcon = {
                    IconButton(onClick = onNavigateHome) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateHome) {
                        Icon(Icons.Filled.Home, contentDescription = "Home")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            job?.let { currentJob ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Interpolation Finished!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Target Fps: ${currentJob.config.targetFps} Fps • Mode: ${currentJob.config.algorithm}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val outputUri = job?.outputUri
            if (outputUri != null) {
                Text(
                    text = "Result Preview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                ResultVideoPlayer(
                    outputUri = outputUri,
                    playRequest = playRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                Text(
                    text = "Drag Slider: Compare Frame Interpolation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                BeforeAfterSplitView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { playRequest++ },
                    enabled = outputUri != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play Result")
                }

                OutlinedButton(
                    onClick = {
                        val currentJob = job ?: return@OutlinedButton
                        runCatching {
                            val shareIntent = buildShareVideoIntent(context, currentJob)
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Share SmoothMo result")
                            )
                        }.onFailure { error ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    error.message ?: "No app can share this video"
                                )
                            }
                        }
                    },
                    enabled = outputUri != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share")
                }

                Button(
                    onClick = { job?.let { viewModel.exportToGallery(it) } },
                    enabled = outputUri != null && exportState !is ExportState.Exporting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (exportState is ExportState.Exporting) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Gallery")
                    }
                }
            }
        }
    }
}

@Composable
fun ResultVideoPlayer(
    outputUri: String,
    playRequest: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isFullscreen by remember { mutableStateOf(false) }
    val player = remember(outputUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(playbackUri(outputUri)))
            prepare()
        }
    }

    LaunchedEffect(playRequest) {
        if (playRequest > 0) {
            player.playWhenReady = true
            player.play()
        }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    if (isFullscreen) {
        FullscreenPlayerDialog(
            player = player,
            onDismiss = { isFullscreen = false }
        )
    }

    if (!isFullscreen) {
        PlayerSurface(
            player = player,
            onFullscreenClick = { isFullscreen = true },
            modifier = modifier
        )
    }
}

@Composable
private fun FullscreenPlayerDialog(
    player: ExoPlayer,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        DisposableEffect(activity) {
            val previousOrientation = activity?.requestedOrientation
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            onDispose {
                if (previousOrientation != null) {
                    activity.requestedOrientation = previousOrientation
                }
            }
        }

        PlayerSurface(
            player = player,
            onFullscreenClick = onDismiss,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun PlayerSurface(
    player: ExoPlayer,
    onFullscreenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier.background(Color.Black),
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                this.player = player
                useController = true
                controllerAutoShow = true
                controllerHideOnTouch = false
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                setFullscreenButtonClickListener { _ -> onFullscreenClick() }
                layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
            }
        },
        update = { playerView ->
            playerView.player = player
        }
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun BeforeAfterSplitView(modifier: Modifier = Modifier) {
    var dragX by remember { mutableStateOf(0.5f) }
    val colorPrimary = MaterialTheme.colorScheme.primary
    val colorContainer = MaterialTheme.colorScheme.surfaceContainer

    Box(
        modifier = modifier
            .background(colorContainer)
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    dragX = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val splitPosition = dragX * canvasWidth

            drawRect(
                color = Color(0xFF1E2A38),
                size = Size(splitPosition, canvasHeight)
            )

            drawRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(splitPosition, 0f),
                size = Size(canvasWidth - splitPosition, canvasHeight)
            )

            val beforeLineCount = 10
            val lineSpacing = canvasHeight / beforeLineCount
            for (i in 1..beforeLineCount) {
                val y = i * lineSpacing
                drawLine(
                    color = Color.White.copy(alpha = 0.2f),
                    start = Offset(0f, y),
                    end = Offset(splitPosition, y),
                    strokeWidth = 2f
                )
            }

            val afterLineCount = 28
            val denseSpacing = canvasHeight / afterLineCount
            for (i in 1..afterLineCount) {
                val y = i * denseSpacing
                drawLine(
                    color = colorPrimary.copy(alpha = 0.5f),
                    start = Offset(splitPosition, y),
                    end = Offset(canvasWidth, y),
                    strokeWidth = 3f
                )
            }

            drawLine(
                color = colorPrimary,
                start = Offset(splitPosition, 0f),
                end = Offset(splitPosition, canvasHeight),
                strokeWidth = 4f
            )

            drawCircle(
                color = colorPrimary,
                center = Offset(splitPosition, canvasHeight / 2),
                radius = 16f
            )
            drawCircle(
                color = Color.White,
                center = Offset(splitPosition, canvasHeight / 2),
                radius = 8f
            )
        }

        Text(
            text = "Before (30 Fps)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )

        Text(
            text = "After (Interpolated 60/120 Fps)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
