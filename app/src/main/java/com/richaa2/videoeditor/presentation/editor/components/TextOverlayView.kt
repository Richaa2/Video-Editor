package com.richaa2.videoeditor.presentation.editor.components

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.richaa2.videoeditor.domain.model.TextOverlay

@Composable
fun TextOverlayView(
    textOverlays: List<TextOverlay>,
    selectedOverlayId: String?,
    videoWidth: Int,
    videoHeight: Int,
    onOverlaySelected: (String?) -> Unit,
    onOverlayPositionChanged: (id: String, x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewSize = it }
            .pointerInput(Unit) {
                detectTapGestures {
                    onOverlaySelected(null)
                }
            }
    ) {
        if (viewSize.width > 0 && viewSize.height > 0 && videoWidth > 0 && videoHeight > 0) {
            textOverlays.forEach { overlay ->
                DraggableTextOverlay(
                    overlay = overlay,
                    isSelected = overlay.id == selectedOverlayId,
                    viewSize = viewSize,
                    videoWidth = videoWidth,
                    videoHeight = videoHeight,
                    onSelect = { onOverlaySelected(overlay.id) },
                    onPositionChanged = { x, y ->
                        onOverlayPositionChanged(overlay.id, x, y)
                    }
                )
            }
        }
    }
}

@Composable
private fun DraggableTextOverlay(
    overlay: TextOverlay,
    isSelected: Boolean,
    viewSize: IntSize,
    videoWidth: Int,
    videoHeight: Int,
    onSelect: () -> Unit,
    onPositionChanged: (x: Float, y: Float) -> Unit
) {
    val density = LocalDensity.current

    val videoBounds = remember(videoWidth, videoHeight, viewSize) {
        calculateVideoBounds(videoWidth, videoHeight, viewSize.width, viewSize.height)
    }

    var offsetX by remember(overlay.id, videoBounds) {
        mutableStateOf(videoBounds.left + overlay.x * videoBounds.width)
    }
    var offsetY by remember(overlay.id, videoBounds) {
        mutableStateOf(videoBounds.top + overlay.y * videoBounds.height)
    }

    var textSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(overlay.x, overlay.y, videoBounds) {
        offsetX = videoBounds.left + overlay.x * videoBounds.width
        offsetY = videoBounds.top + overlay.y * videoBounds.height
    }

    val isOutOfBounds = remember(offsetX, offsetY, textSize, videoBounds) {
        val rightEdge = offsetX + textSize.width
        val bottomEdge = offsetY + textSize.height

        offsetX < videoBounds.left || offsetY < videoBounds.top ||
                rightEdge > videoBounds.right ||
                bottomEdge > videoBounds.bottom
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
            .onSizeChanged { textSize = it }
            .then(
                if (isSelected) {
                    val borderColor = if (isOutOfBounds) Color.Red else Color.White
                    Modifier.border(2.dp, borderColor, RoundedCornerShape(4.dp))
                } else {
                    Modifier
                }
            )
            .padding(4.dp)
            .pointerInput(overlay.id) {
                detectTapGestures {
                    onSelect()
                }
            }
            .pointerInput(overlay.id) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()

                        val newOffsetX = offsetX + dragAmount.x
                        val newOffsetY = offsetY + dragAmount.y

                        val maxX =
                            (videoBounds.right - textSize.width).coerceAtLeast(videoBounds.left)
                        val maxY =
                            (videoBounds.bottom - textSize.height).coerceAtLeast(videoBounds.top)

                        offsetX = newOffsetX.coerceIn(videoBounds.left, maxX)
                        offsetY = newOffsetY.coerceIn(videoBounds.top, maxY)
                    },
                    onDragEnd = {
                        val newX = if (videoBounds.width > 0) {
                            ((offsetX - videoBounds.left) / videoBounds.width).coerceIn(0f, 1f)
                        } else 0f
                        val newY = if (videoBounds.height > 0) {
                            ((offsetY - videoBounds.top) / videoBounds.height).coerceIn(0f, 1f)
                        } else 0f

                        onPositionChanged(newX, newY)
                    }
                )
            }
    ) {
        Text(
            text = overlay.text,
            color = Color(overlay.color),
            fontSize = overlay.fontSize.sp,
            style = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black,
                    offset = androidx.compose.ui.geometry.Offset(1f, 1f),
                    blurRadius = 3f
                )
            )
        )
    }
}

private data class Rect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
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
