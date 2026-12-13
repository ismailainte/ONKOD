package com.somalikeyboard.app.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class KeyboardLayout { QWERTY, AZERTY, BTJ, OSMANYA, ABC }

fun layoutCycleForLanguage(lang: Lang): List<KeyboardLayout> = when (lang) {
    Lang.SO -> listOf(KeyboardLayout.QWERTY, KeyboardLayout.AZERTY, KeyboardLayout.BTJ, KeyboardLayout.OSMANYA)
    Lang.FR -> listOf(KeyboardLayout.AZERTY, KeyboardLayout.QWERTY, KeyboardLayout.ABC)
    Lang.EN, Lang.EN_UK, Lang.ES, Lang.PT, Lang.TR -> listOf(KeyboardLayout.QWERTY, KeyboardLayout.AZERTY, KeyboardLayout.ABC)
    else -> listOf(KeyboardLayout.QWERTY)
}

fun defaultLayoutForLanguage(lang: Lang): KeyboardLayout = layoutCycleForLanguage(lang).first()

fun layoutDisplayName(layout: KeyboardLayout, lang: Lang? = null): String = when (layout) {
    KeyboardLayout.QWERTY -> "Qwerty"
    KeyboardLayout.AZERTY -> if (lang == Lang.SO) "Asherty" else "Azerty"
    KeyboardLayout.BTJ -> "BTJX"
    KeyboardLayout.OSMANYA -> "Osmanya"
    KeyboardLayout.ABC -> "ABC"
}

enum class Lang(val label: String, val shortLabel: String) {
    SO("Af-Soomaali", "SO"),
    EN("English (US)", "EN"),
    EN_UK("English (UK)", "UK"),
    FR("Français (FR)", "FR"),
    EL("Ελληνικά", "EL"),
    TR("Türkçe", "TR"),
    FA("فارسی", "FA"),
    ES("Español", "ES"),
    AR("العربية", "AR"),
    HI("हिन्दी", "HI"),
    PT("Português", "PT"),
    JA("日本語", "JA"),
    ZH("中文", "ZH"),
    KO("한국어", "KO"),
    RU("Русский", "RU"),
    UK("Українська", "UKR");

    companion object {
        fun fromName(value: String?): Lang = entries.firstOrNull { it.name == value } ?: SO
    }
}

enum class Page { ABC, SYM1, SYM2, EMOJI, CLIP }

enum class ClipboardActionMode { DELETE, PIN }

enum class ShiftState { NONE, SINGLE, CAPS }

enum class ThemeMode { DARK, LIGHT }

enum class TypingFeedbackMode(val label: String) {
    SYSTEM("System mode"),
    SOUND("Click sound"),
    VIBRATION("Vibration"),
    SILENT("Silent");

    companion object {
        fun fromName(value: String?): TypingFeedbackMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class EnterMode { ENTER, SEARCH }

enum class InputFieldKind { NORMAL, EMAIL, WEB }

enum class TranslateLanguagePicker { SOURCE, TARGET }

enum class LanguageSwitchMethod(val label: String) {
    LANGUAGE_KEY_AND_SPACE_BAR_SWIPE("Language key and space bar swipe"),
    LANGUAGE_KEY("Language key"),
    SPACE_BAR_SWIPE("Space bar swipe");

    companion object {
        fun fromName(value: String?): LanguageSwitchMethod =
            entries.firstOrNull { it.name == value } ?: LANGUAGE_KEY_AND_SPACE_BAR_SWIPE
    }
}

enum class NumberSymbolLayout(val label: String) {
    LANGUAGE_DEPENDENT("Language dependent"),
    QWERTY("Qwerty"),
    THREE_BY_FOUR("3 x 4");

    companion object {
        fun fromName(value: String?): NumberSymbolLayout =
            entries.firstOrNull { it.name == value } ?: LANGUAGE_DEPENDENT
    }
}

fun defaultCurrencySymbol(lang: Lang): String = when (lang) {
    Lang.FR, Lang.EL, Lang.ES, Lang.PT -> "€"
    Lang.TR -> "₺"
    Lang.FA -> "﷼"
    Lang.HI -> "₹"
    Lang.AR -> "ر.س"
    Lang.JA -> "¥"
    Lang.ZH -> "¥"
    Lang.KO -> "₩"
    Lang.RU -> "₽"
    Lang.UK -> "₴"
    else -> "$"
}

enum class EmojiCategory(val id: String) {
    RECENT("recent"),
    SMILEY("smiley"),
    ANIMAL("animal"),
    FOOD("food"),
    TRAVEL("travel"),
    SPORT("sport"),
    OBJECT("object"),
    SYMBOL("symbol"),
    FLAG("flag");

    companion object {
        fun fromId(id: String): EmojiCategory = entries.firstOrNull { it.id == id } ?: SMILEY
    }
}

data class ClipItem(
    val id: String,
    val text: String,
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val mimeType: String? = null,
)

data class TextShortcut(
    val id: String,
    val shortcut: String,
    val phrase: String,
)

data class TypingHistoryItem(
    val text: String,
    val lang: Lang,
    val lastUsedAt: Long = System.currentTimeMillis(),
    val uses: Int = 1,
)

data class NextWordPredictionItem(
    val previous: String,
    val next: String,
    val lang: Lang,
    val lastUsedAt: Long = System.currentTimeMillis(),
    val uses: Int = 1,
)

/**
 * Mirrors the `state` object of the original design's Component class
 * (Somali Keyboard.dc.html) so the interaction logic can be ported 1:1.
 */
class KeyboardState {
    var layout by mutableStateOf(KeyboardLayout.QWERTY)
    var lang by mutableStateOf(Lang.SO)
    val selectedLanguages = mutableStateListOf(Lang.SO, Lang.EN, Lang.FR, Lang.EL)
    val preferredLayouts = mutableStateMapOf<Lang, KeyboardLayout>()

    val clips = mutableStateListOf<ClipItem>()
    val selectedClipIds = mutableStateListOf<String>()
    val usedRecommendationClipIds = mutableStateListOf<String>()
    val deletedClipKeys = mutableStateListOf<String>()
    var clipboardSuggestionSuppressed by mutableStateOf(false)
    var clipboardManagementMode by mutableStateOf(false)
    var clipboardActionMode by mutableStateOf(ClipboardActionMode.DELETE)
    var clipboardExpanded by mutableStateOf(false)

    var category by mutableStateOf(EmojiCategory.SMILEY)
    val preferredEmojiVariants = mutableStateMapOf<String, String>()
    val recentEmojis = mutableStateListOf<String>()
    val textShortcuts = mutableStateListOf<TextShortcut>()
    val typingHistory = mutableStateListOf<TypingHistoryItem>()
    var builtInPlaceNames by mutableStateOf<List<String>>(emptyList())
    val nextWordPredictions = mutableStateListOf<NextWordPredictionItem>()
    val usedPredictionSuggestions = mutableStateListOf<String>()
    var textShortcutToken by mutableStateOf("")
    var predictionSavePrompt by mutableStateOf("")
    var dismissedSuggestionsKey by mutableStateOf("")
    var systemDark by mutableStateOf(true)
    var themeOverride by mutableStateOf<ThemeMode?>(null)
    var page by mutableStateOf(Page.ABC)
    var shift by mutableStateOf(ShiftState.NONE)
    var charCount by mutableStateOf(0)
    var toast by mutableStateOf("")
    var haptics by mutableStateOf(true)
    var sound by mutableStateOf(false)
    var typingFeedbackMode by mutableStateOf(TypingFeedbackMode.SYSTEM)
    var autoCapitalise by mutableStateOf(true)
    var autoSpacing by mutableStateOf(true)
    val autoReplaceLanguages = mutableStateListOf<Lang>()
    val autoSpellCheckLanguages = mutableStateListOf(Lang.SO, Lang.EN, Lang.FR, Lang.EL)
    var predictiveText by mutableStateOf(true)
    var typingHistoryEnabled by mutableStateOf(true)
    var doubleTapPeriod by mutableStateOf(true)
    var multilanguagePrediction by mutableStateOf(true)
    var suggestEmojis by mutableStateOf(true)
    var keyFontScale by mutableStateOf(1f)
    var enterModeOverride by mutableStateOf<EnterMode?>(null)
    var inputFieldKind by mutableStateOf(InputFieldKind.NORMAL)
    var webShortcutLabel by mutableStateOf("www.")
    var translateOpen by mutableStateOf(false)
    var translateLanguagePickerOpen by mutableStateOf(false)
    var translateLanguagePicker by mutableStateOf<TranslateLanguagePicker?>(null)
    var translateSourceLang by mutableStateOf<Lang?>(null)
    var translateDraft by mutableStateOf("")
    var translateTargetLang by mutableStateOf(Lang.FR)
    var languageSwitchMethod by mutableStateOf(LanguageSwitchMethod.LANGUAGE_KEY_AND_SPACE_BAR_SWIPE)
    var numberSymbolLayout by mutableStateOf(NumberSymbolLayout.LANGUAGE_DEPENDENT)
    var symbolPopupSymbols by mutableStateOf<List<String>>(emptyList())
    val predictionSuggestions = mutableStateListOf<String>()
    val nextWordPredictionSuggestions = mutableStateListOf<String>()
    val emojiSuggestions = mutableStateListOf<String>()

    /** Derived from EditorInfo in the real IME, or fixed in the preview screen. */
    var defaultEnterMode by mutableStateOf(EnterMode.ENTER)
    var spacebarLabelSomali by mutableStateOf("Somali (SO)")

    val resolvedTheme: ThemeMode
        get() = themeOverride ?: if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT

    val resolvedEnterMode: EnterMode
        get() = enterModeOverride ?: defaultEnterMode

    val spaceLabel: String
        get() = if (lang == Lang.SO) spacebarLabelSomali else lang.label
}
