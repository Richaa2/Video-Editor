package com.richaa2.videoeditor.presentation.editor

import androidx.lifecycle.viewModelScope
import com.richaa2.videoeditor.data.source.FileStorageManager
import com.richaa2.videoeditor.domain.model.CropArea
import com.richaa2.videoeditor.domain.model.EditOperation
import com.richaa2.videoeditor.domain.model.TextOverlay
import com.richaa2.videoeditor.domain.model.TimeRange
import com.richaa2.videoeditor.domain.model.Video
import com.richaa2.videoeditor.domain.repository.VideoRepository
import com.richaa2.videoeditor.presentation.base.MviViewModel
import com.richaa2.videoeditor.presentation.editor.components.AspectRatio
import com.richaa2.videoeditor.presentation.videoplayer.ExoPlayerManager
import kotlinx.coroutines.launch
import java.io.File

class VideoEditorViewModel(
    private val exoPlayerManager: ExoPlayerManager,
    private val videoRepository: VideoRepository,
    private val fileStorageManager: FileStorageManager
) : MviViewModel<VideoEditorState, VideoEditorEvent, VideoEditorEffect>(
    initialState = VideoEditorState()
) {

    override fun onEvent(event: VideoEditorEvent) {
        when (event) {
            is VideoEditorEvent.InitializeEditor -> handleInitializeEditor(event.video)
            is VideoEditorEvent.SelectMode -> handleSelectMode(event.mode)
            is VideoEditorEvent.TogglePlayPause -> handleTogglePlayPause()
            is VideoEditorEvent.SeekTo -> handleSeekTo(event.positionMs)
            is VideoEditorEvent.UpdateTrimRange -> handleUpdateTrimRange(event.timeRange)
            is VideoEditorEvent.UpdateCropArea -> handleUpdateCropArea(event.cropArea)
            is VideoEditorEvent.SelectAspectRatio -> handleSelectAspectRatio(event.aspectRatio)
            is VideoEditorEvent.ResetCrop -> handleResetCrop()
            is VideoEditorEvent.AddTextOverlay -> handleAddTextOverlay(event.overlay)
            is VideoEditorEvent.UpdateTextOverlay -> handleUpdateTextOverlay(event.overlay)
            is VideoEditorEvent.DeleteTextOverlay -> handleDeleteTextOverlay(event.overlay)
            is VideoEditorEvent.SelectTextOverlay -> handleSelectTextOverlay(event.id)
            is VideoEditorEvent.UpdateTextOverlayPosition -> handleUpdateTextOverlayPosition(event.id, event.x, event.y)
            is VideoEditorEvent.ShowAddTextDialog -> handleShowAddTextDialog(event.existingOverlay)
            is VideoEditorEvent.DismissAddTextDialog -> handleDismissAddTextDialog()
            is VideoEditorEvent.VideoReady -> handleVideoReady()
            is VideoEditorEvent.ToggleControls -> handleToggleControls()
            is VideoEditorEvent.ToggleEditPanel -> handleToggleEditPanel()
            is VideoEditorEvent.ApplyEdits -> handleApplyEdits()
            is VideoEditorEvent.ConfirmSave -> handleConfirmSave(event.keepOriginal)
            is VideoEditorEvent.CancelProcessing -> handleCancelProcessing()
            is VideoEditorEvent.DismissSaveDialog -> handleDismissSaveDialog()
            is VideoEditorEvent.DismissVideoSavedDialog -> handleDismissVideoSavedDialog()
            is VideoEditorEvent.OpenVideoInGallery -> handleOpenVideoInGallery()
            is VideoEditorEvent.NavigateBack -> handleNavigateBack()
            is VideoEditorEvent.DismissError -> handleDismissError()
        }
    }

    private fun handleInitializeEditor(video: Video) {
        setState {
            copy(
                video = video,
                isLoading = true,
                errorMessage = null,
                trimRange = TimeRange(startMs = 0L, endMs = video.duration),
                cropArea = CropArea(x = 0f, y = 0f, width = 1f, height = 1f)
            )
        }

        try {
            exoPlayerManager.initializePlayer(video.uri)

            setState {
                copy(
                    isLoading = false,
                    duration = video.duration
                )
            }
        } catch (e: Exception) {
            val errorMsg = "Failed to initialize editor: ${e.message}"
            setState {
                copy(
                    isLoading = false,
                    errorMessage = errorMsg
                )
            }
            sendEffect(VideoEditorEffect.ShowError(errorMsg))
        }
    }

    private fun handleSelectMode(mode: EditMode) {
        setState {
            copy(currentMode = mode)
        }
    }

    private fun handleTogglePlayPause() {
        exoPlayerManager.togglePlayPause()
    }

    private fun handleSeekTo(positionMs: Long) {
        exoPlayerManager.seekTo(positionMs)
    }

    private fun handleUpdateTrimRange(timeRange: TimeRange) {
        setState {
            copy(trimRange = timeRange)
        }

        val updatedOperations = currentState.editOperations
            .filterNot { it is EditOperation.Trim } + EditOperation.Trim(timeRange)

        setState {
            copy(editOperations = updatedOperations)
        }
    }

    private fun handleUpdateCropArea(cropArea: CropArea) {
        setState {
            copy(cropArea = cropArea)
        }

        val updatedOperations = currentState.editOperations
            .filterNot { it is EditOperation.Crop } + EditOperation.Crop(cropArea)

        setState {
            copy(editOperations = updatedOperations)
        }
    }

    private fun handleSelectAspectRatio(aspectRatio: AspectRatio) {
        setState {
            copy(selectedAspectRatio = aspectRatio)
        }

        aspectRatio.ratio?.let { ratio ->
            val currentCropArea = currentState.cropArea ?: CropArea(0f, 0f, 1f, 1f)
            val currentRatio = currentCropArea.width / currentCropArea.height

            if (currentRatio != ratio) {
                val newCropArea = if (currentRatio > ratio) {
                    val newWidth = currentCropArea.height * ratio
                    val newX = currentCropArea.x + (currentCropArea.width - newWidth) / 2
                    currentCropArea.copy(x = newX, width = newWidth)
                } else {
                    val newHeight = currentCropArea.width / ratio
                    val newY = currentCropArea.y + (currentCropArea.height - newHeight) / 2
                    currentCropArea.copy(y = newY, height = newHeight)
                }

                val finalCropArea = newCropArea.copy(
                    x = newCropArea.x.coerceIn(0f, 1f - newCropArea.width),
                    y = newCropArea.y.coerceIn(0f, 1f - newCropArea.height)
                )

                handleUpdateCropArea(finalCropArea)
            }
        }
    }

    private fun handleResetCrop() {
        setState {
            copy(
                cropArea = CropArea(x = 0f, y = 0f, width = 1f, height = 1f),
                selectedAspectRatio = AspectRatio.FREE,
                editOperations = currentState.editOperations.filterNot { it is EditOperation.Crop }
            )
        }
    }

    private fun handleAddTextOverlay(overlay: TextOverlay) {
        val updatedOverlays = currentState.textOverlays + overlay
        setState {
            copy(
                textOverlays = updatedOverlays,
                showAddTextDialog = false,
                editingTextOverlay = null,
                selectedTextOverlayId = overlay.id
            )
        }
        syncTextEditOperations(updatedOverlays)
    }

    private fun handleUpdateTextOverlay(overlay: TextOverlay) {
        val updatedOverlays = currentState.textOverlays.map {
            if (it.id == overlay.id) overlay else it
        }
        setState {
            copy(
                textOverlays = updatedOverlays,
                showAddTextDialog = false,
                editingTextOverlay = null
            )
        }
        syncTextEditOperations(updatedOverlays)
    }

    private fun handleDeleteTextOverlay(overlay: TextOverlay) {
        val updatedOverlays = currentState.textOverlays.filter { it.id != overlay.id }
        setState {
            copy(
                textOverlays = updatedOverlays,
                selectedTextOverlayId = if (currentState.selectedTextOverlayId == overlay.id) null else currentState.selectedTextOverlayId
            )
        }
        syncTextEditOperations(updatedOverlays)
    }

    private fun handleSelectTextOverlay(id: String?) {
        setState { copy(selectedTextOverlayId = id) }
    }

    private fun handleUpdateTextOverlayPosition(id: String, x: Float, y: Float) {
        val overlay = currentState.textOverlays.find { it.id == id } ?: return
        val updated = overlay.copy(x = x, y = y)
        val updatedOverlays = currentState.textOverlays.map {
            if (it.id == id) updated else it
        }
        setState { copy(textOverlays = updatedOverlays) }
        syncTextEditOperations(updatedOverlays)
    }

    private fun handleShowAddTextDialog(existingOverlay: TextOverlay?) {
        setState {
            copy(
                showAddTextDialog = true,
                editingTextOverlay = existingOverlay
            )
        }
    }

    private fun handleDismissAddTextDialog() {
        setState {
            copy(
                showAddTextDialog = false,
                editingTextOverlay = null
            )
        }
    }

    private fun syncTextEditOperations(textOverlays: List<TextOverlay>) {
        val nonTextOps = currentState.editOperations.filterNot { it is EditOperation.AddText }
        val textOps = textOverlays.map { EditOperation.AddText(it) }
        setState { copy(editOperations = nonTextOps + textOps) }
    }

    private fun handleVideoReady() {
        setState {
            copy(
                isLoading = false,
                duration = exoPlayerManager.duration.value
            )
        }
    }

    private fun handleToggleControls() {
        setState {
            copy(showControls = !showControls)
        }
    }

    private fun handleToggleEditPanel() {
        setState {
            copy(showEditPanel = !showEditPanel)
        }
    }

    private fun handleApplyEdits() {
        setState { copy(showSaveDialog = true) }
    }

    private fun handleConfirmSave(keepOriginal: Boolean) {
        setState {
            copy(
                showSaveDialog = false,
                isSaving = true,
                processingProgress = 0f
            )
        }

        val video = currentState.video
        if (video == null) {
            sendEffect(VideoEditorEffect.ShowError("No video loaded"))
            setState { copy(isSaving = false) }
            return
        }

        if (currentState.editOperations.isEmpty()) {
            sendEffect(VideoEditorEffect.ShowError("No edits to apply"))
            setState { copy(isSaving = false) }
            return
        }

        viewModelScope.launch {
            try {
                val videoPath = video.uri.path ?: return@launch
                val outputPath = generateOutputPath(videoPath)

                videoRepository.processVideo(
                    video = video,
                    operations = currentState.editOperations,
                    outputPath = outputPath
                ).collect { result ->
                    result.fold(
                        onSuccess = { progress ->
                            setState { copy(processingProgress = progress) }

                            if (progress >= 1.0f) {
                                try {
                                    val videoName = File(outputPath).nameWithoutExtension
                                    val result = fileStorageManager.saveVideoToMediaStore(
                                        sourcePath = outputPath,
                                        displayName = videoName
                                    )

                                    result.fold(
                                        onSuccess = { newVideoUri ->
                                            setState {
                                                copy(
                                                    isSaving = false,
                                                    processingProgress = 0f,
                                                    showVideoSavedDialog = true,
                                                    savedVideoUri = newVideoUri
                                                )
                                            }
                                            sendEffect(VideoEditorEffect.ShowSuccess("Video saved to Gallery"))
                                        },
                                        onFailure = { error ->
                                            setState {
                                                copy(
                                                    isSaving = false,
                                                    processingProgress = 0f
                                                )
                                            }
                                            sendEffect(VideoEditorEffect.ShowError("Failed to save to Gallery: ${error.message}"))
                                        }
                                    )
                                } catch (e: Exception) {
                                    setState {
                                        copy(
                                            isSaving = false,
                                            processingProgress = 0f
                                        )
                                    }
                                    sendEffect(VideoEditorEffect.ShowError("Error saving to Gallery: ${e.message}"))
                                }
                            }
                        },
                        onFailure = { error ->
                            setState {
                                copy(
                                    isSaving = false,
                                    processingProgress = 0f
                                )
                            }
                            val errorMessage = error.message ?: "Unknown error occurred"
                            sendEffect(VideoEditorEffect.ShowError("Processing failed: $errorMessage"))
                        }
                    )
                }
            } catch (e: Exception) {
                setState {
                    copy(
                        isSaving = false,
                        processingProgress = 0f
                    )
                }
                sendEffect(VideoEditorEffect.ShowError("Error: ${e.message}"))
            }
        }
    }

    private fun handleCancelProcessing() {
        viewModelScope.launch {
            try {
                videoRepository.cancelProcessing()
                setState {
                    copy(
                        isSaving = false,
                        processingProgress = 0f
                    )
                }
                sendEffect(VideoEditorEffect.ShowError("Processing cancelled"))
            } catch (e: Exception) {
                sendEffect(VideoEditorEffect.ShowError("Failed to cancel: ${e.message}"))
            }
        }
    }

    private fun handleDismissSaveDialog() {
        setState { copy(showSaveDialog = false) }
    }

    private fun handleDismissVideoSavedDialog() {
        setState {
            copy(
                showVideoSavedDialog = false,
                savedVideoUri = null
            )
        }
    }

    private fun handleOpenVideoInGallery() {
        val uri = currentState.savedVideoUri
        if (uri != null) {
            sendEffect(VideoEditorEffect.OpenInGallery(uri))
        }
    }

    private fun generateOutputPath(originalPath: String): String {
        val file = File(originalPath)
        val directory = file.parentFile
        val nameWithoutExtension = file.nameWithoutExtension
        val extension = file.extension
        val timestamp = System.currentTimeMillis()

        return File(directory, "${nameWithoutExtension}_edited_${timestamp}.${extension}").absolutePath
    }

    private fun handleNavigateBack() {
        exoPlayerManager.releasePlayer()
        sendEffect(VideoEditorEffect.NavigateBack)
    }

    private fun handleDismissError() {
        setState { copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        exoPlayerManager.releasePlayer()
    }
}
