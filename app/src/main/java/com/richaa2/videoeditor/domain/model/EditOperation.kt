package com.richaa2.videoeditor.domain.model

sealed class EditOperation {
    data class Trim(val timeRange: TimeRange) : EditOperation()
    data class Crop(val cropArea: CropArea) : EditOperation()
    data class AddText(val textOverlay: TextOverlay) : EditOperation()
}
