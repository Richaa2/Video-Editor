package com.richaa2.videoeditor.domain.model

data class TextOverlay(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val x: Float,
    val y: Float,
    val fontSize: Int,
    val color: Int,
    val startTimeMs: Long,
    val endTimeMs: Long
) {
    init {
        require(text.isNotEmpty()) { "Text cannot be empty" }
        require(x in 0.0f..1.0f) { "X must be between 0.0 and 1.0" }
        require(y in 0.0f..1.0f) { "Y must be between 0.0 and 1.0" }
        require(fontSize > 0) { "Font size must be positive" }
        require(startTimeMs >= 0) { "Start time must be non-negative" }
        require(endTimeMs >= startTimeMs) { "End time must be greater than or equal to start time" }
    }
}
