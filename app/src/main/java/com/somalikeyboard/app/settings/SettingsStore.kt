package com.somalikeyboard.app.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.somalikeyboard.app.keyboard.ClipItem
import com.somalikeyboard.app.keyboard.KeyboardLayout
import com.somalikeyboard.app.keyboard.Lang
import com.somalikeyboard.app.keyboard.LanguageSwitchMethod
import com.somalikeyboard.app.keyboard.NextWordPredictionItem
import com.somalikeyboard.app.keyboard.NumberSymbolLayout
import com.somalikeyboard.app.keyboard.TextShortcut
import com.somalikeyboard.app.keyboard.ThemeMode
import com.somalikeyboard.app.keyboard.TypingFeedbackMode
import com.somalikeyboard.app.keyboard.TypingHistoryItem
import java.io.File

private const val PREFS_NAME = "somali_keyboard_settings"
private const val KEY_HAPTICS = "haptics"
private const val KEY_SOUND = "sound"
private const val KEY_TYPING_FEEDBACK_MODE = "typing_feedback_mode"
private const val KEY_EMOJI_VARIANTS = "emoji_variants"
private const val KEY_RECENT_EMOJIS = "recent_emojis"
private const val KEY_CLIPS = "clips"
private const val KEY_USED_RECOMMENDATION_CLIPS = "used_recommendation_clips"
private const val KEY_DELETED_CLIPS = "deleted_clips"
private const val KEY_TEXT_SHORTCUTS = "text_shortcuts"
private const val KEY_TYPING_HISTORY = "typing_history"
private const val KEY_NEXT_WORD_PREDICTIONS = "next_word_predictions"
private const val KEY_USED_PREDICTION_SUGGESTIONS = "used_prediction_suggestions"
private const val KEY_LANGUAGE = "language"
private const val KEY_SELECTED_LANGUAGES = "selected_languages"
private const val KEY_LANGUAGE_SWITCH_METHOD = "language_switch_method"
private const val KEY_NUMBER_SYMBOL_LAYOUT = "number_symbol_layout"
private const val KEY_PREFERRED_LAYOUTS = "preferred_layouts"
private const val KEY_CLIPBOARD_RESET_AT = "clipboard_reset_at"
private const val KEY_AUTO_CAPITALISE = "auto_capitalise"
private const val KEY_AUTO_SPACING = "auto_spacing"
private const val KEY_AUTO_REPLACE_LANGUAGES = "auto_replace_languages"
private const val KEY_AUTO_SPELL_CHECK_LANGUAGES = "auto_spell_check_languages"
private const val KEY_PREDICTIVE_TEXT = "predictive_text"
private const val KEY_TYPING_HISTORY_ENABLED = "typing_history_enabled"
private const val KEY_DOUBLE_TAP_PERIOD = "double_tap_period"
private const val KEY_MULTILANGUAGE_PREDICTION = "multilanguage_prediction"
private const val KEY_SUGGEST_EMOJIS = "suggest_emojis"
private const val KEY_SAVE_SCREENSHOTS_TO_CLIPBOARD = "save_screenshots_to_clipboard"
private const val KEY_KEY_FONT_SCALE = "key_font_scale"
private const val KEY_THEME_OVERRIDE = "theme_override"

/**
 * Persists the haptics/sound toggles so a choice made in [com.somalikeyboard.app.MainActivity]'s
 * preview footer also applies to the real system keyboard, and vice versa.
 */
class SettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var haptics: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    var sound: Boolean
        get() = prefs.getBoolean(KEY_SOUND, false)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    var typingFeedbackMode: TypingFeedbackMode
        get() = TypingFeedbackMode.fromName(
            prefs.getString(KEY_TYPING_FEEDBACK_MODE, TypingFeedbackMode.SYSTEM.name),
        )
        set(value) = prefs.edit().putString(KEY_TYPING_FEEDBACK_MODE, value.name).apply()

    var language: Lang
        get() = Lang.fromName(prefs.getString(KEY_LANGUAGE, Lang.SO.name))
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value.name).apply()

    fun selectedLanguages(): List<Lang> =
        prefs.getString(KEY_SELECTED_LANGUAGES, "").orEmpty()
            .lineSequence()
            .map { Lang.fromName(it) }
            .distinct()
            .toList()
            .ifEmpty { listOf(Lang.SO, Lang.EN, Lang.FR, Lang.EL) }

    fun setSelectedLanguages(languages: List<Lang>) {
        val safeLanguages = languages.distinct().ifEmpty { listOf(Lang.SO) }
        prefs.edit().putString(KEY_SELECTED_LANGUAGES, safeLanguages.joinToString("\n") { it.name }).apply()
        if (language !in safeLanguages) language = safeLanguages.first()
    }

    var languageSwitchMethod: LanguageSwitchMethod
        get() = LanguageSwitchMethod.fromName(
            prefs.getString(KEY_LANGUAGE_SWITCH_METHOD, LanguageSwitchMethod.LANGUAGE_KEY_AND_SPACE_BAR_SWIPE.name),
        )
        set(value) = prefs.edit().putString(KEY_LANGUAGE_SWITCH_METHOD, value.name).apply()

    var numberSymbolLayout: NumberSymbolLayout
        get() = NumberSymbolLayout.fromName(
            prefs.getString(KEY_NUMBER_SYMBOL_LAYOUT, NumberSymbolLayout.LANGUAGE_DEPENDENT.name),
        )
        set(value) = prefs.edit().putString(KEY_NUMBER_SYMBOL_LAYOUT, value.name).apply()

    fun preferredLayouts(): Map<Lang, KeyboardLayout> =
        prefs.getString(KEY_PREFERRED_LAYOUTS, "").orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t', limit = 2)
                if (parts.size != 2) return@mapNotNull null
                val lang = Lang.fromName(parts[0])
                val layout = runCatching { KeyboardLayout.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
                lang to layout
            }
            .toMap()

    fun setPreferredLayouts(layouts: Map<Lang, KeyboardLayout>) {
        val encoded = layouts.entries.joinToString("\n") { (lang, layout) -> "${lang.name}\t${layout.name}" }
        prefs.edit().putString(KEY_PREFERRED_LAYOUTS, encoded).apply()
    }

    val clipboardResetAt: Long
        get() = prefs.getLong(KEY_CLIPBOARD_RESET_AT, 0L)

    var autoCapitalise: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CAPITALISE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CAPITALISE, value).apply()

    var autoSpacing: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SPACING, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SPACING, value).apply()

    fun autoReplaceLanguages(): List<Lang> =
        languageListPreference(KEY_AUTO_REPLACE_LANGUAGES)

    fun setAutoReplaceLanguages(languages: List<Lang>) {
        setLanguageListPreference(KEY_AUTO_REPLACE_LANGUAGES, languages)
    }

    fun autoSpellCheckLanguages(): List<Lang> =
        languageListPreference(KEY_AUTO_SPELL_CHECK_LANGUAGES)

    fun setAutoSpellCheckLanguages(languages: List<Lang>) {
        setLanguageListPreference(KEY_AUTO_SPELL_CHECK_LANGUAGES, languages)
    }

    var predictiveText: Boolean
        get() = prefs.getBoolean(KEY_PREDICTIVE_TEXT, true)
        set(value) = prefs.edit().putBoolean(KEY_PREDICTIVE_TEXT, value).apply()

    var typingHistoryEnabled: Boolean
        get() = prefs.getBoolean(KEY_TYPING_HISTORY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_TYPING_HISTORY_ENABLED, value).apply()

    var doubleTapPeriod: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_TAP_PERIOD, true)
        set(value) = prefs.edit().putBoolean(KEY_DOUBLE_TAP_PERIOD, value).apply()

    var multilanguagePrediction: Boolean
        get() = prefs.getBoolean(KEY_MULTILANGUAGE_PREDICTION, true)
        set(value) = prefs.edit().putBoolean(KEY_MULTILANGUAGE_PREDICTION, value).apply()

    var suggestEmojis: Boolean
        get() = prefs.getBoolean(KEY_SUGGEST_EMOJIS, true)
        set(value) = prefs.edit().putBoolean(KEY_SUGGEST_EMOJIS, value).apply()

    var saveScreenshotsToClipboard: Boolean
        get() = prefs.getBoolean(KEY_SAVE_SCREENSHOTS_TO_CLIPBOARD, true)
        set(value) = prefs.edit().putBoolean(KEY_SAVE_SCREENSHOTS_TO_CLIPBOARD, value).apply()

    var keyFontScale: Float
        get() = prefs.getFloat(KEY_KEY_FONT_SCALE, 1f).coerceIn(0.82f, 1.22f)
        set(value) = prefs.edit().putFloat(KEY_KEY_FONT_SCALE, value.coerceIn(0.82f, 1.22f)).apply()

    var themeOverride: ThemeMode?
        get() = prefs.getString(KEY_THEME_OVERRIDE, "").orEmpty()
            .takeIf { it.isNotEmpty() }
            ?.let { value -> runCatching { ThemeMode.valueOf(value) }.getOrNull() }
        set(value) = prefs.edit().putString(KEY_THEME_OVERRIDE, value?.name.orEmpty()).apply()

    fun emojiVariants(): Map<String, String> =
        prefs.getString(KEY_EMOJI_VARIANTS, "").orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t', limit = 2)
                if (parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty()) {
                    parts[0] to parts[1]
                } else {
                    null
                }
            }
            .toMap()

    fun setEmojiVariant(base: String, variant: String) {
        val variants = emojiVariants().toMutableMap()
        variants[base] = variant
        val encoded = variants.entries.joinToString("\n") { (key, value) -> "$key\t$value" }
        prefs.edit().putString(KEY_EMOJI_VARIANTS, encoded).apply()
    }

    fun recentEmojis(): List<String> =
        prefs.getString(KEY_RECENT_EMOJIS, "").orEmpty()
            .lineSequence()
            .filter { it.isNotEmpty() }
            .toList()

    fun setRecentEmojis(emojis: List<String>) {
        prefs.edit().putString(KEY_RECENT_EMOJIS, emojis.joinToString("\n")).apply()
    }

    fun usedRecommendationClipIds(): List<String> =
        prefs.getString(KEY_USED_RECOMMENDATION_CLIPS, "").orEmpty()
            .lineSequence()
            .filter { it.isNotEmpty() }
            .toList()

    fun setUsedRecommendationClipIds(ids: List<String>) {
        prefs.edit().putString(KEY_USED_RECOMMENDATION_CLIPS, ids.joinToString("\n")).apply()
    }

    fun deletedClipKeys(): List<String> =
        prefs.getString(KEY_DELETED_CLIPS, "").orEmpty()
            .lineSequence()
            .mapNotNull { decode(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

    fun setDeletedClipKeys(keys: List<String>) {
        val encoded = keys
            .filter { it.isNotBlank() }
            .distinct()
            .take(400)
            .joinToString("\n") { encode(it) }
        prefs.edit().putString(KEY_DELETED_CLIPS, encoded).apply()
    }

    fun textShortcuts(): List<TextShortcut> =
        prefs.getString(KEY_TEXT_SHORTCUTS, "").orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size != 3) return@mapNotNull null
                val shortcut = decode(parts[1]).orEmpty()
                val phrase = decode(parts[2]).orEmpty()
                if (shortcut.isBlank() || phrase.isBlank()) return@mapNotNull null
                TextShortcut(parts[0], shortcut, phrase)
            }
            .toList()

    fun setTextShortcuts(shortcuts: List<TextShortcut>) {
        val encoded = shortcuts.joinToString("\n") { item ->
            "${item.id}\t${encode(item.shortcut)}\t${encode(item.phrase)}"
        }
        prefs.edit().putString(KEY_TEXT_SHORTCUTS, encoded).apply()
    }

    fun typingHistory(): List<TypingHistoryItem> =
        prefs.getString(KEY_TYPING_HISTORY, "").orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size != 4) return@mapNotNull null
                val text = decode(parts[0]).orEmpty()
                if (text.isBlank()) return@mapNotNull null
                TypingHistoryItem(
                    text = text,
                    lang = Lang.fromName(parts[1]),
                    lastUsedAt = parts[2].toLongOrNull() ?: 0L,
                    uses = parts[3].toIntOrNull()?.coerceAtLeast(1) ?: 1,
                )
            }
            .toList()

    fun setTypingHistory(history: List<TypingHistoryItem>) {
        val encoded = history
            .filter { it.text.isNotBlank() }
            .take(240)
            .joinToString("\n") { item ->
                "${encode(item.text)}\t${item.lang.name}\t${item.lastUsedAt}\t${item.uses.coerceAtLeast(1)}"
            }
        prefs.edit().putString(KEY_TYPING_HISTORY, encoded).apply()
    }

    fun nextWordPredictions(): List<NextWordPredictionItem> =
        prefs.getString(KEY_NEXT_WORD_PREDICTIONS, "").orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size != 5) return@mapNotNull null
                val previous = decode(parts[0]).orEmpty()
                val next = decode(parts[1]).orEmpty()
                if (previous.isBlank() || next.isBlank()) return@mapNotNull null
                NextWordPredictionItem(
                    previous = previous,
                    next = next,
                    lang = Lang.fromName(parts[2]),
                    lastUsedAt = parts[3].toLongOrNull() ?: 0L,
                    uses = parts[4].toIntOrNull()?.coerceAtLeast(1) ?: 1,
                )
            }
            .toList()

    fun setNextWordPredictions(history: List<NextWordPredictionItem>) {
        val encoded = history
            .filter { it.previous.isNotBlank() && it.next.isNotBlank() }
            .take(600)
            .joinToString("\n") { item ->
                "${encode(item.previous)}\t${encode(item.next)}\t${item.lang.name}\t${item.lastUsedAt}\t${item.uses.coerceAtLeast(1)}"
            }
        prefs.edit().putString(KEY_NEXT_WORD_PREDICTIONS, encoded).apply()
    }

    fun usedPredictionSuggestions(): List<String> =
        prefs.getString(KEY_USED_PREDICTION_SUGGESTIONS, "").orEmpty()
            .lineSequence()
            .mapNotNull { decode(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()

    fun setUsedPredictionSuggestions(suggestions: List<String>) {
        val encoded = suggestions
            .filter { it.isNotBlank() }
            .distinct()
            .take(400)
            .joinToString("\n") { encode(it) }
        prefs.edit().putString(KEY_USED_PREDICTION_SUGGESTIONS, encoded).apply()
    }

    fun clips(): List<ClipItem> =
        prefs.getString(KEY_CLIPS, "").orEmpty()
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t')
                when (parts.size) {
                    4 -> {
                        val text = decode(parts[3]) ?: return@mapNotNull null
                        ClipItem(
                            id = parts[0],
                            text = text,
                            pinned = parts[2] == "1",
                            createdAt = parts[1].toLongOrNull() ?: System.currentTimeMillis(),
                        )
                    }
                    6 -> {
                        val text = decode(parts[3]).orEmpty()
                        val imagePath = decode(parts[4]).orEmpty()
                        val mimeType = decode(parts[5]).orEmpty()
                        if (text == "Image" && imagePath.isEmpty()) return@mapNotNull null
                        if (imagePath.isNotEmpty() && !File(imagePath).exists()) return@mapNotNull null
                        ClipItem(
                            id = parts[0],
                            text = text,
                            pinned = parts[2] == "1",
                            createdAt = parts[1].toLongOrNull() ?: System.currentTimeMillis(),
                            imagePath = imagePath.takeIf { it.isNotEmpty() },
                            mimeType = mimeType.takeIf { it.isNotEmpty() },
                        )
                    }
                    else -> null
                }
            }
            .filterNot { clipContentKey(it) in deletedClipKeys().toSet() }
            .toList()

    fun setClips(clips: List<ClipItem>) {
        val deletedKeys = deletedClipKeys().toSet()
        val validClips = clips.filter { clip ->
            when {
                clip.imagePath != null -> File(clip.imagePath).exists()
                clip.text == "Image" -> false
                else -> clip.text.isNotBlank()
            }
        }.filterNot { clipContentKey(it) in deletedKeys }
        val encoded = validClips.joinToString("\n") { clip ->
            val text = encode(clip.text)
            val imagePath = encode(clip.imagePath.orEmpty())
            val mimeType = encode(clip.mimeType.orEmpty())
            "${clip.id}\t${clip.createdAt}\t${if (clip.pinned) "1" else "0"}\t$text\t$imagePath\t$mimeType"
        }
        prefs.edit().putString(KEY_CLIPS, encoded).apply()
    }

    fun mergeAndSetClips(clips: List<ClipItem>) {
        val deletedKeys = deletedClipKeys().toSet()
        val merged = (clips + clips())
            .filter { clip ->
                when {
                    clip.imagePath != null -> File(clip.imagePath).exists()
                    clip.text == "Image" -> false
                    else -> clip.text.isNotBlank()
                }
            }
            .filterNot { clipContentKey(it) in deletedKeys }
            .distinctBy { clipContentKey(it) }
            .sortedByDescending { it.createdAt }
        setClips(merged)
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun resetToDefaults() {
        val resetAt = System.currentTimeMillis()
        prefs.edit()
            .clear()
            .putLong(KEY_CLIPBOARD_RESET_AT, resetAt)
            .apply()
        File(appContext.filesDir, "clipboard_images").deleteRecursively()
    }

    private fun encode(value: String): String =
        Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun decode(value: String): String? =
        runCatching { String(Base64.decode(value, Base64.NO_WRAP), Charsets.UTF_8) }.getOrNull()

    private fun clipContentKey(clip: ClipItem): String = clip.imagePath ?: clip.text

    private fun languageListPreference(key: String): List<Lang> =
        prefs.getString(key, null)
            ?.lineSequence()
            ?.map { Lang.fromName(it) }
            ?.distinct()
            ?.toList()
            ?: selectedLanguages()

    private fun setLanguageListPreference(key: String, languages: List<Lang>) {
        prefs.edit()
            .putString(key, languages.distinct().joinToString("\n") { it.name })
            .apply()
    }
}
