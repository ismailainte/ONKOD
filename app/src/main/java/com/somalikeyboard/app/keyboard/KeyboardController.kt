package com.somalikeyboard.app.keyboard

import com.somalikeyboard.app.keyboard.audio.FeedbackPlayer
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val ENGLISH_DIGRAPH_MAP = mapOf("sh" to "z", "dh" to "v", "kh" to "p")
private const val TOAST_DURATION_MS = 1400L
private const val SPACE_LONG_PRESS_MS = 500L
private const val SYMBOL_LONG_PRESS_MS = 420L
private const val SPACE_SWIPE_THRESHOLD_PX = 26f
private const val BACKSPACE_REPEAT_DELAY_MS = 220L
private const val BACKSPACE_REPEAT_INTERVAL_MS = 24L
private const val MAX_RECENT_EMOJIS = 48
private const val MAX_TYPING_HISTORY = 240
private val SYMBOL_VARIANTS = mapOf(
    "$" to listOf("$", "€", "£", "¥", "₩", "₺", "₽", "₹", "₦", "₱", "₫", "฿", "₴", "₪", "₡", "₲", "₵", "₸", "¤"),
    "%" to listOf("%", "‰", "‱"),
    "+" to listOf("+", "±", "⊕", "⊞"),
    "-" to listOf("-", "–", "—", "−", "‐", "‑"),
    "=" to listOf("=", "≠", "≈", "≡", "≤", "≥"),
    "<" to listOf("<", "‹", "«", "≤", "⟨"),
    ">" to listOf(">", "›", "»", "≥", "⟩"),
    "/" to listOf("/", "\\", "÷", "∕"),
    "*" to listOf("*", "×", "✕", "✱", "※"),
    "!" to listOf("!", "¡", "‼", "⁉"),
    "?" to listOf("?", "¿", "⁇", "⁈"),
    "'" to listOf("'", "‘", "’", "‚", "′"),
    "\"" to listOf("\"", "“", "”", "„", "″"),
    "." to listOf(".", "…", "•", "·", "。"),
    "," to listOf(",", "،", "、", "؛"),
    ":" to listOf(":", ";", "؛", "ː"),
    ";" to listOf(";", ":", "؛"),
    "(" to listOf("(", "[", "{", "<", "‹"),
    ")" to listOf(")", "]", "}", ">", "›"),
    "[" to listOf("[", "(", "{", "⟦"),
    "]" to listOf("]", ")", "}", "⟧"),
    "#" to listOf("#", "№", "♯"),
    "@" to listOf("@", "©", "®", "™"),
    "&" to listOf("&", "§", "¶"),
    "^" to listOf("^", "↑", "↗", "⌃"),
    "_" to listOf("_", "＿"),
    "`" to listOf("`", "´", "ˋ", "ˊ"),
    "~" to listOf("~", "≈", "˜"),
    "|" to listOf("|", "¦", "‖"),
    "{" to listOf("{", "(", "[", "⦃"),
    "}" to listOf("}", ")", "]", "⦄"),
    "€" to listOf("€", "$", "£", "¥", "₩", "₺", "₽", "₹", "₦", "₱", "₫", "฿", "₴", "₪", "₡", "₵"),
    "£" to listOf("£", "$", "€", "¥", "₩", "₺", "₽", "₹"),
    "¥" to listOf("¥", "$", "€", "£", "₩", "元", "円"),
    "₩" to listOf("₩", "$", "€", "£", "¥"),
    "°" to listOf("°", "℃", "℉", "˚"),
    "•" to listOf("•", "·", "●", "○", "▪", "▫"),
    "○" to listOf("○", "●", "◎", "◉", "◌"),
    "●" to listOf("●", "○", "◉", "◎"),
    "□" to listOf("□", "■", "▢", "▣", "▫"),
    "■" to listOf("■", "□", "▪", "▫", "▣"),
    "♡" to listOf("♡", "♥", "❤", "💕"),
    "◇" to listOf("◇", "◆", "◈", "◊"),
    "☆" to listOf("☆", "★", "✩", "✪"),
    "《" to listOf("《", "«", "‹", "〈"),
    "》" to listOf("》", "»", "›", "〉"),
)

private fun symbolVariantsFor(id: String, lang: Lang): List<String>? {
    val variants = SYMBOL_VARIANTS[id] ?: letterVariantsFor(id, lang) ?: return null
    if (id != "$") return variants
    val currency = defaultCurrencySymbol(lang)
    return (listOf(currency) + variants).distinct()
}

private fun letterVariantsFor(id: String, lang: Lang): List<String>? {
    val latin = when (id.lowercase()) {
        "a" -> listOf("a", "à", "á", "â", "ä", "æ", "ã", "å", "ā")
        "c" -> listOf("c", "ç", "ć", "č")
        "e" -> listOf("e", "é", "è", "ê", "ë", "ē", "ė", "ę")
        "i" -> listOf("i", "î", "ï", "í", "ì", "į", "ī", "ı")
        "o" -> listOf("o", "ô", "ö", "ò", "ó", "œ", "ø", "õ", "ō")
        "u" -> listOf("u", "ù", "û", "ü", "ú", "ū")
        "y" -> listOf("y", "ÿ", "ý")
        "n" -> listOf("n", "ñ", "ń")
        "s" -> listOf("s", "ş", "š", "ß")
        "g" -> listOf("g", "ğ")
        else -> null
    }
    val native = when (lang) {
        Lang.AR -> when (id) {
            "ا" -> listOf("ا", "أ", "إ", "آ", "ى")
            "ه" -> listOf("ه", "ة")
            "ي" -> listOf("ي", "ئ", "ى")
            "و" -> listOf("و", "ؤ")
            else -> null
        }
        Lang.FA -> when (id) {
            "ا" -> listOf("ا", "آ", "أ", "إ")
            "ه" -> listOf("ه", "ۀ")
            "ی" -> listOf("ی", "ي", "ئ")
            "ک" -> listOf("ک", "ك")
            "گ" -> listOf("گ", "ك")
            else -> null
        }
        Lang.EL -> when (id) {
            "α" -> listOf("α", "ά")
            "ε" -> listOf("ε", "έ")
            "η" -> listOf("η", "ή")
            "ι" -> listOf("ι", "ί", "ϊ", "ΐ")
            "ο" -> listOf("ο", "ό")
            "υ" -> listOf("υ", "ύ", "ϋ", "ΰ")
            "ω" -> listOf("ω", "ώ")
            "σ" -> listOf("σ", "ς")
            else -> null
        }
        Lang.HI -> when (id) {
            "क" -> listOf("क", "ख", "क़", "ख़")
            "ग" -> listOf("ग", "घ", "ग़")
            "ज" -> listOf("ज", "झ", "ज़")
            "ड" -> listOf("ड", "ढ", "ड़", "ढ़")
            "न" -> listOf("न", "ण", "ञ")
            "स" -> listOf("स", "श", "ष")
            "र" -> listOf("र", "ऱ")
            else -> null
        }
        Lang.JA -> when (id) {
            "あ" -> listOf("あ", "ぁ", "ア", "ァ")
            "い" -> listOf("い", "ぃ", "イ", "ィ")
            "う" -> listOf("う", "ぅ", "ウ", "ゥ")
            "え" -> listOf("え", "ぇ", "エ", "ェ")
            "お" -> listOf("お", "ぉ", "オ", "ォ")
            "か" -> listOf("か", "が", "カ", "ガ")
            "さ" -> listOf("さ", "ざ", "サ", "ザ")
            "た" -> listOf("た", "だ", "タ", "ダ")
            "は" -> listOf("は", "ば", "ぱ", "ハ", "バ", "パ")
            else -> null
        }
        Lang.ZH -> when (id) {
            "我" -> listOf("我", "找", "哦")
            "你" -> listOf("你", "您")
            "他" -> listOf("他", "她", "它")
            "是" -> listOf("是", "时", "事")
            "的" -> listOf("的", "地", "得")
            "吗" -> listOf("吗", "嘛", "妈")
            else -> null
        }
        Lang.KO -> when (id) {
            "ㅂ" -> listOf("ㅂ", "ㅃ")
            "ㅈ" -> listOf("ㅈ", "ㅉ")
            "ㄷ" -> listOf("ㄷ", "ㄸ")
            "ㄱ" -> listOf("ㄱ", "ㄲ")
            "ㅅ" -> listOf("ㅅ", "ㅆ")
            "ㅐ" -> listOf("ㅐ", "ㅒ")
            "ㅔ" -> listOf("ㅔ", "ㅖ")
            else -> null
        }
        Lang.RU -> when (id) {
            "е" -> listOf("е", "ё")
            "ь" -> listOf("ь", "ъ")
            "и" -> listOf("и", "й")
            else -> null
        }
        Lang.UK -> when (id) {
            "г" -> listOf("г", "ґ")
            "е" -> listOf("е", "є")
            "и" -> listOf("и", "і", "ї", "й")
            else -> null
        }
        else -> latin
    }
    return native ?: latin
}

/**
 * Port of the `press`/`insert`/`backspace`/`toggleLayout`/`saveClip`/`openClipboard` logic from
 * the `Component` class in the original design (Somali Keyboard.dc.html), operating against a
 * [TextTarget] instead of a DOM textarea.
 */
class KeyboardController(
    private val state: KeyboardState,
    private val target: TextTarget,
    private val feedback: FeedbackPlayer,
    private val scope: CoroutineScope,
    /** Density-independent swipe threshold in raw pixels for the current display. */
    private val swipeThresholdPx: Float = SPACE_SWIPE_THRESHOLD_PX,
    private val clipboardTextProvider: (() -> String?)? = null,
    private val clipboardImageProvider: (() -> ClipItem?)? = null,
    private val emojiVariantSaver: ((String, String) -> Unit)? = null,
    private val recentEmojiSaver: ((List<String>) -> Unit)? = null,
    private val clipboardSaver: ((List<ClipItem>) -> Unit)? = null,
    private val usedRecommendationSaver: ((List<String>) -> Unit)? = null,
    private val deletedClipSaver: ((List<String>) -> Unit)? = null,
    private val textShortcutsSaver: ((List<TextShortcut>) -> Unit)? = null,
    private val typingHistorySaver: ((List<TypingHistoryItem>) -> Unit)? = null,
    private val usedPredictionSuggestionSaver: ((List<String>) -> Unit)? = null,
    private val languageSaver: ((Lang) -> Unit)? = null,
    private val selectedLanguagesSaver: ((List<Lang>) -> Unit)? = null,
    private val languageSwitchMethodSaver: ((LanguageSwitchMethod) -> Unit)? = null,
    private val preferredLayoutsSaver: ((Map<Lang, KeyboardLayout>) -> Unit)? = null,
    private val settingsOpener: (() -> Unit)? = null,
) {
    private var toastJob: Job? = null
    private var holdJob: Job? = null
    private var repeatJob: Job? = null

    private var spaceDownX: Float? = null
    private var spaceLongPressed = false
    private var pendingLongPressKey: String? = null
    private var symbolPopupShownForKey: String? = null
    private var lastCompletedEmojiToken = ""
    private var backspaceRepeatCount = 0

    private val shortcutBoundaries = setOf("space", "enter", ".", ",", "!", "?", ":", ";")

    fun onKeyDown(id: String, x: Float) {
        if (id != "bs") {
            feedback.trigger(state.haptics, state.sound, state.typingFeedbackMode)
        }

        if (id == "space") {
            dismissSymbolPopup()
            spaceDownX = x
            spaceLongPressed = false
            holdJob?.cancel()
            holdJob = scope.launch {
                delay(SPACE_LONG_PRESS_MS)
                spaceLongPressed = true
                toggleLayout()
            }
            return
        }

        symbolVariantsFor(id, state.lang)?.let { variants ->
            pendingLongPressKey = id
            symbolPopupShownForKey = null
            holdJob?.cancel()
            holdJob = scope.launch {
                delay(SYMBOL_LONG_PRESS_MS)
                if (pendingLongPressKey == id) {
                    symbolPopupShownForKey = id
                    state.symbolPopupSymbols = variants
                }
            }
            return
        }

        dismissSymbolPopup()
        press(id)

        if (id == "bs") {
            repeatJob?.cancel()
            backspaceRepeatCount = 0
            repeatJob = scope.launch {
                delay(BACKSPACE_REPEAT_DELAY_MS)
                while (isActive) {
                    val deleteCount = when {
                        backspaceRepeatCount >= 24 -> 4
                        backspaceRepeatCount >= 10 -> 2
                        else -> 1
                    }
                    backspace(deleteCount)
                    backspaceRepeatCount++
                    delay(BACKSPACE_REPEAT_INTERVAL_MS)
                }
            }
        }
    }

    fun onKeyUp(id: String, x: Float) {
        stopRepeat()
        if (pendingLongPressKey == id) {
            pendingLongPressKey = null
            if (symbolPopupShownForKey == id) {
                symbolPopupShownForKey = null
            } else {
                press(id)
            }
            return
        }
        val startX = spaceDownX
        if (startX != null) {
            spaceDownX = null
            if (!spaceLongPressed) {
                val dx = x - startX
                if (abs(dx) > swipeThresholdPx) {
                    if (state.languageSwitchMethod != LanguageSwitchMethod.LANGUAGE_KEY) {
                        cycleLanguage()
                    }
                } else {
                    insertBoundary("space")
                    if (state.shift == ShiftState.SINGLE) state.shift = ShiftState.NONE
                }
            }
        }
    }

    fun onKeyCancel() {
        stopRepeat()
        spaceDownX = null
        pendingLongPressKey = null
        symbolPopupShownForKey = null
    }

    fun syncAutoCapitaliseShift() {
        if (!state.autoCapitalise || state.page != Page.ABC || state.shift == ShiftState.CAPS) return
        state.shift = if (shouldAutoCapitaliseNextLetter()) ShiftState.SINGLE else ShiftState.NONE
    }

    private fun stopRepeat() {
        holdJob?.cancel(); holdJob = null
        repeatJob?.cancel(); repeatJob = null
        backspaceRepeatCount = 0
    }

    // Mirrors Component.press(k) — note several branches `return` before reaching the
    // shift-reset at the bottom, so shift only auto-clears after space/enter/a letter.
    private fun press(k: String) {
        when {
            k == "emoji" -> {
                state.page = if (state.page == Page.EMOJI) Page.ABC else Page.EMOJI
                return
            }
            k == "clipboard" -> {
                if (state.page == Page.CLIP) state.page = Page.ABC else openClipboard()
                return
            }
            k.startsWith("clip:") -> {
                val id = k.removePrefix("clip:")
                if (state.clipboardManagementMode) {
                    toggleClipSelection(id)
                } else {
                    state.clips.firstOrNull { it.id == id }?.let { insertClip(it) }
                }
                return
            }
            k.startsWith("shortcut:") -> {
                acceptTextShortcut(k.removePrefix("shortcut:"))
                return
            }
            k.startsWith("prediction:") -> {
                acceptPrediction(k.removePrefix("prediction:"))
                return
            }
            k.startsWith("emojiprediction:") -> {
                acceptEmojiSuggestion(k.removePrefix("emojiprediction:"))
                return
            }
            k == "cliplatest" -> {
                state.clips
                    .filterNot { it.contentKey() in state.deletedClipKeys }
                    .filterNot { it.contentKey() in state.usedRecommendationClipIds }
                    .maxByOrNull { it.createdAt }
                    ?.let {
                        insertClip(it)
                        markRecommendationUsed(it)
                        state.clipboardSuggestionSuppressed = true
                    }
                return
            }
            k == "clipmanage" -> {
                state.clipboardManagementMode = true
                state.clipboardActionMode = ClipboardActionMode.DELETE
                state.selectedClipIds.clear()
                return
            }
            k == "cliptoggleexpanded" -> {
                state.clipboardExpanded = !state.clipboardExpanded
                return
            }
            k.startsWith("selectclip:") -> {
                state.clipboardManagementMode = true
                toggleClipSelection(k.removePrefix("selectclip:"))
                return
            }
            k == "selectallclips" -> {
                selectClips(state.clips.map { it.id })
                return
            }
            k == "selectrecentclips" -> {
                selectClips(state.clips.filter { !it.pinned }.map { it.id })
                return
            }
            k == "selectpinnedclips" -> {
                selectClips(state.clips.filter { it.pinned }.map { it.id })
                return
            }
            k == "clipselectionclear" -> {
                state.selectedClipIds.clear()
                state.clipboardManagementMode = false
                state.clipboardExpanded = false
                return
            }
            k == "clipdeleteselected" -> {
                deleteSelectedClips()
                return
            }
            k == "cliptogglepinselected" -> {
                if (!state.clipboardManagementMode) {
                    state.clipboardManagementMode = true
                    state.clipboardActionMode = ClipboardActionMode.PIN
                    state.selectedClipIds.clear()
                } else {
                    togglePinSelectedClips()
                }
                return
            }
            k.startsWith("pin:") -> {
                val id = k.removePrefix("pin:")
                val idx = state.clips.indexOfFirst { it.id == id }
                if (idx >= 0) {
                    val c = state.clips[idx]
                    state.clips[idx] = c.copy(pinned = !c.pinned)
                    normalizeAndSaveClips()
                }
                return
            }
            k.startsWith("clipdelete:") -> {
                val id = k.removePrefix("clipdelete:")
                val deletedClip = state.clips.firstOrNull { it.id == id }
                val removed = state.clips.removeAll { it.id == id }
                state.selectedClipIds.remove(id)
                if (removed) {
                    deletedClip?.let { rememberDeletedClip(it) }
                    normalizeAndSaveClips()
                    showToast("Clip deleted")
                }
                return
            }
            k == "clipsave" -> {
                saveCurrentDraft()
                return
            }
            k.startsWith("cat:") -> {
                state.category = EmojiCategory.fromId(k.removePrefix("cat:"))
                return
            }
            k == "shift" -> {
                state.shift = when (state.shift) {
                    ShiftState.NONE -> ShiftState.SINGLE
                    ShiftState.SINGLE -> ShiftState.CAPS
                    ShiftState.CAPS -> ShiftState.NONE
                }
                return
            }
            k == "sym" -> { state.page = Page.SYM1; return }
            k == "abc" -> { state.page = Page.ABC; return }
            k == "page2" -> { state.page = Page.SYM2; return }
            k == "page1" -> { state.page = Page.SYM1; return }
            k == "globe" -> {
                if (state.languageSwitchMethod != LanguageSwitchMethod.SPACE_BAR_SWIPE) {
                    cycleLanguage()
                }
                return
            }
            k == "tool" -> {
                settingsOpener?.invoke() ?: showToast("Settings")
                return
            }
            k == "translate" -> {
                state.translateOpen = !state.translateOpen
                state.translateLanguagePickerOpen = state.translateOpen
                state.translateLanguagePicker = null
                state.page = Page.ABC
                syncAutoCapitaliseShift()
                return
            }
            k == "translateclose" -> {
                state.translateOpen = false
                state.translateLanguagePickerOpen = false
                state.translateLanguagePicker = null
                return
            }
            k == "translatetogglepicker" -> {
                state.translateLanguagePicker = TranslateLanguagePicker.SOURCE
                return
            }
            k == "translatetargetnext" -> {
                state.translateLanguagePicker = TranslateLanguagePicker.TARGET
                return
            }
            k == "translatepickerclose" -> {
                state.translateLanguagePicker = null
                return
            }
            k == "translatesource:auto" -> {
                state.translateSourceLang = null
                state.translateLanguagePicker = null
                return
            }
            k.startsWith("translatesource:") -> {
                state.translateSourceLang = Lang.fromName(k.removePrefix("translatesource:"))
                state.translateLanguagePicker = null
                return
            }
            k.startsWith("translatetarget:") -> {
                state.translateTargetLang = Lang.fromName(k.removePrefix("translatetarget:"))
                state.translateLanguagePicker = null
                return
            }
            k.startsWith("symbolvariant:") -> {
                insert(k.removePrefix("symbolvariant:"))
                dismissSymbolPopup()
                return
            }
            k == "$" -> {
                insert(defaultCurrencySymbol(state.lang))
                return
            }
            k == "webshortcut" -> {
                val shortcut = state.webShortcutLabel
                insert(shortcut)
                state.webShortcutLabel = if (shortcut == "www.") ".com" else "www."
                return
            }
            // Decorative search field in the emoji panel — not wired up in the source design.
            k == "search" -> return
            k == "bs" -> { backspace(); return }
        }

        when (k) {
            in shortcutBoundaries -> insertBoundary(k)
            else -> {
                val mapped = ENGLISH_DIGRAPH_MAP[k]
                val out = if (state.lang != Lang.SO && mapped != null) mapped else k
                val upper = state.page == Page.ABC &&
                    state.shift != ShiftState.NONE &&
                    state.layout != KeyboardLayout.OSMANYA &&
                    state.lang !in setOf(Lang.AR, Lang.FA, Lang.JA, Lang.ZH, Lang.KO, Lang.RU, Lang.UK)
                insert(if (upper) out.uppercase() else out)
            }
        }

        if (state.shift == ShiftState.SINGLE) state.shift = ShiftState.NONE
        syncAutoCapitaliseShift()
    }

    private fun insert(text: String) {
        if (state.translateOpen) {
            state.translateDraft += text
            return
        }
        lastCompletedEmojiToken = ""
        target.insert(text)
        state.charCount = target.length
        refreshTypingSuggestions()
    }

    private fun insertBoundary(id: String) {
        if (state.translateOpen) {
            if (id == "enter") {
                state.translateOpen = false
                state.translateLanguagePickerOpen = false
            } else {
                state.translateDraft += if (id == "space") " " else id
            }
            return
        }
        val tokenBeforeBoundary = currentTextShortcutToken()
        val expandedShortcut = expandTextShortcut()
        if (!expandedShortcut) rememberTypingHistory(tokenBeforeBoundary)
        if (id == "enter") {
            lastCompletedEmojiToken = ""
            target.enter(state.resolvedEnterMode)
            state.charCount = target.length
            refreshTypingSuggestions()
            syncAutoCapitaliseShift()
        } else if (id == "space" && shouldReplaceDoubleSpaceWithPeriod()) {
            lastCompletedEmojiToken = ""
            target.replaceBeforeCursor(1, ". ")
            state.charCount = target.length
            refreshTypingSuggestions()
            syncAutoCapitaliseShift()
        } else {
            insert(if (id == "space") " " else id)
            lastCompletedEmojiToken = if (id == "space") tokenBeforeBoundary else ""
            refreshTypingSuggestions()
            syncAutoCapitaliseShift()
        }
    }

    private fun shouldAutoCapitaliseNextLetter(): Boolean {
        if (state.lang in setOf(Lang.AR, Lang.FA, Lang.JA, Lang.ZH, Lang.KO, Lang.RU, Lang.UK)) return false
        if (state.layout == KeyboardLayout.OSMANYA) return false
        val before = if (state.translateOpen) state.translateDraft.takeLast(96) else target.textBeforeCursor(96)
        if (before.isBlank()) return true
        val trimmed = before.trimEnd()
        if (trimmed.isEmpty()) return true
        return trimmed.last() in ".!?؟。"
    }

    private fun shouldReplaceDoubleSpaceWithPeriod(): Boolean {
        if (!state.doubleTapPeriod) return false
        val before = target.textBeforeCursor(4)
        if (!before.endsWith(" ")) return false
        val previous = before.dropLast(1).lastOrNull() ?: return false
        return !previous.isWhitespace() && previous !in ".!?؟。"
    }

    private fun expandTextShortcut(): Boolean {
        if (state.textShortcuts.isEmpty()) return false
        val before = target.textBeforeCursor(96)
        val token = before.takeLastWhile { it.isLetterOrDigit() || it == '_' || it == '-' }
        if (token.isEmpty()) return false
        val match = state.textShortcuts.firstOrNull { it.shortcut == token } ?: return false
        target.replaceBeforeCursor(token.length, match.phrase)
        state.charCount = target.length
        state.textShortcutToken = ""
        state.predictionSuggestions.clear()
        state.emojiSuggestions.clear()
        return true
    }

    private fun acceptTextShortcut(id: String) {
        val shortcut = state.textShortcuts.firstOrNull { it.id == id } ?: return
        val token = currentTextShortcutToken()
        if (token.isEmpty()) return
        target.replaceBeforeCursor(token.length, shortcut.phrase)
        state.charCount = target.length
        state.textShortcutToken = ""
        state.predictionSuggestions.clear()
        state.emojiSuggestions.clear()
        state.clipboardSuggestionSuppressed = true
    }

    private fun acceptPrediction(prediction: String) {
        val token = currentTextShortcutToken()
        if (token.isEmpty()) return
        target.replaceBeforeCursor(token.length, "$prediction ")
        state.charCount = target.length
        state.textShortcutToken = ""
        state.predictionSuggestions.clear()
        state.emojiSuggestions.clear()
        state.clipboardSuggestionSuppressed = true
        rememberTypingHistory(prediction)
        rememberUsedPredictionSuggestion(prediction)
        syncAutoCapitaliseShift()
    }

    private fun rememberUsedPredictionSuggestion(prediction: String) {
        val key = predictionSuggestionKey(prediction)
        if (key.isBlank()) return
        state.usedPredictionSuggestions.remove(key)
        state.usedPredictionSuggestions.add(0, key)
        while (state.usedPredictionSuggestions.size > 400) {
            state.usedPredictionSuggestions.removeAt(state.usedPredictionSuggestions.lastIndex)
        }
        usedPredictionSuggestionSaver?.invoke(state.usedPredictionSuggestions.toList())
    }

    private fun rememberTypingHistory(rawWord: String) {
        if (!state.typingHistoryEnabled) return
        val word = rawWord.trim().trim { it in "\"'“”‘’()[]{}<>.,!?؛;:،" }
        if (word.length < 2) return
        if (!word.any { it.isLetter() }) return
        if (word.any { it.isDigit() }) return
        val normalized = word.lowercase(Locale.ROOT)
        val existing = state.typingHistory.firstOrNull {
            it.lang == state.lang && it.text.lowercase(Locale.ROOT) == normalized
        }
        val updated = if (existing == null) {
            TypingHistoryItem(text = word, lang = state.lang)
        } else {
            existing.copy(text = word, lastUsedAt = System.currentTimeMillis(), uses = existing.uses + 1)
        }
        val next = state.typingHistory
            .filterNot { it.lang == state.lang && it.text.lowercase(Locale.ROOT) == normalized }
            .toMutableList()
        next.add(0, updated)
        val trimmed = next.take(MAX_TYPING_HISTORY)
        state.typingHistory.clear()
        state.typingHistory.addAll(trimmed)
        typingHistorySaver?.invoke(trimmed)
    }

    private fun acceptEmojiSuggestion(emoji: String) {
        feedback.trigger(state.haptics, state.sound, state.typingFeedbackMode)
        val token = currentTextShortcutToken()
        if (token.isNotEmpty()) {
            target.replaceBeforeCursor(token.length, emoji)
            state.charCount = target.length
            rememberRecentEmoji(emoji)
        } else if (completedEmojiTokenBeforeCursor().isNotEmpty()) {
            target.insert(emoji)
            state.charCount = target.length
            rememberRecentEmoji(emoji)
            lastCompletedEmojiToken = ""
        } else {
            insertEmoji(emoji)
        }
        state.textShortcutToken = ""
        state.predictionSuggestions.clear()
        state.emojiSuggestions.clear()
        state.clipboardSuggestionSuppressed = true
        syncAutoCapitaliseShift()
    }

    fun addTextShortcut(shortcut: String, phrase: String): Boolean {
        val cleanShortcut = shortcut.trim()
        val cleanPhrase = phrase.trim()
        if (cleanShortcut.isEmpty() || cleanPhrase.isEmpty()) {
            showToast("Add shortcut and text")
            return false
        }
        val updated = TextShortcut(
            id = state.textShortcuts.firstOrNull { it.shortcut == cleanShortcut }?.id ?: "ts${System.currentTimeMillis()}",
            shortcut = cleanShortcut,
            phrase = cleanPhrase,
        )
        val next = state.textShortcuts
            .filterNot { it.shortcut == cleanShortcut }
            .toMutableList()
        next.add(0, updated)
        state.textShortcuts.clear()
        state.textShortcuts.addAll(next)
        textShortcutsSaver?.invoke(next)
        showToast("Shortcut saved")
        return true
    }

    fun deleteTextShortcut(id: String) {
        val removed = state.textShortcuts.removeAll { it.id == id }
        if (removed) {
            textShortcutsSaver?.invoke(state.textShortcuts.toList())
            showToast("Shortcut deleted")
        }
    }

    fun insertEmoji(emoji: String) {
        feedback.trigger(state.haptics, state.sound, state.typingFeedbackMode)
        insert(emoji)
        rememberRecentEmoji(emoji)
    }

    fun selectEmojiVariant(base: String, variant: String) {
        state.preferredEmojiVariants[base] = variant
        emojiVariantSaver?.invoke(base, variant)
        insertEmoji(variant)
    }

    private fun rememberRecentEmoji(emoji: String) {
        state.recentEmojis.remove(emoji)
        state.recentEmojis.add(0, emoji)
        while (state.recentEmojis.size > MAX_RECENT_EMOJIS) {
            state.recentEmojis.removeAt(state.recentEmojis.lastIndex)
        }
        recentEmojiSaver?.invoke(state.recentEmojis.toList())
    }

    private fun backspace(count: Int = 1) {
        if (state.translateOpen) {
            if (state.translateDraft.isNotEmpty()) {
                state.translateDraft = state.translateDraft.dropLast(count.coerceAtLeast(1))
            }
            return
        }
        target.backspace(count.coerceAtLeast(1))
        state.charCount = target.length
        refreshTypingSuggestions()
        syncAutoCapitaliseShift()
    }

    private fun cycleTranslateTargetLanguage() {
        val languages = state.selectedLanguages.ifEmpty { listOf(Lang.FR) }
        val currentIndex = languages.indexOf(state.translateTargetLang).takeIf { it >= 0 } ?: -1
        state.translateTargetLang = languages[(currentIndex + 1) % languages.size]
    }

    fun refreshTypingSuggestions() {
        suppressInsertedClipSuggestions()
        val token = currentTextShortcutToken()
        val emojiToken = if (token.isNotEmpty()) token else completedEmojiTokenBeforeCursor()
        state.textShortcutToken = token
        state.predictionSuggestions.clear()
        state.emojiSuggestions.clear()
        if (state.predictiveText && token.isNotEmpty()) {
            val historySuggestions = if (state.typingHistoryEnabled) {
                typingHistorySuggestionsFor(
                    token = token,
                    history = state.typingHistory,
                    lang = state.lang,
                    selectedLanguages = state.selectedLanguages,
                    multilingual = state.multilanguagePrediction,
                    maxSuggestions = 12,
                )
            } else {
                emptyList()
            }
            val staticSuggestions = predictionSuggestionsFor(
                token = token,
                lang = state.lang,
                selectedLanguages = state.selectedLanguages,
                multilingual = state.multilanguagePrediction,
                maxSuggestions = 12,
            )
            state.predictionSuggestions.addAll(
                (historySuggestions + staticSuggestions)
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .filterNot { predictionSuggestionKey(it) in state.usedPredictionSuggestions }
                    .take(12),
            )
        }
        if (state.suggestEmojis && emojiToken.isNotEmpty()) {
            state.emojiSuggestions.addAll(emojiSuggestionsFor(emojiToken))
        }
    }

    private fun currentTextShortcutToken(): String {
        val before = target.textBeforeCursor(96)
        return before.takeLastWhile { it.isLetterOrDigit() || it == '_' || it == '-' }
    }

    private fun completedEmojiTokenBeforeCursor(): String {
        val token = lastCompletedEmojiToken
        if (token.isEmpty()) return ""
        val before = target.textBeforeCursor(token.length + 1)
        return if (before == "$token ") token else ""
    }

    private fun predictionSuggestionKey(prediction: String): String =
        "${state.lang.name}:${prediction.trim().lowercase(Locale.ROOT)}"

    private fun toggleLayout() {
        val order = layoutCycleForLanguage(state.lang)
        val currentIndex = order.indexOf(state.layout).takeIf { it >= 0 } ?: -1
        val next = order[(currentIndex + 1) % order.size]
        state.layout = next
        state.preferredLayouts[state.lang] = next
        preferredLayoutsSaver?.invoke(state.preferredLayouts.toMap())
        showToast(layoutDisplayName(next, state.lang))
    }

    private fun saveCurrentDraft(): Boolean {
        val text = target.currentText().trim()
        if (text.isEmpty()) {
            showToast("Nothing to save")
            return false
        }
        return saveTextClip(text)
    }

    fun syncSystemClipboard(recommendForSuggestion: Boolean = true): Boolean {
        clipboardImageProvider?.invoke()?.let { imageClip ->
            return saveClip(imageClip, recommendForSuggestion, updateExistingTimestamp = false)
        }
        val text = clipboardTextProvider?.invoke()?.trim().orEmpty()
        if (text.isEmpty() || text == "Image") return false
        return saveTextClip(text, recommendForSuggestion, updateExistingTimestamp = false)
    }

    fun saveExternalClip(
        clip: ClipItem,
        recommendForSuggestion: Boolean = false,
        updateExistingTimestamp: Boolean = false,
    ): Boolean = saveClip(clip, recommendForSuggestion, updateExistingTimestamp)

    /** Returns true if a new clip was actually appended. */
    private fun saveTextClip(
        text: String,
        recommendForSuggestion: Boolean = true,
        updateExistingTimestamp: Boolean = true,
    ): Boolean {
        return saveClip(
            ClipItem("c" + System.currentTimeMillis(), text, createdAt = System.currentTimeMillis()),
            recommendForSuggestion,
            updateExistingTimestamp,
        )
    }

    private fun saveClip(
        clip: ClipItem,
        recommendForSuggestion: Boolean = true,
        updateExistingTimestamp: Boolean = true,
    ): Boolean {
        if (clip.text == "Image" && clip.imagePath == null) return false
        val key = clip.contentKey()
        if (key in state.deletedClipKeys) return false
        val existingIndex = state.clips.indexOfFirst { it.contentKey() == key }
        val alreadyUsed = key in state.usedRecommendationClipIds
        if (existingIndex >= 0) {
            val existing = state.clips[existingIndex]
            state.clips[existingIndex] = clip.copy(
                id = existing.id,
                pinned = existing.pinned,
                createdAt = if (updateExistingTimestamp) System.currentTimeMillis() else existing.createdAt,
            )
            normalizeAndSaveClips()
            if (recommendForSuggestion) {
                markRecommendationUsed(state.clips.first { it.id == existing.id })
                state.clipboardSuggestionSuppressed = true
            } else if (alreadyUsed) {
                state.clipboardSuggestionSuppressed = true
            }
            return true
        }
        if (recommendForSuggestion && !alreadyUsed) {
            state.usedRecommendationClipIds.remove(key)
            usedRecommendationSaver?.invoke(state.usedRecommendationClipIds.toList())
            state.clipboardSuggestionSuppressed = false
        }
        state.clips.add(0, clip)
        normalizeAndSaveClips()
        return true
    }

    private fun openClipboard() {
        val saved = syncSystemClipboard()
        normalizeAndSaveClips()
        state.page = Page.CLIP
        state.clipboardExpanded = false
        if (saved) showToast("Saved to clipboard")
    }

    private fun toggleClipSelection(id: String) {
        if (state.clips.none { it.id == id }) return
        if (state.selectedClipIds.contains(id)) {
            state.selectedClipIds.remove(id)
        } else {
            state.selectedClipIds.add(id)
        }
    }

    private fun selectClips(ids: List<String>) {
        state.clipboardManagementMode = true
        state.selectedClipIds.clear()
        state.selectedClipIds.addAll(ids)
        showToast("${ids.size} selected")
    }

    private fun deleteSelectedClips() {
        val selected = state.selectedClipIds.toSet()
        if (selected.isEmpty()) {
            showToast("Select clips first")
            return
        }
        state.clips.filter { it.id in selected }.forEach { rememberDeletedClip(it) }
        val deleted = state.clips.count { it.id in selected }
        state.clips.removeAll { it.id in selected }
        state.selectedClipIds.clear()
        state.clipboardManagementMode = false
        state.clipboardActionMode = ClipboardActionMode.DELETE
        normalizeAndSaveClips()
        showToast("$deleted deleted")
    }

    private fun togglePinSelectedClips() {
        val selected = state.selectedClipIds.toSet()
        if (selected.isEmpty()) {
            showToast("Select clips first")
            return
        }
        val allSelectedArePinned = state.clips.filter { it.id in selected }.all { it.pinned }
        state.clips.replaceAll { clip ->
            if (clip.id in selected) clip.copy(pinned = !allSelectedArePinned) else clip
        }
        state.selectedClipIds.clear()
        state.clipboardManagementMode = false
        state.clipboardActionMode = ClipboardActionMode.DELETE
        normalizeAndSaveClips()
        showToast(if (allSelectedArePinned) "Unpinned" else "Pinned")
    }

    fun normalizeAndSaveClips() {
        val valid = state.clips
            .filterNot { it.text == "Image" && it.imagePath == null }
            .filterNot { it.contentKey() in state.deletedClipKeys }
        val pinned = valid
            .filter { it.pinned }
            .sortedByDescending { it.createdAt }
        val unpinned = valid
            .filter { !it.pinned }
            .sortedByDescending { it.createdAt }
        val normalized = (unpinned + pinned).sortedByDescending { it.createdAt }

        if (state.clips.toList() != normalized) {
            state.clips.clear()
            state.clips.addAll(normalized)
            state.selectedClipIds.removeAll { id -> normalized.none { it.id == id } }
        }
        clipboardSaver?.invoke(normalized)
    }

    private fun showToast(msg: String) {
        state.toast = msg
        toastJob?.cancel()
        toastJob = scope.launch {
            delay(TOAST_DURATION_MS)
            state.toast = ""
        }
    }

    fun toggleTheme() {
        state.themeOverride = if (state.resolvedTheme == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
    }

    fun toggleHaptics() { state.haptics = !state.haptics }

    fun toggleSound() { state.sound = !state.sound }

    fun setEnterModeOverride(mode: EnterMode) { state.enterModeOverride = mode }

    fun setLanguage(lang: Lang) {
        val previousLang = state.lang
        state.lang = lang
        val layoutCycle = layoutCycleForLanguage(lang)
        val preferredLayout = state.preferredLayouts[lang]
            ?.takeIf { it in layoutCycle }
            ?: defaultLayoutForLanguage(lang)
        if (previousLang != lang || state.layout !in layoutCycle) {
            state.layout = preferredLayout
        }
        if (lang !in state.selectedLanguages) {
            state.selectedLanguages.add(lang)
            selectedLanguagesSaver?.invoke(state.selectedLanguages.toList())
        }
        languageSaver?.invoke(lang)
        refreshTypingSuggestions()
        showToast(lang.label)
    }

    fun setLayoutForLanguage(lang: Lang, layout: KeyboardLayout) {
        val layoutCycle = layoutCycleForLanguage(lang)
        if (layout !in layoutCycle) return
        state.preferredLayouts[lang] = layout
        if (state.lang == lang) {
            state.layout = layout
            syncAutoCapitaliseShift()
        }
        preferredLayoutsSaver?.invoke(state.preferredLayouts.toMap())
        showToast(layoutDisplayName(layout, lang))
    }

    fun toggleSelectedLanguage(lang: Lang) {
        if (lang in state.selectedLanguages) {
            if (state.selectedLanguages.size == 1) {
                showToast("Keep at least one language")
                return
            }
            state.selectedLanguages.remove(lang)
            if (state.lang == lang) setLanguage(state.selectedLanguages.first())
        } else {
            state.selectedLanguages.add(lang)
        }
        selectedLanguagesSaver?.invoke(state.selectedLanguages.toList())
    }

    fun setLanguageSwitchMethod(method: LanguageSwitchMethod) {
        state.languageSwitchMethod = method
        languageSwitchMethodSaver?.invoke(method)
    }

    fun dismissSymbolPopup() {
        if (state.symbolPopupSymbols.isNotEmpty()) state.symbolPopupSymbols = emptyList()
    }

    private fun cycleLanguage() {
        val languages = state.selectedLanguages.ifEmpty { listOf(Lang.SO) }
        val next = languages[(languages.indexOf(state.lang) + 1) % languages.size]
        setLanguage(next)
    }

    private fun insertClip(clip: ClipItem) {
        if (clip.imagePath != null) {
            target.insertImage(clip.imagePath, clip.mimeType ?: "image/png")
        } else {
            insert(clip.text)
        }
        markRecommendationUsed(clip)
        state.clipboardSuggestionSuppressed = true
    }

    private fun markRecommendationUsed(clip: ClipItem) {
        val key = clip.contentKey()
        if (key in state.usedRecommendationClipIds) return
        state.usedRecommendationClipIds.add(0, key)
        val liveKeys = state.clips.map { it.contentKey() }.toSet()
        val normalized = state.usedRecommendationClipIds
            .filter { it in liveKeys }
            .distinct()
        if (state.usedRecommendationClipIds.toList() != normalized) {
            state.usedRecommendationClipIds.clear()
            state.usedRecommendationClipIds.addAll(normalized)
        }
        usedRecommendationSaver?.invoke(normalized)
    }

    private fun suppressInsertedClipSuggestions() {
        val currentText = target.currentText()
        if (currentText.isBlank()) return
        var changed = false
        state.clips
            .filter { it.imagePath == null }
            .forEach { clip ->
                val text = clip.text.trim()
                if (text.length >= 4 && currentText.contains(text) && clip.contentKey() !in state.usedRecommendationClipIds) {
                    state.usedRecommendationClipIds.add(0, clip.contentKey())
                    changed = true
                }
            }
        if (!changed) return
        val liveKeys = state.clips.map { it.contentKey() }.toSet()
        val normalized = state.usedRecommendationClipIds
            .filter { it in liveKeys }
            .distinct()
        state.usedRecommendationClipIds.clear()
        state.usedRecommendationClipIds.addAll(normalized)
        usedRecommendationSaver?.invoke(normalized)
        state.clipboardSuggestionSuppressed = true
    }

    private fun rememberDeletedClip(clip: ClipItem) {
        val key = clip.contentKey()
        if (key.isBlank()) return
        state.deletedClipKeys.remove(key)
        state.deletedClipKeys.add(0, key)
        while (state.deletedClipKeys.size > 400) {
            state.deletedClipKeys.removeAt(state.deletedClipKeys.lastIndex)
        }
        deletedClipSaver?.invoke(state.deletedClipKeys.toList())
        if (key !in state.usedRecommendationClipIds) {
            state.usedRecommendationClipIds.add(0, key)
            usedRecommendationSaver?.invoke(state.usedRecommendationClipIds.toList())
        }
        state.clipboardSuggestionSuppressed = true
    }

    private fun ClipItem.contentKey(): String =
        imagePath ?: text
}
