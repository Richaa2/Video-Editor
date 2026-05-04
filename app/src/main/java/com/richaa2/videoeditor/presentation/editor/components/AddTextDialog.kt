package com.richaa2.videoeditor.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.richaa2.videoeditor.domain.model.TextOverlay



@Composable
fun AddTextDialog(
    existingOverlay: TextOverlay?,
    videoDurationMs: Long,
    onConfirm: (TextOverlay) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = existingOverlay != null
    var text by remember { mutableStateOf(existingOverlay?.text ?: "") }
    var fontSize by remember { mutableIntStateOf(existingOverlay?.fontSize ?: 24) }
    var selectedColor by remember { mutableIntStateOf(existingOverlay?.color ?: textColorPalette[0]) }

    val startTimeRatio = 0f
    val endTimeRatio = 1f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "Edit Text" else "Add Text")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Font size: $fontSize",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = fontSize.toFloat(),
                    onValueChange = { fontSize = it.toInt() },
                    valueRange = 16f..72f,
                    steps = 0,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Color",
                    style = MaterialTheme.typography.bodyMedium
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(textColorPalette) { color ->
                        val isSelected = color == selectedColor
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    } else {
                                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    }
                                )
                                .clickable { selectedColor = color }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (text.isNotBlank()) {
                        val overlay = TextOverlay(
                            id = existingOverlay?.id ?: java.util.UUID.randomUUID().toString(),
                            text = text.trim(),
                            x = existingOverlay?.x ?: 0.3f,
                            y = existingOverlay?.y ?: 0.4f,
                            fontSize = fontSize,
                            color = selectedColor,
                            startTimeMs = (startTimeRatio * videoDurationMs).toLong(),
                            endTimeMs = (endTimeRatio * videoDurationMs).toLong().coerceAtLeast(1L)
                        )
                        onConfirm(overlay)
                    }
                },
                enabled = text.isNotBlank()
            ) {
                Text(if (isEditing) "Save" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

val textColorPalette = listOf(
    0xFFFFFFFF.toInt(),
    0xFF000000.toInt(),
    0xFFFF0000.toInt(),
    0xFF2196F3.toInt(),
    0xFF4CAF50.toInt(),
    0xFFFFEB3B.toInt(),
    0xFFFF9800.toInt(),
    0xFF9C27B0.toInt(),
)