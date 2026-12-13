package com.somalikeyboard.app.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.somalikeyboard.app.keyboard.ClipItem
import com.somalikeyboard.app.keyboard.ClipboardActionMode
import com.somalikeyboard.app.keyboard.KeyboardColors
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardState

@Composable
fun ClipboardPage(state: KeyboardState, colors: KeyboardColors, controller: KeyboardController) {
    val selectedCount = state.selectedClipIds.count { id -> state.clips.any { it.id == id } }
    val clips = state.clips.toList()
    val recentClips = clips.filter { !it.pinned }
    val pinnedClips = clips.filter { it.pinned }
    val visibleRecentClips = if (state.clipboardExpanded) recentClips else recentClips.take(3)
    val canToggleExpanded = clips.size > 3

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (state.clipboardManagementMode) {
                ManagementHeader(state, selectedCount, colors, controller)
            } else {
                ClipboardHeader(colors, controller)
            }

            if (clips.isEmpty()) {
                EmptyClipboard(colors)
            } else {
                if (!state.clipboardManagementMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Recent",
                            color = colors.fg2,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        if (canToggleExpanded) {
                            Text(
                                if (state.clipboardExpanded) "Show less" else "Show more",
                                color = colors.fg2,
                                fontSize = 15.sp,
                                modifier = Modifier.keyPressGesture("cliptoggleexpanded", controller),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(
                            when {
                                state.clipboardManagementMode -> 248.dp
                                else -> 206.dp
                            },
                        )
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ClipGrid(visibleRecentClips, state, colors, controller)
                    if (pinnedClips.isNotEmpty()) {
                        if (!state.clipboardManagementMode) {
                            Text(
                                "Pinned",
                                color = colors.fg2,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                        ClipGrid(pinnedClips, state, colors, controller)
                    }
                    Box(Modifier.height(28.dp))
                }
            }
        }
        if (!state.clipboardManagementMode) {
            ClipboardBackspaceButton(
                colors = colors,
                controller = controller,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun ClipboardBackspaceButton(
    colors: KeyboardColors,
    controller: KeyboardController,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.keySpecial)
            .keyPressGesture("bs", controller),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Backspace",
            tint = colors.fg,
            modifier = Modifier.size(25.dp),
        )
    }
}

@Composable
private fun ClipGrid(
    clips: List<ClipItem>,
    state: KeyboardState,
    colors: KeyboardColors,
    controller: KeyboardController,
) {
    clips.chunked(3).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            row.forEach { clip ->
                ClipCard(
                    clip = clip,
                    selected = state.selectedClipIds.contains(clip.id),
                    managementMode = state.clipboardManagementMode,
                    colors = colors,
                    controller = controller,
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun EmptyClipboard(colors: KeyboardColors) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(248.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No items", color = colors.fg2, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Text(
                "Copied text and images will appear here.",
                color = colors.fg,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun ClipboardHeader(colors: KeyboardColors, controller: KeyboardController) {
    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(31.dp).clip(RoundedCornerShape(7.dp)).keyPressGesture("abc", controller),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Keyboard, contentDescription = "Back to keyboard", tint = colors.fg, modifier = Modifier.size(22.dp))
        }
        Box(Modifier.width(1.dp).height(22.dp).background(colors.line))
        Text("Clipboard", color = colors.fg, fontSize = 24.sp, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
        HeaderIcon("cliptogglepinselected", colors, controller) {
            TiltedPinIcon(tint = colors.fg, modifier = Modifier.size(27.dp))
        }
        HeaderIcon("clipmanage", colors, controller) {
            LineTrashIcon(tint = colors.fg, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun ManagementHeader(
    state: KeyboardState,
    selectedCount: Int,
    colors: KeyboardColors,
    controller: KeyboardController,
) {
    val deleteMode = state.clipboardActionMode == ClipboardActionMode.DELETE

    Row(
        modifier = Modifier.fillMaxWidth().height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HeaderIcon("clipselectionclear", colors, controller) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit selection", tint = colors.fg, modifier = Modifier.size(23.dp))
        }
        Box(Modifier.width(1.dp).height(22.dp).background(colors.line))
        SelectionChip("All", "selectallclips", colors, controller)
        Text(selectedCount.toString(), color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Box(Modifier.weight(1f))
        if (deleteMode) {
            HeaderIcon("clipdeleteselected", colors, controller) {
                LineTrashIcon(tint = if (selectedCount > 0) colors.fg else colors.fg2, modifier = Modifier.size(28.dp))
            }
        } else {
            HeaderIcon("cliptogglepinselected", colors, controller) {
                TiltedPinIcon(tint = if (selectedCount > 0) colors.fg else colors.fg2, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun TiltedPinIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.rotate(35f)) {
        val strokeWidth = size.minDimension * 0.12f
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(size.width * 0.25f, size.height * 0.20f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.75f, size.height * 0.20f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawPath(
            path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.35f, size.height * 0.24f)
                lineTo(size.width * 0.40f, size.height * 0.50f)
                lineTo(size.width * 0.27f, size.height * 0.64f)
                lineTo(size.width * 0.73f, size.height * 0.64f)
                lineTo(size.width * 0.60f, size.height * 0.50f)
                lineTo(size.width * 0.65f, size.height * 0.24f)
            },
            color = tint,
            style = stroke,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(size.width * 0.50f, size.height * 0.62f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.50f, size.height * 0.88f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun LineTrashIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.13f
        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        drawPath(
            path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.39f, size.height * 0.20f)
                lineTo(size.width * 0.39f, size.height * 0.12f)
                lineTo(size.width * 0.61f, size.height * 0.12f)
                lineTo(size.width * 0.61f, size.height * 0.20f)
            },
            color = tint,
            style = stroke,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(size.width * 0.22f, size.height * 0.24f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.78f, size.height * 0.24f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawPath(
            path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.27f, size.height * 0.32f)
                lineTo(size.width * 0.32f, size.height * 0.83f)
                quadraticTo(
                    size.width * 0.33f,
                    size.height * 0.90f,
                    size.width * 0.40f,
                    size.height * 0.90f,
                )
                lineTo(size.width * 0.60f, size.height * 0.90f)
                quadraticTo(
                    size.width * 0.67f,
                    size.height * 0.90f,
                    size.width * 0.68f,
                    size.height * 0.83f,
                )
                lineTo(size.width * 0.73f, size.height * 0.32f)
            },
            color = tint,
            style = stroke,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(size.width * 0.43f, size.height * 0.43f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.43f, size.height * 0.76f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(size.width * 0.57f, size.height * 0.43f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.57f, size.height * 0.76f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun HeaderIcon(
    action: String,
    colors: KeyboardColors,
    controller: KeyboardController,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier.size(32.dp).clip(CircleShape).keyPressGesture(action, controller),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun SelectionChip(
    label: String,
    action: String,
    colors: KeyboardColors,
    controller: KeyboardController,
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(colors.app2)
            .keyPressGesture(action, controller)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = label, tint = colors.fg2, modifier = Modifier.size(15.dp))
        Text(label, color = colors.fg, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun ClipCard(
    clip: ClipItem,
    selected: Boolean,
    managementMode: Boolean,
    colors: KeyboardColors,
    controller: KeyboardController,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.app2)
            .then(if (selected) Modifier.border(1.dp, colors.accent, RoundedCornerShape(12.dp)) else Modifier)
            .keyPressGesture("clip:${clip.id}", controller)
            .padding(9.dp),
    ) {
        if (clip.imagePath != null) {
            val bitmap = remember(clip.imagePath) {
                decodeSampledBitmap(clip.imagePath, requiredWidth = 512, requiredHeight = 512)
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Clipboard image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
        } else {
            Text(
                clip.text,
                color = colors.fg,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (clip.pinned && !managementMode) {
            TiltedPinIcon(tint = colors.fg2, modifier = Modifier.align(Alignment.BottomEnd).size(15.dp))
        }
        if (managementMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(25.dp)
                    .clip(CircleShape)
                    .background(colors.app.copy(alpha = 0.72f))
                    .keyPressGesture("selectclip:${clip.id}", controller),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (selected) "Selected" else "Select clip",
                    tint = if (selected) colors.accent else colors.fg,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
