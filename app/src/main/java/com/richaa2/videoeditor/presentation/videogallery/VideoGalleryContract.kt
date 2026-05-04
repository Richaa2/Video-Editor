package com.richaa2.videoeditor.presentation.videogallery

import com.richaa2.videoeditor.domain.model.Video
import com.richaa2.videoeditor.presentation.base.ViewEffect
import com.richaa2.videoeditor.presentation.base.ViewEvent
import com.richaa2.videoeditor.presentation.base.ViewState

data class VideoGalleryState(
    val isLoading: Boolean = false,
    val selectedVideo: Video? = null,
    val errorMessage: String? = null,
    val isImporting: Boolean = false,
    val importProgress: Float = 0f
) : ViewState

sealed interface VideoGalleryEvent : ViewEvent {
    data object PickVideoClicked : VideoGalleryEvent

    data class VideoSelected(val videoUri: android.net.Uri) : VideoGalleryEvent

    data object ProceedToPlayer : VideoGalleryEvent

    data object DismissError : VideoGalleryEvent
}

sealed interface VideoGalleryEffect : ViewEffect {
    data object ShowVideoPicker : VideoGalleryEffect

    data class NavigateToPlayer(val video: Video) : VideoGalleryEffect

    data class ShowError(val message: String) : VideoGalleryEffect
}
