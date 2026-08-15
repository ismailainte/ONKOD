package com.somalikeyboard.app.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.somalikeyboard.app.keyboard.KeyboardColors
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardState
import com.somalikeyboard.app.keyboard.Lang
import com.somalikeyboard.app.keyboard.Page
import com.somalikeyboard.app.keyboard.TranslateLanguagePicker
import com.somalikeyboard.app.keyboard.keyboardColorsFor
import androidx.compose.ui.window.Dialog

/**
 * The complete keyboard surface: toolbar, active page, home indicator, and the transient
 * toast bubble. Used both by [com.somalikeyboard.app.ime.SomaliKeyboardService] (the real
 * IME) and the live preview embedded in [com.somalikeyboard.app.MainActivity].
 */
@Composable
fun KeyboardScreen(
    state: KeyboardState,
    controller: KeyboardController,
    modifier: Modifier = Modifier,
) {
    val colors = keyboardColorsFor(state.resolvedTheme)

    Box(modifier = modifier.fillMaxWidth().background(colors.bg)) {
        Column(Modifier.fillMaxWidth()) {
            if (state.page != Page.CLIP) {
                if (state.translateOpen) {
                    TranslatePanel(state, colors, controller)
                }
                Toolbar(state, colors, controller)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PaddingValues(start = 7.dp, end = 7.dp, top = 9.dp, bottom = 11.dp)),
            ) {
                when (state.page) {
                    Page.ABC -> AbcPage(state, colors, controller)
                    Page.SYM1 -> SymbolsPage1(state, colors, controller)
                    Page.SYM2 -> SymbolsPage2(state, colors, controller)
                    Page.EMOJI -> EmojiPage(state, colors, controller)
                    Page.CLIP -> ClipboardPage(state, colors, controller)
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth().height(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .width(108.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.fg2.copy(alpha = 0.55f)),
                )
            }
        }

        Box(Modifier.align(Alignment.TopCenter).offset(y = (-44).dp)) {
            ToastOverlay(state.toast)
        }

        if (state.symbolPopupSymbols.isNotEmpty()) {
            SymbolVariantPopup(
                symbols = state.symbolPopupSymbols,
                colors = colors,
                controller = controller,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 1.dp),
            )
        }

        state.translateLanguagePicker?.let { picker ->
            TranslateLanguagePickerDialog(
                picker = picker,
                state = state,
                colors = colors,
                controller = controller,
            )
        }
    }
}

@Composable
private fun TranslatePanel(
    state: KeyboardState,
    colors: KeyboardColors,
    controller: KeyboardController,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.topBar)
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.translateLanguagePickerOpen) {
            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TranslateLanguageLabel(
                    state.translateSourceLang?.let(::translateLanguageName) ?: "Auto",
                    colors,
                    "translatetogglepicker",
                    controller,
                )
                Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap languages", tint = colors.fg, modifier = Modifier.size(24.dp))
                TranslateLanguageLabel(translateLanguageName(state.translateTargetLang), colors, "translatetargetnext", controller)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0.5f, 0.5f, 0.5f, 0.18f))
                    .keyPressGesture("translatetargetnext", controller),
                contentAlignment = Alignment.Center,
            ) {
                Text(state.translateTargetLang.shortLabel, color = colors.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.keySpecial)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = state.translateDraft.ifBlank { "Enter text to translate" },
                    color = if (state.translateDraft.isBlank()) colors.fg2 else colors.fg,
                    fontSize = 18.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .keyPressGesture("translateclose", controller),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close translate", tint = colors.fg, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun TranslateLanguagePickerDialog(
    picker: TranslateLanguagePicker,
    state: KeyboardState,
    colors: KeyboardColors,
    controller: KeyboardController,
) {
    val title = if (picker == TranslateLanguagePicker.SOURCE) "Source language" else "Target language"
    val priorityLanguages = if (picker == TranslateLanguagePicker.SOURCE) {
        listOf(Lang.SO, Lang.EN, Lang.FR, Lang.EL)
    } else {
        listOf(Lang.FR, Lang.AR, Lang.ES, Lang.SO, Lang.EN)
    }
    val moreLanguages = listOf(
        "Abkhazian",
        "Acehnese",
        "Acoli",
        "Afrikaans",
        "Akan",
        "Albanian",
        "Amharic",
        "Armenian",
        "Azerbaijani",
        "Bambara",
        "Basque",
        "Bengali",
        "Bosnian",
        "Bulgarian",
        "Catalan",
        "Croatian",
    )
    Dialog(onDismissRequest = { controller.onKeyDown("translatepickerclose", 0f) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(if (state.resolvedTheme.name == "DARK") Color(0xFF2B2B2D) else Color(0xFFF1F1F3))
                .padding(horizontal = 26.dp, vertical = 24.dp),
        ) {
            Text(title, color = colors.fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .padding(top = 18.dp, bottom = 12.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.fg2.copy(alpha = 0.25f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(560.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (picker == TranslateLanguagePicker.SOURCE) {
                    TranslateLanguageOption(
                        label = "Auto",
                        selected = state.translateSourceLang == null,
                        keyId = "translatesource:auto",
                        colors = colors,
                        controller = controller,
                    )
                }
                priorityLanguages.forEach { lang ->
                    TranslateLanguageOption(
                        label = translateLanguageName(lang),
                        selected = if (picker == TranslateLanguagePicker.SOURCE) {
                            state.translateSourceLang == lang
                        } else {
                            state.translateTargetLang == lang
                        },
                        keyId = if (picker == TranslateLanguagePicker.SOURCE) {
                            "translatesource:${lang.name}"
                        } else {
                            "translatetarget:${lang.name}"
                        },
                        colors = colors,
                        controller = controller,
                    )
                }
                DottedLanguageDivider(colors)
                moreLanguages.forEach { label ->
                    TranslateLanguageOption(
                        label = label,
                        selected = false,
                        keyId = "translatepickerclose",
                        colors = colors,
                        controller = controller,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { controller.onKeyDown("translatepickerclose", 0f) }
                    .padding(top = 12.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Cancel", color = colors.fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TranslateLanguageOption(
    label: String,
    selected: Boolean,
    keyId: String,
    colors: KeyboardColors,
    controller: KeyboardController,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable { controller.onKeyDown(keyId, 0f) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = { controller.onKeyDown(keyId, 0f) },
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.accent,
                unselectedColor = colors.fg2.copy(alpha = 0.7f),
            ),
        )
        Spacer(Modifier.width(22.dp))
        Text(label, color = colors.fg, fontSize = 24.sp, fontWeight = FontWeight.Normal)
    }
}

@Composable
private fun DottedLanguageDivider(colors: KeyboardColors) {
    Text(
        "··················································",
        color = colors.fg2.copy(alpha = 0.6f),
        fontSize = 18.sp,
        maxLines = 1,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

@Composable
private fun TranslateLanguageLabel(
    label: String,
    colors: KeyboardColors,
    keyId: String,
    controller: KeyboardController,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .keyPressGesture(keyId, controller)
            .padding(horizontal = 12.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = colors.fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = colors.fg2, modifier = Modifier.size(22.dp))
    }
}

private fun translateLanguageName(lang: Lang): String = when (lang) {
    Lang.FR -> "French"
    Lang.EN -> "English"
    Lang.EN_UK -> "English UK"
    Lang.SO -> "Somali"
    Lang.EL -> "Greek"
    Lang.TR -> "Turkish"
    Lang.FA -> "Persian"
    Lang.ES -> "Spanish"
    Lang.AR -> "Arabic"
    Lang.HI -> "Hindi"
    Lang.PT -> "Portuguese"
    Lang.JA -> "Japanese"
    Lang.ZH -> "Chinese"
    Lang.KO -> "Korean"
    Lang.RU -> "Russian"
    Lang.UK -> "Ukrainian"
}

@Composable
private fun SymbolVariantPopup(
    symbols: List<String>,
    colors: KeyboardColors,
    controller: KeyboardController,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.keySpecial),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            symbols.forEach { symbol ->
                SymbolVariantKey(symbol, colors, controller)
                Spacer(Modifier.width(6.dp))
            }
        }
    }
}

@Composable
private fun SymbolVariantKey(
    symbol: String,
    colors: KeyboardColors,
    controller: KeyboardController,
    size: Dp = 38.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.key)
            .keyPressGesture("symbolvariant:$symbol", controller),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
