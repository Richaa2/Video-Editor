package com.richaa2.videoeditor.presentation.editor

import android.net.Uri
import com.richaa2.videoeditor.domain.model.CropArea
import com.richaa2.videoeditor.domain.model.EditOperation
import com.richaa2.videoeditor.domain.model.TextOverlay
import com.richaa2.videoeditor.domain.model.TimeRange
import com.richaa2.videoeditor.domain.model.Video
import com.richaa2.videoeditor.presentation.base.ViewEffect
import com.richaa2.videoeditor.presentation.base.ViewEvent
import com.richaa2.videoeditor.presentation.base.ViewState
import com.richaa2.videoeditor.presentation.editor.components.AspectRatio

enum class EditMode {
    TRIM,
    CROP,
    TEXT
}

data class VideoEditorState(
    val video: Video? = null,
    val duration: Long = 0L,
    val currentMode: EditMode = EditMode.TRIM,
    val editOperations: List<EditOperation> = emptyList(),

    // Mode-specific states
    val trimRange: TimeRange? = null,
    val cropArea: CropArea? = null,
    val selectedAspectRatio: AspectRatio = AspectRatio.FREE,
    val textOverlays: List<TextOverlay> = emptyList(),
    val selectedTextOverlayId: String? = null,
    val showAddTextDialog: Boolean = false,
    val editingTextOverlay: TextOverlay? = null,

    // UI states
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val processingProgress: Float = 0f,
    val showSaveDialog: Boolean = false,
    val showVideoSavedDialog: Boolean = false,
    val savedVideoUri: Uri? = null,
    val errorMessage: String? = null,
    val showControls: Boolean = true,
    val showEditPanel: Boolean = true
) : ViewState


sealed interface VideoEditorEvent : ViewEvent {

    data class InitializeEditor(val video: Video) : VideoEditorEvent

    data class SelectMode(val mode: EditMode) : VideoEditorEvent


    data object TogglePlayPause : VideoEditorEvent
    data class SeekTo(val positionMs: Long) : VideoEditorEvent

    data class UpdateTrimRange(val timeRange: TimeRange) : VideoEditorEvent

    data class UpdateCropArea(val cropArea: CropArea) : VideoEditorEvent
    data class SelectAspectRatio(val aspectRatio: AspectRatio) : VideoEditorEvent
    data object ResetCrop : VideoEditorEvent

    data class AddTextOverlay(val overlay: TextOverlay) : VideoEditorEvent
    data class UpdateTextOverlay(val overlay: TextOverlay) : VideoEditorEvent
    data class DeleteTextOverlay(val overlay: TextOverlay) : VideoEditorEvent
    data class SelectTextOverlay(val id: String?) : VideoEditorEvent
    data class UpdateTextOverlayPosition(val id: String, val x: Float, val y: Float) :
        VideoEditorEvent

    data class ShowAddTextDialog(val existingOverlay: TextOverlay? = null) : VideoEditorEvent
    data object DismissAddTextDialog : VideoEditorEvent

    data object VideoReady : VideoEditorEvent

    data object ToggleControls : VideoEditorEvent

    data object ToggleEditPanel : VideoEditorEvent

    data object ApplyEdits : VideoEditorEvent

    data class ConfirmSave(val keepOriginal: Boolean) : VideoEditorEvent

    data object CancelProcessing : VideoEditorEvent

    data object DismissSaveDialog : VideoEditorEvent

    data object DismissVideoSavedDialog : VideoEditorEvent

    data object OpenVideoInGallery : VideoEditorEvent

    data object NavigateBack : VideoEditorEvent

    data object DismissError : VideoEditorEvent
}

sealed interface VideoEditorEffect : ViewEffect {

    data object NavigateBack : VideoEditorEffect

    data class NavigateToPlayer(val video: Video) : VideoEditorEffect

    data class ShowError(val message: String) : VideoEditorEffect

    data class ShowSuccess(val message: String) : VideoEditorEffect

    data class OpenInGallery(val uri: Uri) : VideoEditorEffect
}
