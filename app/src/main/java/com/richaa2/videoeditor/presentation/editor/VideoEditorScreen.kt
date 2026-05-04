package com.richaa2.videoeditor.presentation.editor

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.richaa2.videoeditor.domain.model.TimeRange
import com.richaa2.videoeditor.domain.model.Video
import com.richaa2.videoeditor.presentation.editor.components.AddTextDialog
import com.richaa2.videoeditor.presentation.editor.components.BottomEditingPanel
import com.richaa2.videoeditor.presentation.editor.components.CropOverlay
import com.richaa2.videoeditor.presentation.editor.components.ProcessingDialog
import com.richaa2.videoeditor.presentation.editor.components.SaveOptionsDialog
import com.richaa2.videoeditor.presentation.editor.components.TextOverlayView
import com.richaa2.videoeditor.presentation.editor.components.VideoSavedDialog
import com.richaa2.videoeditor.presentation.videoplayer.ExoPlayerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoEditorScreen(
    video: Video,
    viewModel: VideoEditorViewModel = koinViewModel(),
    onNavigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(video) {
        viewModel.onEvent(VideoEditorEvent.InitializeEditor(video))
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is VideoEditorEffect.NavigateBack -> {
                    onNavigateBack()
                }

                is VideoEditorEffect.ShowError -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_LONG).show()
                }

                is VideoEditorEffect.ShowSuccess -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }

                is VideoEditorEffect.NavigateToPlayer -> {
                    Toast.makeText(context, "Video edited successfully", Toast.LENGTH_SHORT).show()
                }

                is VideoEditorEffect.OpenInGallery -> {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(effect.uri, "video/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Не вдалося відкрити Gallery", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF2B2B2B))
            .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
        } else {
            VideoEditorContent(
                viewModel = viewModel,
                state = state,
                onNavigateBack = { viewModel.onEvent(VideoEditorEvent.NavigateBack) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoEditorContent(
    viewModel: VideoEditorViewModel,
    state: VideoEditorState,
    onNavigateBack: () -> Unit
) {
    val exoPlayerManager = org.koin.compose.koinInject<ExoPlayerManager>()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val playerView = remember {
        PlayerView(context).apply {
            useController = false
            keepScreenOn = true
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    exoPlayerManager.pause()
                }
                else -> {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var currentPosition by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.trimRange) {
        val trimStart = state.trimRange?.startMs ?: 0L
        val currentPos = exoPlayerManager.getCurrentPosition()
        if (currentPos < trimStart) {
            exoPlayerManager.seekTo(trimStart)
        }

        while (true) {
            delay(100)
            currentPosition = exoPlayerManager.getCurrentPosition()
            val trimEnd = state.trimRange?.endMs ?: state.duration

            if (currentPosition >= trimEnd) {
                exoPlayerManager.pause()
                exoPlayerManager.seekTo(trimStart)
            }
            else if (currentPosition < trimStart) {
                exoPlayerManager.seekTo(trimStart)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (state.currentMode != EditMode.CROP && state.currentMode != EditMode.TEXT) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            viewModel.onEvent(VideoEditorEvent.ToggleControls)
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = 80.dp,
                        bottom = 220.dp,
                        start = 16.dp,
                        end = 16.dp
                    ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2B2B))
            ) {
                AndroidView(
                    factory = { playerView },
                    update = { view ->
                        if (view.player != exoPlayerManager.player) {
                            view.player = exoPlayerManager.player
                        }
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer()
                )
            }

            if (state.cropArea != null && state.video != null) {
                CropOverlay(
                    cropArea = state.cropArea,
                    aspectRatio = state.selectedAspectRatio,
                    videoWidth = state.video.width,
                    videoHeight = state.video.height,
                    onCropAreaChanged = { cropArea ->
                        if (state.currentMode == EditMode.CROP) {
                            viewModel.onEvent(VideoEditorEvent.UpdateCropArea(cropArea))
                        }
                    },
                    showControls = state.currentMode == EditMode.CROP,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = 80.dp,
                            bottom = 220.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                )
            }

            if (state.textOverlays.isNotEmpty() && state.video != null) {
                TextOverlayView(
                    textOverlays = state.textOverlays,
                    selectedOverlayId = state.selectedTextOverlayId,
                    videoWidth = state.video.width,
                    videoHeight = state.video.height,
                    onOverlaySelected = { id ->
                        viewModel.onEvent(VideoEditorEvent.SelectTextOverlay(id))
                    },
                    onOverlayPositionChanged = { id, x, y ->
                        viewModel.onEvent(VideoEditorEvent.UpdateTextOverlayPosition(id, x, y))
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = 80.dp,
                            bottom = 220.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                )
            }

            AnimatedVisibility(
                visible = state.showControls,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                EditorControls(
                    exoPlayerManager = exoPlayerManager,
                    videoName = state.video?.name ?: "Video Editor",
                    duration = state.duration,
                    hasEdits = state.editOperations.isNotEmpty(),
                    onPlayPauseClick = {
                        viewModel.onEvent(VideoEditorEvent.TogglePlayPause)
                    },
                    onApplyEdits = {
                        viewModel.onEvent(VideoEditorEvent.ApplyEdits)
                    },
                    onBackClick = onNavigateBack,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        AnimatedVisibility(
            visible = state.showEditPanel,
            enter = fadeIn() + androidx.compose.animation.slideInVertically { it },
            exit = fadeOut() + androidx.compose.animation.slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            BottomEditingPanel(
                currentMode = state.currentMode,
                onModeSelected = { mode ->
                    viewModel.onEvent(VideoEditorEvent.SelectMode(mode))
                },
                video = state.video,
                trimRange = state.trimRange,
                currentPosition = currentPosition,
                onTrimRangeChanged = { timeRange ->
                    viewModel.onEvent(VideoEditorEvent.UpdateTrimRange(timeRange))
                },
                cropArea = state.cropArea,
                onCropAreaChanged = { cropArea ->
                    viewModel.onEvent(VideoEditorEvent.UpdateCropArea(cropArea))
                },
                selectedAspectRatio = state.selectedAspectRatio,
                onAspectRatioSelected = { aspectRatio ->
                    viewModel.onEvent(VideoEditorEvent.SelectAspectRatio(aspectRatio))
                },
                onResetCrop = {
                    viewModel.onEvent(VideoEditorEvent.ResetCrop)
                },
                onSeekTo = { positionMs ->
                    viewModel.onEvent(VideoEditorEvent.SeekTo(positionMs))
                },
                textOverlays = state.textOverlays,
                selectedTextOverlayId = state.selectedTextOverlayId,
                videoDurationMs = state.duration,
                onAddText = {
                    viewModel.onEvent(VideoEditorEvent.ShowAddTextDialog())
                },
                onEditText = { overlay ->
                    viewModel.onEvent(VideoEditorEvent.ShowAddTextDialog(overlay))
                },
                onUpdateText = { overlay ->
                    viewModel.onEvent(VideoEditorEvent.UpdateTextOverlay(overlay))
                },
                onDeleteText = { overlay ->
                    viewModel.onEvent(VideoEditorEvent.DeleteTextOverlay(overlay))
                },
                onSelectText = { id ->
                    viewModel.onEvent(VideoEditorEvent.SelectTextOverlay(id))
                },
                onApplyEdits = {
                    viewModel.onEvent(VideoEditorEvent.ApplyEdits)
                },
                onTogglePanel = {
                    viewModel.onEvent(VideoEditorEvent.ToggleEditPanel)
                },
                hasEdits = state.editOperations.isNotEmpty()
            )
        }

        AnimatedVisibility(
            visible = !state.showEditPanel,
            enter = fadeIn() + androidx.compose.animation.slideInVertically { it / 2 },
            exit = fadeOut() + androidx.compose.animation.slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 90.dp)
        ) {
            androidx.compose.material3.AssistChip(
                onClick = { viewModel.onEvent(VideoEditorEvent.ToggleEditPanel) },
                label = { Text("Show edit panel") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Show edit panel"
                    )
                }
            )
        }

        EditorBottomControls(
            exoPlayerManager = exoPlayerManager,
            duration = state.duration,
            trimRange = state.trimRange,
            onSeek = { positionMs ->
                viewModel.onEvent(VideoEditorEvent.SeekTo(positionMs))
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = if (state.showEditPanel) 260.dp else 0.dp)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
        )
    }

    if (state.showAddTextDialog) {
        AddTextDialog(
            existingOverlay = state.editingTextOverlay,
            videoDurationMs = state.duration,
            onConfirm = { overlay ->
                if (state.editingTextOverlay != null) {
                    viewModel.onEvent(VideoEditorEvent.UpdateTextOverlay(overlay))
                } else {
                    viewModel.onEvent(VideoEditorEvent.AddTextOverlay(overlay))
                }
            },
            onDismiss = {
                viewModel.onEvent(VideoEditorEvent.DismissAddTextDialog)
            }
        )
    }

    if (state.showSaveDialog) {
        SaveOptionsDialog(
            onConfirm = {
                viewModel.onEvent(VideoEditorEvent.ConfirmSave(keepOriginal = true))
            },
            onDismiss = {
                viewModel.onEvent(VideoEditorEvent.DismissSaveDialog)
            }
        )
    }

    if (state.isSaving) {
        ProcessingDialog(
            progress = state.processingProgress,
            onCancel = {
                viewModel.onEvent(VideoEditorEvent.CancelProcessing)
            }
        )
    }

    if (state.showVideoSavedDialog && state.savedVideoUri != null) {
        VideoSavedDialog(
            videoUri = state.savedVideoUri,
            onOpenInGallery = {
                viewModel.onEvent(VideoEditorEvent.OpenVideoInGallery)
            },
            onDismiss = {
                viewModel.onEvent(VideoEditorEvent.DismissVideoSavedDialog)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorControls(
    exoPlayerManager: ExoPlayerManager,
    videoName: String,
    duration: Long,
    hasEdits: Boolean,
    onPlayPauseClick: () -> Unit,
    onApplyEdits: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying by exoPlayerManager.isPlaying.collectAsState()

    Box(
        modifier = modifier
            .graphicsLayer()
            .background(Color.Black.copy(alpha = 0.3f))
    ) {
        IconButton(
            onClick = onPlayPauseClick,
            modifier = Modifier
                .align(Alignment.Center)
                .size(80.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(60.dp)
            )
        }
    }
}

@Composable
private fun EditorBottomControls(
    exoPlayerManager: ExoPlayerManager,
    duration: Long,
    trimRange: TimeRange?,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentPosition by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            currentPosition = exoPlayerManager.getCurrentPosition()
            delay(100)
        }
    }

    val trimStart = trimRange?.startMs ?: 0L
    val trimEnd = trimRange?.endMs ?: duration
    val trimDuration = trimEnd - trimStart

    val progress by remember(trimStart, trimDuration, currentPosition) {
        derivedStateOf {
            if (trimDuration > 0) {
                ((currentPosition - trimStart).toFloat() / trimDuration.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
    }

    val relativePosition = (currentPosition - trimStart).coerceAtLeast(0L)

    Column(
        modifier = modifier.graphicsLayer()
    ) {
        Slider(
            value = progress,
            onValueChange = { newProgress ->
                val newPosition = trimStart + (newProgress * trimDuration).toLong()
                onSeek(newPosition.coerceIn(trimStart, trimEnd))
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTime(relativePosition),
                color = Color.White,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = formatTime(trimDuration),
                color = Color.White,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun formatTime(timeMs: Long): String {
    val totalSeconds = timeMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
