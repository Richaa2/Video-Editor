package com.richaa2.videoeditor.domain.model

import android.net.Uri

/**
 * Domain model representing a video file
 *
 * @param uri Video file URI
 * @param name Video file name
 * @param duration Duration in milliseconds
 * @param width Video width in pixels
 * @param height Video height in pixels
 * @param size File size in bytes
 */
data class Video(
    val uri: Uri,
    val name: String,
    val duration: Long,
    val width: Int,
    val height: Int,
    val size: Long
)
