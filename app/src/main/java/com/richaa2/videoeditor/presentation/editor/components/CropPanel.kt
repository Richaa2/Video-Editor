package com.richaa2.videoeditor.presentation.editor.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.richaa2.videoeditor.domain.model.CropArea
import com.richaa2.videoeditor.domain.model.Video

@Composable
fun CropPanel(
    video: Video,
    cropArea: CropArea,
    selectedAspectRatio: AspectRatio,
    onAspectRatioSelected: (AspectRatio) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                text = "Crop Video",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.height(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset crop",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
            }
        }


        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CropDimensionCard(
                label = "Width",
                value = "${(cropArea.width * video.width).toInt()}px",
                modifier = Modifier.weight(1f)
            )
            CropDimensionCard(
                label = "Height",
                value = "${(cropArea.height * video.height).toInt()}px",
                modifier = Modifier.weight(1f)
            )
            CropDimensionCard(
                label = "Area",
                value = "${(cropArea.width * cropArea.height * 100).toInt()}%",
                modifier = Modifier.weight(1f)
            )
        }


        Text(
            text = "Aspect Ratio",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AspectRatio.entries) { ratio ->
                AspectRatioChip(
                    aspectRatio = ratio,
                    isSelected = ratio == selectedAspectRatio,
                    onClick = { onAspectRatioSelected(ratio) }
                )
            }
        }
    }
}

@Composable
private fun CropDimensionCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AspectRatioChip(
    aspectRatio: AspectRatio,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(
                text = aspectRatio.label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        modifier = modifier
    )
}
