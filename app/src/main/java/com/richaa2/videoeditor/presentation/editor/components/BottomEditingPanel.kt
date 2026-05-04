package com.richaa2.videoeditor.presentation.editor.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.richaa2.videoeditor.domain.model.CropArea
import com.richaa2.videoeditor.domain.model.TextOverlay
import com.richaa2.videoeditor.domain.model.TimeRange
import com.richaa2.videoeditor.domain.model.Video
import com.richaa2.videoeditor.presentation.editor.EditMode
import kotlinx.coroutines.launch

@Composable
fun BottomEditingPanel(
    currentMode: EditMode,
    onModeSelected: (EditMode) -> Unit,
    video: Video?,
    trimRange: TimeRange?,
    currentPosition: Long,
    onTrimRangeChanged: (TimeRange) -> Unit,
    cropArea: CropArea?,
    onCropAreaChanged: (CropArea) -> Unit,
    selectedAspectRatio: AspectRatio,
    onAspectRatioSelected: (AspectRatio) -> Unit,
    onResetCrop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    textOverlays: List<TextOverlay> = emptyList(),
    selectedTextOverlayId: String? = null,
    videoDurationMs: Long = 0L,
    onAddText: () -> Unit = {},
    onEditText: (TextOverlay) -> Unit = {},
    onUpdateText: (TextOverlay) -> Unit = {},
    onDeleteText: (TextOverlay) -> Unit = {},
    onSelectText: (String?) -> Unit = {},
    onApplyEdits: () -> Unit = {},
    onTogglePanel: () -> Unit = {},
    hasEdits: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        initialPage = currentMode.ordinal,
        pageCount = { EditMode.entries.size }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(currentMode) {
        if (pagerState.currentPage != currentMode.ordinal) {
            pagerState.animateScrollToPage(currentMode.ordinal)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val newMode = EditMode.entries[pagerState.currentPage]
        if (newMode != currentMode) {
            onModeSelected(newMode)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    EditModeTab.entries.forEach { tab ->
                        Tab(
                            selected = pagerState.currentPage == tab.ordinal,
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(tab.ordinal)
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            text = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }


                if (hasEdits) {
                    IconButton(onClick = onApplyEdits) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Apply edits"
                        )
                    }
                }
                IconButton(onClick = onTogglePanel) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Hide panel"
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }


            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) { page ->
                when (page) {
                    EditMode.TRIM.ordinal -> {
                        if (video != null) {
                            TrimPanel(
                                video = video,
                                trimRange = trimRange,
                                currentPosition = currentPosition,
                                onTrimRangeChanged = onTrimRangeChanged,
                                onSeekTo = onSeekTo
                            )
                        }
                    }

                    EditMode.CROP.ordinal -> {
                        if (video != null && cropArea != null) {
                            CropPanel(
                                video = video,
                                cropArea = cropArea,
                                selectedAspectRatio = selectedAspectRatio,
                                onAspectRatioSelected = onAspectRatioSelected,
                                onReset = onResetCrop
                            )
                        }
                    }

                    EditMode.TEXT.ordinal -> TextPanel(
                        textOverlays = textOverlays,
                        selectedOverlayId = selectedTextOverlayId,
                        videoDurationMs = videoDurationMs,
                        onAddText = onAddText,
                        onEditText = onEditText,
                        onUpdateText = onUpdateText,
                        onDeleteText = onDeleteText,
                        onSelectText = onSelectText
                    )
                }
            }
        }
    }
}

private enum class EditModeTab(val label: String, val icon: ImageVector) {
    TRIM("Trim", Icons.Default.ContentCut),
    CROP("Crop", Icons.Default.Crop),
    TEXT("Text", Icons.Default.TextFields)
}


