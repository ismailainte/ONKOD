package com.somalikeyboard.app.keyboard.ui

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.somalikeyboard.app.keyboard.ClipItem
import com.somalikeyboard.app.keyboard.KeyboardColors
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardState

@Composable
fun ClipboardPage(state: KeyboardState, colors: KeyboardColors, controller: KeyboardController) {
    val recent = state.clips.filter { !it.pinned }
    val pinned = state.clips.filter { it.pinned }
    val selectedCount = state.selectedClipIds.count { id -> state.clips.any { it.id == id } }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).keyPressGesture("abc", controller),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Keyboard, contentDescription = "Back to keyboard", tint = colors.fg, modifier = Modifier.size(20.dp))
            }
            Box(Modifier.width(1.dp).height(18.dp).background(colors.line))
            SelectionChip("All", "selectallclips", colors, controller)
            SelectionChip("Recent", "selectrecentclips", colors, controller)
            SelectionChip("Pinned", "selectpinnedclips", colors, controller)
            Text(selectedCount.toString(), color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Box(Modifier.width(1.dp).height(18.dp).background(colors.line))
            Text(
                "Delete",
                color = if (selectedCount > 0) colors.fg else colors.fg2,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.keyPressGesture("clipdeleteselected", controller),
            )
            Box(Modifier.weight(1f))
            Box(
                Modifier.size(30.dp).clip(CircleShape).keyPressGesture("clipsave", controller),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Save, contentDescription = "Save current text", tint = colors.fg, modifier = Modifier.size(19.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("Recent", color = colors.fg2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
            ClipGrid(recent, state.selectedClipIds, colors, controller, pinnedSection = false)
            Text("Pinned", color = colors.fg2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
            ClipGrid(pinned, state.selectedClipIds, colors, controller, pinnedSection = true)
        }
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
private fun ClipGrid(
    clips: List<ClipItem>,
    selectedClipIds: List<String>,
    colors: KeyboardColors,
    controller: KeyboardController,
    pinnedSection: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        clips.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                pair.forEach { clip ->
                    ClipCard(
                        clip,
                        selected = selectedClipIds.contains(clip.id),
                        colors,
                        controller,
                        pinnedSection,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ClipCard(
    clip: ClipItem,
    selected: Boolean,
    colors: KeyboardColors,
    controller: KeyboardController,
    pinnedSection: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(76.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.app2)
            .then(
                if (selected) Modifier.border(1.dp, colors.accent, RoundedCornerShape(12.dp)) else Modifier
            )
            .keyPressGesture("clip:${clip.id}", controller)
            .padding(9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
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
        Column(Modifier.padding(start = 22.dp)) {
            Text(
                clip.text,
                color = colors.fg,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .keyPressGesture("clipdelete:${clip.id}", controller),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete clip", tint = colors.fg2, modifier = Modifier.size(15.dp))
                }
                Text(
                    if (pinnedSection) "unpin" else "pin",
                    color = if (pinnedSection) colors.accent else colors.fg2,
                    fontSize = 11.sp,
                    modifier = Modifier.keyPressGesture("pin:${clip.id}", controller),
                )
            }
        }
    }
}
