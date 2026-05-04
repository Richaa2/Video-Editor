package com.richaa2.videoeditor.domain.model

data class TimeRange(
    val startMs: Long,
    val endMs: Long
) {
    init {
        require(startMs >= 0) { "Start time must be non-negative" }
        require(endMs >= startMs) { "End time must be greater than or equal to start time" }
    }

    val durationMs: Long
        get() = endMs - startMs
}
