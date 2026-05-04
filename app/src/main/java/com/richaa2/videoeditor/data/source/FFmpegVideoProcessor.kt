package com.richaa2.videoeditor.data.source

import android.util.Log
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.arthenica.ffmpegkit.Session
import com.richaa2.videoeditor.domain.model.CropArea
import com.richaa2.videoeditor.domain.model.EditOperation
import com.richaa2.videoeditor.domain.model.TextOverlay
import com.richaa2.videoeditor.domain.model.Video
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FFmpegVideoProcessor {

    private var currentSession: Session? = null
    private val TAG = "FFmpegVideoProcessor"

    fun processVideo(
        video: Video,
        operations: List<EditOperation>,
        outputPath: String
    ): Flow<Result<Float>> = callbackFlow {
        try {
            val command = buildFFmpegCommand(video, operations, outputPath)
            Log.d(TAG, "Executing FFmpeg command: $command")

            val videoDuration = video.duration

            currentSession = FFmpegKit.executeAsync(
                command,
                { session ->
                    when {
                        ReturnCode.isSuccess(session.returnCode) -> {
                            Log.d(TAG, "FFmpeg processing succeeded")
                            trySend(Result.success(1.0f))
                        }

                        ReturnCode.isCancel(session.returnCode) -> {
                            Log.d(TAG, "FFmpeg processing cancelled")
                            trySend(Result.failure(Exception("Processing cancelled")))
                        }

                        else -> {
                            val error = "FFmpeg failed with return code: ${session.returnCode}"
                            Log.e(TAG, error)
                            val output = session.output ?: "No output available"
                            Log.e(TAG, "FFmpeg output: $output")
                            trySend(Result.failure(Exception(error)))
                        }
                    }
                    close()
                },
                { log ->
                    Log.v(TAG, "FFmpeg: ${log.message}")
                },
                { statistics ->
                    if (videoDuration > 0 && statistics.time > 0) {
                        val progress = (statistics.time.toFloat() / videoDuration.toFloat())
                            .coerceIn(0f, 0.99f)
                        trySend(Result.success(progress))
                    }
                }
            )

            trySend(Result.success(0f))
        } catch (e: Exception) {
            Log.e(TAG, "Error processing video", e)
            trySend(Result.failure(e))
            close()
        }

        awaitClose {
            Log.d(TAG, "Flow closed, clearing session reference")
            currentSession = null
        }
    }

    fun cancelProcessing() {
        currentSession?.let { session ->
            FFmpegKit.cancel(session.sessionId)
            Log.d(TAG, "Cancelled FFmpeg session: ${session.sessionId}")
        }
    }

    private fun buildFFmpegCommand(
        video: Video,
        operations: List<EditOperation>,
        outputPath: String
    ): String {
        val filters = mutableListOf<String>()
        var startTime: Long? = null
        var endTime: Long? = null
        var cropArea: CropArea? = null

        operations.forEach { operation ->
            when (operation) {
                is EditOperation.Trim -> {
                    startTime = operation.timeRange.startMs
                    endTime = operation.timeRange.endMs
                }

                is EditOperation.Crop -> {
                    cropArea = operation.cropArea
                    filters.add(buildCropFilter(operation.cropArea, video))
                }

                is EditOperation.AddText -> {
                    val textFilter = buildTextFilter(operation.textOverlay, video, cropArea)
                    if (textFilter != null) {
                        filters.add(textFilter)
                    }
                }
            }
        }

        return buildString {
            append("-i \"${video.uri.path}\"")

            if (startTime != null) {
                append(" -ss ${startTime / 1000.0}")
            }
            if (endTime != null) {
                val duration = (endTime - (startTime ?: 0L)) / 1000.0
                append(" -t $duration")
            }

            if (filters.isNotEmpty()) {
                append(" -vf \"${filters.joinToString(",")}\"")
            }

            append(" -map 0:v:0")

            append(" -c:v libopenh264")
            append(" -b:v 4M")
            append(" -profile:v main")
            append(" -pix_fmt yuv420p")
            append(" -movflags +faststart")

            append(" -map 0:a? -c:a copy")

            append(" -y")
            append(" \"$outputPath\"")
        }
    }

    private fun buildCropFilter(cropArea: CropArea, video: Video): String {
        val width = (cropArea.width * video.width).toInt()
        val height = (cropArea.height * video.height).toInt()
        val x = (cropArea.x * video.width).toInt()
        val y = (cropArea.y * video.height).toInt()

        return "crop=$width:$height:$x:$y"
    }

    private fun buildTextFilter(
        textOverlay: TextOverlay,
        video: Video,
        cropArea: CropArea? = null
    ): String? {
        val (textX, textY) = if (cropArea != null) {
            val adjustedX = (textOverlay.x - cropArea.x) / cropArea.width
            val adjustedY = (textOverlay.y - cropArea.y) / cropArea.height

            if (adjustedX !in 0f..1f || adjustedY < 0f || adjustedY > 1f) {
                return null
            }

            adjustedX to adjustedY
        } else {
            textOverlay.x to textOverlay.y
        }

        // Convert ARGB color to FFmpeg format
        val alpha = (textOverlay.color shr 24 and 0xFF) / 255.0
        val red = (textOverlay.color shr 16 and 0xFF)
        val green = (textOverlay.color shr 8 and 0xFF)
        val blue = (textOverlay.color and 0xFF)

        val hexColor = String.format("%02X%02X%02X", red, green, blue)

        val referenceHeight = 600f
        val scaleFactor = video.height / referenceHeight
        val scaledFontSize = (textOverlay.fontSize * scaleFactor).toInt()

        val textWidth = textOverlay.text.length * scaledFontSize * 0.6f
        val textHeight = scaledFontSize * 1.2f

        val videoWidth = if (cropArea != null) {
            (video.width * cropArea.width).toInt()
        } else {
            video.width
        }
        val videoHeight = if (cropArea != null) {
            (video.height * cropArea.height).toInt()
        } else {
            video.height
        }

        val maxX = (videoWidth - textWidth).coerceAtLeast(0f) / videoWidth
        val maxY = (videoHeight - textHeight).coerceAtLeast(0f) / videoHeight

        val clampedX = textX.coerceIn(0f, maxX)
        val clampedY = textY.coerceIn(0f, maxY)

        // Escape text for FFmpeg (escape single quotes and special chars)
        val escapedText = textOverlay.text
            .replace("'", "'\\\\\\''")
            .replace(":", "\\:")

        return buildString {
            append("drawtext=")
            append("fontfile=/system/fonts/Roboto-Regular.ttf:")
            append("text='$escapedText':")
            append("fontsize=$scaledFontSize:")
            append("fontcolor=0x$hexColor@$alpha:")
            append("x=(w*${clampedX}):")
            append("y=(h*${clampedY}):")
            append("enable='between(t,${textOverlay.startTimeMs / 1000.0},${textOverlay.endTimeMs / 1000.0})'")
        }
    }
}
