package com.somalikeyboard.app.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.somalikeyboard.app.keyboard.EmojiCategory
import com.somalikeyboard.app.keyboard.EmojiData
import com.somalikeyboard.app.keyboard.EmojiVariants
import com.somalikeyboard.app.keyboard.KeyboardColors
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardState

private fun iconFor(category: EmojiCategory): ImageVector = when (category) {
    EmojiCategory.RECENT -> Icons.Filled.History
    EmojiCategory.SMILEY -> Icons.Filled.EmojiEmotions
    EmojiCategory.ANIMAL -> Icons.Filled.Pets
    EmojiCategory.FOOD -> Icons.Filled.Restaurant
    EmojiCategory.TRAVEL -> Icons.Filled.Flight
    EmojiCategory.SPORT -> Icons.Filled.SportsSoccer
    EmojiCategory.OBJECT -> Icons.Filled.Category
    EmojiCategory.SYMBOL -> Icons.Filled.Tag
    EmojiCategory.FLAG -> Icons.Filled.Flag
}

private data class EmojiVariantPicker(val base: String, val variants: List<String>)

@Composable
fun EmojiPage(state: KeyboardState, colors: KeyboardColors, controller: KeyboardController) {
    var variantPicker by remember { mutableStateOf<EmojiVariantPicker?>(null) }
    val displayEmojis = EmojiVariants.displayForCategory(
        state.category,
        state.preferredEmojiVariants,
        state.recentEmojis,
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TabChip("search", controller) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "Search emoji",
                        tint = colors.fg.copy(alpha = 0.55f),
                        modifier = Modifier.size(19.dp),
                    )
                }
                Box(Modifier.width(1.dp).height(16.dp).background(colors.line))
                EmojiCategory.entries.forEach { category ->
                    val selected = state.category == category
                    TabChip("cat:${category.id}", controller) {
                        Icon(
                            iconFor(category),
                            contentDescription = category.id,
                            tint = if (selected) colors.accent else colors.fg.copy(alpha = 0.55f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                TabChip("bs", controller) {
                    Icon(
                        Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = colors.fg.copy(alpha = 0.76f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier.fillMaxWidth().height(218.dp),
            ) {
                items(displayEmojis) { emoji ->
                    val variants = EmojiVariants.variantsFor(state.category, emoji)
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .pointerInput(emoji, variants) {
                                detectTapGestures(
                                    onLongPress = {
                                        if (variants.isNotEmpty()) {
                                            variantPicker = EmojiVariantPicker(
                                                EmojiVariants.baseFor(emoji),
                                                variants,
                                            )
                                        }
                                    },
                                    onTap = {
                                        variantPicker = null
                                        controller.insertEmoji(emoji)
                                    },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(emoji, fontSize = 23.sp)
                    }
                }
            }
        }

        variantPicker?.let { picker ->
            EmojiVariantRow(
                picker = picker,
                colors = colors,
                controller = controller,
                onDismiss = { variantPicker = null },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun EmojiVariantRow(
    picker: EmojiVariantPicker,
    colors: KeyboardColors,
    controller: KeyboardController,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .background(colors.app2, RoundedCornerShape(20.dp))
            .border(1.dp, colors.line, RoundedCornerShape(20.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        picker.variants.forEach { variant ->
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .pointerInput(variant) {
                        detectTapGestures {
                            controller.selectEmojiVariant(picker.base, variant)
                            onDismiss()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(variant, fontSize = 23.sp)
            }
        }
    }
}
