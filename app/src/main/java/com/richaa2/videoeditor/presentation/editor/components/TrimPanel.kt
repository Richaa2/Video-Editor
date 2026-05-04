package com.richaa2.videoeditor.presentation.editor.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.util.TimeUtils.formatDuration
import com.richaa2.videoeditor.data.source.VideoFileHelper.Companion.formatDuration
import com.richaa2.videoeditor.domain.model.TimeRange
import com.richaa2.videoeditor.domain.model.Video


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrimPanel(
    video: Video,
    trimRange: TimeRange?,
    currentPosition: Long,
    onTrimRangeChanged: (TimeRange) -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentRange = trimRange ?: TimeRange(0L, video.duration)

    var startPosition by remember(currentRange) {
        mutableStateOf(currentRange.startMs.toFloat())
    }
    var endPosition by remember(currentRange) {
        mutableStateOf(currentRange.endMs.toFloat())
    }
    var thumbnailStripSize by remember { mutableStateOf(IntSize.Zero) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Trim Video",
                style = MaterialTheme.typography.titleMedium
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = formatDuration(endPosition.toLong() - startPosition.toLong()),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .onSizeChanged { thumbnailStripSize = it }
        ) {
            ThumbnailStrip(
                video = video,
                modifier = Modifier.fillMaxSize()
            )

            if (thumbnailStripSize.width > 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stripWidth = thumbnailStripSize.width.toFloat()
                    val stripHeight = thumbnailStripSize.height.toFloat()

                    val startPixel = (startPosition / video.duration) * stripWidth
                    val endPixel = (endPosition / video.duration) * stripWidth

                    drawRect(
                        color = Color.Black.copy(alpha = 0.5f),
                        topLeft = Offset(0f, 0f),
                        size = Size(startPixel, stripHeight)
                    )

                    drawRect(
                        color = Color.Black.copy(alpha = 0.5f),
                        topLeft = Offset(endPixel, 0f),
                        size = Size(stripWidth - endPixel, stripHeight)
                    )
                }
            }
        }

        RangeSlider(
            value = startPosition..endPosition,
            onValueChange = { range ->
                val minDuration = 1000f
                val newStart = range.start
                val newEnd = range.endInclusive

                if (newEnd - newStart >= minDuration) {
                    startPosition = newStart
                    endPosition = newEnd
                }
            },
            onValueChangeFinished = {
                val newTrimRange = TimeRange(
                    startMs = startPosition.toLong(),
                    endMs = endPosition.toLong()
                )
                onTrimRangeChanged(newTrimRange)

                if (currentPosition < newTrimRange.startMs) {
                    onSeekTo(newTrimRange.startMs)
                } else if (currentPosition > newTrimRange.endMs) {
                    onSeekTo(newTrimRange.startMs)
                }
            },
            valueRange = 0f..video.duration.toFloat(),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(startPosition.toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatDuration(endPosition.toLong()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onSeekTo(startPosition.toLong()) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Preview from start",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Preview Start")
            }

            OutlinedButton(
                onClick = { onSeekTo(endPosition.toLong()) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Preview from end",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Preview End")
            }
        }
    }
}
