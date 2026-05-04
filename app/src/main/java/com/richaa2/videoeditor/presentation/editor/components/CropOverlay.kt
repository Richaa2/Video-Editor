package com.richaa2.videoeditor.presentation.editor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.richaa2.videoeditor.domain.model.CropArea
import kotlin.math.max
import kotlin.math.min

enum class AspectRatio(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    PORTRAIT_9_16("9:16", 9f / 16f),
    LANDSCAPE_4_3("4:3", 4f / 3f)
}

@Composable
fun CropOverlay(
    cropArea: CropArea,
    aspectRatio: AspectRatio,
    videoWidth: Int,
    videoHeight: Int,
    onCropAreaChanged: (CropArea) -> Unit,
    modifier: Modifier = Modifier,
    showControls: Boolean = true
) {
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var dragHandle by remember { mutableStateOf<DragHandle?>(null) }

    var localCropArea by remember { mutableStateOf(cropArea) }

    LaunchedEffect(cropArea) {
        if (!isDragging) {
            localCropArea = cropArea
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewSize = it }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(aspectRatio, viewSize) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragHandle = detectHandle(
                                offset,
                                localCropArea,
                                viewSize,
                                videoWidth,
                                videoHeight
                            )
                            isDragging = true
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            localCropArea = updateCropArea(
                                localCropArea,
                                dragHandle,
                                dragAmount,
                                viewSize,
                                aspectRatio
                            )
                        },
                        onDragEnd = {
                            isDragging = false
                            dragHandle = null
                            onCropAreaChanged(localCropArea)
                        }
                    )
                }
        ) {
            if (viewSize.width == 0 || viewSize.height == 0) return@Canvas

            val videoBounds = calculateVideoBounds(
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                containerWidth = viewSize.width,
                containerHeight = viewSize.height
            )

            val cropRect = Rect(
                left = videoBounds.left + localCropArea.x * videoBounds.width,
                top = videoBounds.top + localCropArea.y * videoBounds.height,
                right = videoBounds.left + (localCropArea.x + localCropArea.width) * videoBounds.width,
                bottom = videoBounds.top + (localCropArea.y + localCropArea.height) * videoBounds.height
            )

            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, 0f),
                size = Size(viewSize.width.toFloat(), cropRect.top)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, cropRect.bottom),
                size = Size(viewSize.width.toFloat(), viewSize.height - cropRect.bottom)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, cropRect.top),
                size = Size(cropRect.left, cropRect.height)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(cropRect.right, cropRect.top),
                size = Size(viewSize.width - cropRect.right, cropRect.height)
            )

            if (showControls) {
                drawRect(
                    color = Color.White,
                    topLeft = cropRect.topLeft,
                    size = cropRect.size,
                    style = Stroke(width = 3f)
                )

                val gridColor = Color.White.copy(alpha = 0.5f)
                val gridThickness = 1f

                val verticalStep = cropRect.width / 3
                for (i in 1..2) {
                    drawLine(
                        color = gridColor,
                        start = Offset(cropRect.left + verticalStep * i, cropRect.top),
                        end = Offset(cropRect.left + verticalStep * i, cropRect.bottom),
                        strokeWidth = gridThickness
                    )
                }

                val horizontalStep = cropRect.height / 3
                for (i in 1..2) {
                    drawLine(
                        color = gridColor,
                        start = Offset(cropRect.left, cropRect.top + horizontalStep * i),
                        end = Offset(cropRect.right, cropRect.top + horizontalStep * i),
                        strokeWidth = gridThickness
                    )
                }

                val handleSize = 55f
                val handleColor = Color.White
                val handleThickness = 6f

                drawCornerHandle(
                    Offset(cropRect.left, cropRect.top),
                    handleSize,
                    handleColor,
                    handleThickness,
                    isTopLeft = true
                )
                drawCornerHandle(
                    Offset(cropRect.right, cropRect.top),
                    handleSize,
                    handleColor,
                    handleThickness,
                    isTopRight = true
                )
                drawCornerHandle(
                    Offset(cropRect.left, cropRect.bottom),
                    handleSize,
                    handleColor,
                    handleThickness,
                    isBottomLeft = true
                )
                drawCornerHandle(
                    Offset(cropRect.right, cropRect.bottom),
                    handleSize,
                    handleColor,
                    handleThickness,
                    isBottomRight = true
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCornerHandle(
    position: Offset,
    size: Float,
    color: Color,
    thickness: Float,
    isTopLeft: Boolean = false,
    isTopRight: Boolean = false,
    isBottomLeft: Boolean = false,
    isBottomRight: Boolean = false
) {
    val halfSize = size / 2

    when {
        isTopLeft -> {
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x + halfSize, position.y),
                strokeWidth = thickness
            )
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x, position.y + halfSize),
                strokeWidth = thickness
            )
        }

        isTopRight -> {
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x - halfSize, position.y),
                strokeWidth = thickness
            )
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x, position.y + halfSize),
                strokeWidth = thickness
            )
        }

        isBottomLeft -> {
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x + halfSize, position.y),
                strokeWidth = thickness
            )
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x, position.y - halfSize),
                strokeWidth = thickness
            )
        }

        isBottomRight -> {
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x - halfSize, position.y),
                strokeWidth = thickness
            )
            drawLine(
                color = color,
                start = position,
                end = Offset(position.x, position.y - halfSize),
                strokeWidth = thickness
            )
        }
    }
}

private enum class DragHandle {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT,
    TOP_EDGE, BOTTOM_EDGE, LEFT_EDGE, RIGHT_EDGE,
    CENTER
}

private fun calculateVideoBounds(
    videoWidth: Int,
    videoHeight: Int,
    containerWidth: Int,
    containerHeight: Int
): Rect {
    val videoAspectRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val containerAspectRatio = containerWidth.toFloat() / containerHeight.toFloat()

    return if (videoAspectRatio > containerAspectRatio) {
        val scaledHeight = containerWidth / videoAspectRatio
        val offsetY = (containerHeight - scaledHeight) / 2f
        Rect(
            left = 0f,
            top = offsetY,
            right = containerWidth.toFloat(),
            bottom = offsetY + scaledHeight
        )
    } else {
        val scaledWidth = containerHeight * videoAspectRatio
        val offsetX = (containerWidth - scaledWidth) / 2f
        Rect(
            left = offsetX,
            top = 0f,
            right = offsetX + scaledWidth,
            bottom = containerHeight.toFloat()
        )
    }
}

private fun detectHandle(
    offset: Offset,
    cropArea: CropArea,
    viewSize: IntSize,
    videoWidth: Int,
    videoHeight: Int
): DragHandle? {
    val handleTouchSize = 90f
    val edgeTouchSize = 40f

    val videoBounds = calculateVideoBounds(videoWidth, videoHeight, viewSize.width, viewSize.height)

    val cropRect = Rect(
        left = videoBounds.left + cropArea.x * videoBounds.width,
        top = videoBounds.top + cropArea.y * videoBounds.height,
        right = videoBounds.left + (cropArea.x + cropArea.width) * videoBounds.width,
        bottom = videoBounds.top + (cropArea.y + cropArea.height) * videoBounds.height
    )

    if (offset.x >= cropRect.left - handleTouchSize / 2 && offset.x <= cropRect.left + handleTouchSize / 2 &&
        offset.y >= cropRect.top - handleTouchSize / 2 && offset.y <= cropRect.top + handleTouchSize / 2
    ) {
        return DragHandle.TOP_LEFT
    }
    if (offset.x >= cropRect.right - handleTouchSize / 2 && offset.x <= cropRect.right + handleTouchSize / 2 &&
        offset.y >= cropRect.top - handleTouchSize / 2 && offset.y <= cropRect.top + handleTouchSize / 2
    ) {
        return DragHandle.TOP_RIGHT
    }
    if (offset.x >= cropRect.left - handleTouchSize / 2 && offset.x <= cropRect.left + handleTouchSize / 2 &&
        offset.y >= cropRect.bottom - handleTouchSize / 2 && offset.y <= cropRect.bottom + handleTouchSize / 2
    ) {
        return DragHandle.BOTTOM_LEFT
    }
    if (offset.x >= cropRect.right - handleTouchSize / 2 && offset.x <= cropRect.right + handleTouchSize / 2 &&
        offset.y >= cropRect.bottom - handleTouchSize / 2 && offset.y <= cropRect.bottom + handleTouchSize / 2
    ) {
        return DragHandle.BOTTOM_RIGHT
    }

    if (offset.y >= cropRect.top - edgeTouchSize / 2 && offset.y <= cropRect.top + edgeTouchSize / 2 &&
        offset.x >= cropRect.left + handleTouchSize && offset.x <= cropRect.right - handleTouchSize
    ) {
        return DragHandle.TOP_EDGE
    }
    if (offset.y >= cropRect.bottom - edgeTouchSize / 2 && offset.y <= cropRect.bottom + edgeTouchSize / 2 &&
        offset.x >= cropRect.left + handleTouchSize && offset.x <= cropRect.right - handleTouchSize
    ) {
        return DragHandle.BOTTOM_EDGE
    }
    if (offset.x >= cropRect.left - edgeTouchSize / 2 && offset.x <= cropRect.left + edgeTouchSize / 2 &&
        offset.y >= cropRect.top + handleTouchSize && offset.y <= cropRect.bottom - handleTouchSize
    ) {
        return DragHandle.LEFT_EDGE
    }
    if (offset.x >= cropRect.right - edgeTouchSize / 2 && offset.x <= cropRect.right + edgeTouchSize / 2 &&
        offset.y >= cropRect.top + handleTouchSize && offset.y <= cropRect.bottom - handleTouchSize
    ) {
        return DragHandle.RIGHT_EDGE
    }

    if (offset.x >= cropRect.left && offset.x <= cropRect.right &&
        offset.y >= cropRect.top && offset.y <= cropRect.bottom
    ) {
        return DragHandle.CENTER
    }

    return null
}

private fun updateCropArea(
    cropArea: CropArea,
    handle: DragHandle?,
    dragAmount: Offset,
    viewSize: IntSize,
    aspectRatio: AspectRatio
): CropArea {
    if (handle == null || viewSize.width == 0 || viewSize.height == 0) return cropArea

    val minSize = 0.1f
    val dragX = dragAmount.x / viewSize.width
    val dragY = dragAmount.y / viewSize.height

    var newX = cropArea.x
    var newY = cropArea.y
    var newWidth = cropArea.width
    var newHeight = cropArea.height

    when (handle) {
        DragHandle.TOP_LEFT -> {
            newX = (cropArea.x + dragX).coerceIn(0f, cropArea.x + cropArea.width - minSize)
            newY = (cropArea.y + dragY).coerceIn(0f, cropArea.y + cropArea.height - minSize)
            newWidth = cropArea.width + (cropArea.x - newX)
            newHeight = cropArea.height + (cropArea.y - newY)
        }

        DragHandle.TOP_RIGHT -> {
            newY = (cropArea.y + dragY).coerceIn(0f, cropArea.y + cropArea.height - minSize)
            newWidth = (cropArea.width + dragX).coerceAtLeast(minSize)
            newHeight = cropArea.height + (cropArea.y - newY)
        }

        DragHandle.BOTTOM_LEFT -> {
            newX = (cropArea.x + dragX).coerceIn(0f, cropArea.x + cropArea.width - minSize)
            newWidth = cropArea.width + (cropArea.x - newX)
            newHeight = (cropArea.height + dragY).coerceAtLeast(minSize)
        }

        DragHandle.BOTTOM_RIGHT -> {
            newWidth = (cropArea.width + dragX).coerceAtLeast(minSize)
            newHeight = (cropArea.height + dragY).coerceAtLeast(minSize)
        }

        DragHandle.TOP_EDGE -> {
            newY = (cropArea.y + dragY).coerceIn(0f, cropArea.y + cropArea.height - minSize)
            newHeight = cropArea.height + (cropArea.y - newY)
        }

        DragHandle.BOTTOM_EDGE -> {
            newHeight = (cropArea.height + dragY).coerceAtLeast(minSize)
        }

        DragHandle.LEFT_EDGE -> {
            newX = (cropArea.x + dragX).coerceIn(0f, cropArea.x + cropArea.width - minSize)
            newWidth = cropArea.width + (cropArea.x - newX)
        }

        DragHandle.RIGHT_EDGE -> {
            newWidth = (cropArea.width + dragX).coerceAtLeast(minSize)
        }

        DragHandle.CENTER -> {
            newX = (cropArea.x + dragX).coerceIn(0f, 1f - cropArea.width)
            newY = (cropArea.y + dragY).coerceIn(0f, 1f - cropArea.height)
        }
    }

    aspectRatio.ratio?.let { ratio ->
        if (handle != DragHandle.CENTER) {
            val currentRatio = newWidth / newHeight
            if (currentRatio > ratio) {
                newWidth = newHeight * ratio
            } else {
                newHeight = newWidth / ratio
            }
        }
    }

    newWidth = newWidth.coerceIn(minSize, 1f)
    newHeight = newHeight.coerceIn(minSize, 1f)

    newX = newX.coerceIn(0f, max(0f, 1f - newWidth))
    newY = newY.coerceIn(0f, max(0f, 1f - newHeight))

    return CropArea(
        x = newX,
        y = newY,
        width = newWidth,
        height = newHeight
    )
}
