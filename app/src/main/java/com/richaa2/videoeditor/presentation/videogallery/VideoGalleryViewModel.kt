package com.richaa2.videoeditor.presentation.videogallery

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.richaa2.videoeditor.domain.repository.VideoRepository
import com.richaa2.videoeditor.presentation.base.MviViewModel
import kotlinx.coroutines.launch

class VideoGalleryViewModel(
    private val videoRepository: VideoRepository
) : MviViewModel<VideoGalleryState, VideoGalleryEvent, VideoGalleryEffect>(
    initialState = VideoGalleryState()
) {

    override fun onEvent(event: VideoGalleryEvent) {
        when (event) {
            is VideoGalleryEvent.PickVideoClicked -> handlePickVideo()
            is VideoGalleryEvent.VideoSelected -> handleVideoSelected(event.videoUri)
            is VideoGalleryEvent.ProceedToPlayer -> handleProceedToPlayer()
            is VideoGalleryEvent.DismissError -> handleDismissError()
        }
    }

    private fun handlePickVideo() {
        sendEffect(VideoGalleryEffect.ShowVideoPicker)
    }

    private fun handleVideoSelected(uri: Uri) {
        viewModelScope.launch {
            setState {
                copy(
                    isImporting = true,
                    isLoading = true,
                    errorMessage = null,
                    importProgress = 0f
                )
            }

            val result = videoRepository.importVideo(uri)

            result.fold(
                onSuccess = { video ->
                    setState {
                        copy(
                            isImporting = false,
                            isLoading = false,
                            selectedVideo = video,
                            importProgress = 1f
                        )
                    }
                },
                onFailure = { error ->
                    val errorMsg = error.message ?: "Failed to import video"
                    setState {
                        copy(
                            isImporting = false,
                            isLoading = false,
                            errorMessage = errorMsg,
                            importProgress = 0f
                        )
                    }
                    sendEffect(VideoGalleryEffect.ShowError(errorMsg))
                }
            )
        }
    }

    private fun handleProceedToPlayer() {
        val video = currentState.selectedVideo
        if (video != null) {
            sendEffect(VideoGalleryEffect.NavigateToPlayer(video))
        } else {
            val errorMsg = "No video selected"
            setState { copy(errorMessage = errorMsg) }
            sendEffect(VideoGalleryEffect.ShowError(errorMsg))
        }
    }

    private fun handleDismissError() {
        setState { copy(errorMessage = null) }
    }
}
