package com.richaa2.videoeditor.domain.model

data class CropArea(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) {
    init {
        require(x in 0.0f..1.0f) { "X must be between 0.0 and 1.0" }
        require(y in 0.0f..1.0f) { "Y must be between 0.0 and 1.0" }
        require(width in 0.0f..1.0f) { "Width must be between 0.0 and 1.0" }
        require(height in 0.0f..1.0f) { "Height must be between 0.0 and 1.0" }
        require(x + width <= 1.0f) { "Crop area exceeds video bounds horizontally" }
        require(y + height <= 1.0f) { "Crop area exceeds video bounds vertically" }
    }
}
