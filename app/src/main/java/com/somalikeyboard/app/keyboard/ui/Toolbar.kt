package com.somalikeyboard.app.keyboard.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.somalikeyboard.app.keyboard.KeyboardColors
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardState

/** The toolbar row shown above the key pages. */
@Composable
fun Toolbar(
    state: KeyboardState,
    colors: KeyboardColors,
    controller: KeyboardController,
    modifier: Modifier = Modifier,
) {
    val chipBackground = Color(0.5f, 0.5f, 0.5f, 0.18f)
    val textShortcut = if (state.translateOpen) null else state.textShortcuts.firstOrNull {
        state.textShortcutToken.isNotEmpty() && it.shortcut.startsWith(state.textShortcutToken, ignoreCase = true)
    }
    val latestClip = if (state.translateOpen) null else state.clips
            .takeUnless { state.clipboardSuggestionSuppressed }
            .orEmpty()
            .filterNot { it.text == "Image" && it.imagePath == null }
            .filterNot { (it.imagePath ?: it.text) in state.deletedClipKeys }
            .filterNot { (it.imagePath ?: it.text) in state.usedRecommendationClipIds }
            .maxByOrNull { it.createdAt }
    val predictionSuggestions = state.predictionSuggestions.takeIf {
        !state.translateOpen && textShortcut == null && it.isNotEmpty()
    }.orEmpty()
    val nextWordSuggestions = state.nextWordPredictionSuggestions.takeIf {
        !state.translateOpen && textShortcut == null && it.isNotEmpty()
    }.orEmpty()
    val emojiSuggestions = state.emojiSuggestions.takeIf {
        !state.translateOpen && textShortcut == null && it.isNotEmpty()
    }.orEmpty()
    val savePromptActive = state.predictionSavePrompt.isNotEmpty() && state.textShortcutToken.isNotEmpty()
    val predictionItems = if (savePromptActive) {
        listOf(
            "prediction:${state.textShortcutToken}" to state.textShortcutToken,
            "prediction:${state.textShortcutToken}" to state.predictionSavePrompt,
        )
    } else {
        predictionSuggestions.map { "prediction:$it" to it }
    }
    val combinedSuggestions = (emojiSuggestions.map { "emojiprediction:$it" to it } +
        predictionItems +
        nextWordSuggestions.map { "nextprediction:$it" to it }).take(12)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (combinedSuggestions.isNotEmpty()) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val suggestionWidth = maxWidth / 3
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = if (combinedSuggestions.size < 3) Arrangement.Center else Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    combinedSuggestions.forEach { (keyId, suggestion) ->
                        val itemWidth = if (savePromptActive && suggestion == state.predictionSavePrompt) {
                            suggestionWidth * 2
                        } else {
                            suggestionWidth
                        }
                        Box(Modifier.width(itemWidth), contentAlignment = Alignment.Center) {
                            Text(
                                suggestion,
                                color = if (savePromptActive && suggestion == state.predictionSavePrompt) colors.accent else colors.fg,
                                fontSize = if (keyId.startsWith("emojiprediction:")) 22.sp else 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .keyPressGesture(keyId, controller)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            return@Row
        }

        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (textShortcut != null) {
                Text(
                    textShortcut.shortcut,
                    color = colors.fg,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                ToolbarIconChip("emoji", controller, chipBackground) {
                    Icon(Icons.Filled.Mood, contentDescription = "Emoji", tint = colors.fg, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (textShortcut == null && latestClip == null) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                ToolbarIconChip("translate", controller, chipBackground) {
                    val tint = if (state.translateOpen) colors.accent else colors.fg
                    Icon(Icons.Filled.Translate, contentDescription = "Translate", tint = tint, modifier = Modifier.size(19.dp))
                }
            }
        }
        if (textShortcut != null) {
            Box(Modifier.weight(2f), contentAlignment = Alignment.Center) {
                Text(
                    textShortcut.phrase,
                    color = colors.fg,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.keyPressGesture("shortcut:${textShortcut.id}", controller),
                )
            }
        } else if (latestClip != null) {
            Box(Modifier.weight(2f), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(chipBackground)
                        .keyPressGesture("cliplatest", controller)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (latestClip.imagePath != null) {
                        val bitmap = remember(latestClip.imagePath) {
                            BitmapFactory.decodeFile(latestClip.imagePath)
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Latest image",
                                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(5.dp)),
                            )
                        } else {
                            Text("Image", color = colors.fg, fontSize = 16.sp, maxLines = 1)
                        }
                    } else {
                        Text(
                            latestClip.text,
                            color = colors.fg,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                ToolbarIconChip("tool", controller, chipBackground) {
                    Icon(Icons.Filled.Settings, contentDescription = "Toolbar shortcut", tint = colors.fg, modifier = Modifier.size(19.dp))
                }
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (textShortcut != null) {
                Text(
                    textShortcut.shortcut,
                    color = colors.fg,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                ToolbarIconChip("clipboard", controller, chipBackground) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = "Clipboard", tint = colors.fg, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}
