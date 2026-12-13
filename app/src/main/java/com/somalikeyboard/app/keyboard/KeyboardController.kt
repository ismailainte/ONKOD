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
private const val BACKSPACE_REPEAT_DELAY_MS = 170L
private const val BACKSPACE_REPEAT_INTERVAL_MS = 16L
private const val SUGGESTION_REFRESH_DELAY_MS = 32L
private const val MAX_RECENT_EMOJIS = 48
private const val MAX_TYPING_HISTORY = 10_000
private const val MAX_NEXT_WORD_PREDICTIONS = 5_000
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
    private val nextWordPredictionSaver: ((List<NextWordPredictionItem>) -> Unit)? = null,
    private val usedPredictionSuggestionSaver: ((List<String>) -> Unit)? = null,
    private val languageSaver: ((Lang) -> Unit)? = null,
    private val selectedLanguagesSaver: ((List<Lang>) -> Unit)? = null,
    private val autoReplaceLanguagesSaver: ((List<Lang>) -> Unit)? = null,
    private val autoSpellCheckLanguagesSaver: ((List<Lang>) -> Unit)? = null,
    private val languageSwitchMethodSaver: ((LanguageSwitchMethod) -> Unit)? = null,
    private val preferredLayoutsSaver: ((Map<Lang, KeyboardLayout>) -> Unit)? = null,
    private val settingsOpener: (() -> Unit)? = null,
) {
    private var toastJob: Job? = null
    private var holdJob: Job? = null
    private var repeatJob: Job? = null
    private var suggestionRefreshJob: Job? = null

    private var spaceDownX: Float? = null
    private var spaceLongPressed = false
    private var pendingLongPressKey: String? = null
    private var symbolPopupShownForKey: String? = null
    private var lastCompletedEmojiToken = ""
    private var lastCompletedWordForPrediction = ""
    private var backspaceRepeatCount = 0
    private var pendingSavePredictionKey = ""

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
                        backspaceRepeatCount >= 45 -> 4
                        backspaceRepeatCount >= 18 -> 2
                        else -> 1
                    }
                    backspace(deleteCount, refreshContext = false)
                    backspaceRepeatCount++
                    delay(BACKSPACE_REPEAT_INTERVAL_MS)
                }
            }
        }
    }

    fun onKeyUp(id: String, x: Float) {
        stopRepeat()
        if (id == "bs") {
            refreshTypingSuggestions()
            syncAutoCapitaliseShift()
        }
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
        syncWebShortcutLabel()
        if (!state.autoCapitalise || state.page != Page.ABC || state.shift == ShiftState.CAPS) return
        state.shift = if (shouldAutoCapitaliseNextLetter()) ShiftState.SINGLE else ShiftState.NONE
    }

    fun syncWebShortcutLabel() {
        if (state.inputFieldKind != InputFieldKind.WEB) return
        val before = target.textBeforeCursor(96).trim()
        state.webShortcutLabel = if (before.isEmpty()) "www." else ".com"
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
            k.startsWith("nextprediction:") -> {
                acceptNextWordPrediction(k.removePrefix("nextprediction:"))
                return
            }
            k.startsWith("emojiprediction:") -> {
                acceptEmojiSuggestion(k.removePrefix("emojiprediction:"))
                return
            }
            k == "dismisssuggestions" -> {
                dismissSuggestions()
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
                if (cycleCurrentTokenCase()) return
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
                val before = target.textBeforeCursor(4)
                insert(if (shortcut == ".com" && before.endsWith(".")) "com" else shortcut)
                state.webShortcutLabel = if (state.resolvedEnterMode == EnterMode.SEARCH) {
                    ".com"
                } else if (shortcut == "www.") {
                    ".com"
                } else {
                    "www."
                }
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
                insert(if (upper) shiftedOutputFor(out, k) else out)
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
        val completedToken = if (expandedShortcut) "" else tokenBeforeBoundary
        if (!expandedShortcut) rememberCompletedWord(completedToken, id)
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
            lastCompletedEmojiToken = if (id == "space") completedToken else ""
            refreshTypingSuggestions()
            syncAutoCapitaliseShift()
        }
    }

    private fun shouldAutoCapitaliseNextLetter(): Boolean {
        if (state.inputFieldKind != InputFieldKind.NORMAL || state.resolvedEnterMode == EnterMode.SEARCH) return false
        if (state.lang in setOf(Lang.AR, Lang.FA, Lang.JA, Lang.ZH, Lang.KO, Lang.RU, Lang.UK)) return false
        if (state.layout == KeyboardLayout.OSMANYA) return false
        val before = if (state.translateOpen) state.translateDraft.takeLast(96) else target.textBeforeCursor(96)
        if (before.isBlank()) return true
        if (before.lastOrNull()?.isWhitespace() != true) return false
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

    private fun shiftedOutputFor(out: String, keyId: String): String =
        if (state.lang == Lang.SO && keyId in setOf("sh", "dh", "kh")) {
            out.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase(Locale.ROOT) }
        } else {
            out.uppercase(Locale.ROOT)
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
        state.nextWordPredictionSuggestions.clear()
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
        state.nextWordPredictionSuggestions.clear()
        state.emojiSuggestions.clear()
        state.clipboardSuggestionSuppressed = true
    }

    private fun acceptPrediction(prediction: String) {
        val token = currentTextShortcutToken()
        if (token.isEmpty()) return
        val cleanPrediction = prediction.trim()
        if (cleanPrediction.equals(token, ignoreCase = true)) {
            val saveKey = predictionSuggestionKey(token)
            if (isTypingHistoryWord(token) || isPermanentDictionaryWord(token, state.lang, state.builtInPlaceNames)) {
                pendingSavePredictionKey = ""
                state.predictionSavePrompt = ""
                insertBoundary("space")
                return
            }
            if (pendingSavePredictionKey == saveKey) {
                rememberTypingHistory(token)
                pendingSavePredictionKey = ""
                state.predictionSavePrompt = ""
                showToast("Saved")
                insertBoundary("space")
            } else {
                pendingSavePredictionKey = saveKey
                state.predictionSavePrompt = "← Touch again to save \"$token\""
                showToast("Touch again to save \"$token\"")
            }
            return
        }
        pendingSavePredictionKey = ""
        state.predictionSavePrompt = ""
        target.replaceBeforeCursor(token.length, "$cleanPrediction ")
        state.charCount = target.length
        state.clipboardSuggestionSuppressed = true
        rememberUsedPredictionSuggestion(cleanPrediction)
        rememberCompletedWord(cleanPrediction, "space")
        refreshTypingSuggestions()
        syncAutoCapitaliseShift()
    }

    private fun acceptNextWordPrediction(prediction: String) {
        val cleanPrediction = cleanWordForPrediction(prediction) ?: return
        val token = currentTextShortcutToken()
        val previousWord = if (token.isNotEmpty()) {
            cleanWordForPrediction(token)
        } else {
            lastCompletedWordForPrediction.takeIf { it.isNotEmpty() } ?: previousCompletedWordBeforeCursor()
        }
        if (token.isNotEmpty()) {
            target.replaceBeforeCursor(token.length, "$token $cleanPrediction ")
        } else {
            target.insert("$cleanPrediction ")
        }
        state.charCount = target.length
        previousWord?.let { rememberNextWordPrediction(it, cleanPrediction) }
        rememberTypingHistory(cleanPrediction)
        lastCompletedWordForPrediction = cleanPrediction
        pendingSavePredictionKey = ""
        state.predictionSavePrompt = ""
        state.clipboardSuggestionSuppressed = true
        refreshTypingSuggestions()
        syncAutoCapitaliseShift()
    }

    private fun isTypingHistoryWord(rawWord: String): Boolean {
        val normalized = rawWord.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return false
        return state.typingHistory.any {
            it.lang == state.lang && it.text.lowercase(Locale.ROOT) == normalized
        }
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
        if (isPermanentDictionaryWord(word, state.lang, state.builtInPlaceNames)) return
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

    private fun rememberCompletedWord(rawWord: String, boundaryId: String) {
        val word = cleanWordForPrediction(rawWord)
        if (word == null) {
            if (boundaryId != "space") lastCompletedWordForPrediction = ""
            return
        }
        if (lastCompletedWordForPrediction.isNotEmpty()) {
            rememberNextWordPrediction(lastCompletedWordForPrediction, word)
        }
        rememberTypingHistory(word)
        lastCompletedWordForPrediction = if (boundaryId == "space") word else ""
    }

    private fun rememberNextWordPrediction(previousWord: String, nextWord: String) {
        if (!state.typingHistoryEnabled) return
        val previous = cleanWordForPrediction(previousWord) ?: return
        val next = cleanWordForPrediction(nextWord) ?: return
        if (previous.equals(next, ignoreCase = true)) return
        val previousKey = previous.lowercase(Locale.ROOT)
        val nextKey = next.lowercase(Locale.ROOT)
        val existing = state.nextWordPredictions.firstOrNull {
            it.lang == state.lang &&
                it.previous.lowercase(Locale.ROOT) == previousKey &&
                it.next.lowercase(Locale.ROOT) == nextKey
        }
        val updated = if (existing == null) {
            NextWordPredictionItem(previous = previous, next = next, lang = state.lang)
        } else {
            existing.copy(previous = previous, next = next, lastUsedAt = System.currentTimeMillis(), uses = existing.uses + 1)
        }
        val nextItems = state.nextWordPredictions
            .filterNot {
                it.lang == state.lang &&
                    it.previous.lowercase(Locale.ROOT) == previousKey &&
                    it.next.lowercase(Locale.ROOT) == nextKey
            }
            .toMutableList()
        nextItems.add(0, updated)
        val trimmed = nextItems
            .sortedWith(compareByDescending<NextWordPredictionItem> { it.lastUsedAt }.thenByDescending { it.uses })
            .take(MAX_NEXT_WORD_PREDICTIONS)
        state.nextWordPredictions.clear()
        state.nextWordPredictions.addAll(trimmed)
        nextWordPredictionSaver?.invoke(trimmed)
    }

    private fun cleanWordForPrediction(rawWord: String): String? {
        val word = rawWord.trim().trim { it in "\"'“”‘’()[]{}<>.,!?؛;:،" }
        if (word.length < 2) return null
        if (!word.any { it.isLetter() }) return null
        if (word.any { it.isDigit() }) return null
        return word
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
        state.nextWordPredictionSuggestions.clear()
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

    fun addSavedText(text: String): Boolean {
        val cleanText = cleanSavedText(text)
        if (cleanText == null) {
            showToast("Add a valid word")
            return false
        }
        upsertSavedText(cleanText, state.lang)
        showToast("Saved text added")
        return true
    }

    fun updateSavedText(originalText: String, originalLang: Lang, newText: String): Boolean {
        val cleanText = cleanSavedText(newText)
        if (cleanText == null) {
            showToast("Add a valid word")
            return false
        }
        val originalKey = originalText.lowercase(Locale.ROOT)
        val next = state.typingHistory
            .filterNot { it.lang == originalLang && it.text.lowercase(Locale.ROOT) == originalKey }
            .toMutableList()
        val existing = next.firstOrNull {
            it.lang == originalLang && it.text.lowercase(Locale.ROOT) == cleanText.lowercase(Locale.ROOT)
        }
        if (existing != null) next.remove(existing)
        next.add(
            0,
            (existing ?: TypingHistoryItem(text = cleanText, lang = originalLang)).copy(
                text = cleanText,
                lang = originalLang,
                lastUsedAt = System.currentTimeMillis(),
            ),
        )
        saveTypingHistory(next)
        refreshTypingSuggestions()
        showToast("Saved text updated")
        return true
    }

    fun deleteSavedText(text: String, lang: Lang) {
        val key = text.lowercase(Locale.ROOT)
        val next = state.typingHistory
            .filterNot { it.lang == lang && it.text.lowercase(Locale.ROOT) == key }
        if (next.size != state.typingHistory.size) {
            saveTypingHistory(next)
            refreshTypingSuggestions()
            showToast("Saved text deleted")
        }
    }

    fun setAutoReplaceEnabled(lang: Lang, enabled: Boolean) {
        setLanguageEnabled(state.autoReplaceLanguages, lang, enabled, autoReplaceLanguagesSaver)
        refreshTypingSuggestions()
    }

    fun setAutoSpellCheckEnabled(lang: Lang, enabled: Boolean) {
        setLanguageEnabled(state.autoSpellCheckLanguages, lang, enabled, autoSpellCheckLanguagesSaver)
        refreshTypingSuggestions()
    }

    private fun setLanguageEnabled(
        languages: MutableList<Lang>,
        lang: Lang,
        enabled: Boolean,
        saver: ((List<Lang>) -> Unit)?,
    ) {
        if (enabled) {
            if (lang !in languages) languages.add(lang)
        } else {
            languages.remove(lang)
        }
        saver?.invoke(languages.distinct())
    }

    private fun upsertSavedText(text: String, lang: Lang) {
        val key = text.lowercase(Locale.ROOT)
        val existing = state.typingHistory.firstOrNull {
            it.lang == lang && it.text.lowercase(Locale.ROOT) == key
        }
        val updated = if (existing == null) {
            TypingHistoryItem(text = text, lang = lang)
        } else {
            existing.copy(text = text, lastUsedAt = System.currentTimeMillis(), uses = existing.uses + 1)
        }
        val next = state.typingHistory
            .filterNot { it.lang == lang && it.text.lowercase(Locale.ROOT) == key }
            .toMutableList()
        next.add(0, updated)
        saveTypingHistory(next)
        refreshTypingSuggestions()
    }

    private fun saveTypingHistory(items: List<TypingHistoryItem>) {
        val trimmed = items.take(MAX_TYPING_HISTORY)
        state.typingHistory.clear()
        state.typingHistory.addAll(trimmed)
        typingHistorySaver?.invoke(trimmed)
    }

    private fun cleanSavedText(text: String): String? {
        val cleanText = text.trim().trim { it in "\"'“”‘’()[]{}<>.,!?؛;:،" }
        if (cleanText.length < 2) return null
        if (!cleanText.any { it.isLetter() }) return null
        if (cleanText.any { it.isDigit() }) return null
        return cleanText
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

    private fun backspace(count: Int = 1, refreshContext: Boolean = true) {
        if (state.translateOpen) {
            if (state.translateDraft.isNotEmpty()) {
                state.translateDraft = state.translateDraft.dropLast(count.coerceAtLeast(1))
            }
            return
        }
        target.backspace(count.coerceAtLeast(1))
        state.charCount = target.length
        if (refreshContext) {
            refreshTypingSuggestions()
            syncAutoCapitaliseShift()
        }
    }

    private fun cycleTranslateTargetLanguage() {
        val languages = state.selectedLanguages.ifEmpty { listOf(Lang.FR) }
        val currentIndex = languages.indexOf(state.translateTargetLang).takeIf { it >= 0 } ?: -1
        state.translateTargetLang = languages[(currentIndex + 1) % languages.size]
    }

    fun refreshTypingSuggestions() {
        suggestionRefreshJob?.cancel()
        suggestionRefreshJob = scope.launch {
            delay(SUGGESTION_REFRESH_DELAY_MS)
            refreshTypingSuggestionsNow()
        }
    }

    private fun refreshTypingSuggestionsNow() {
        suppressInsertedClipSuggestions()
        val token = currentTextShortcutToken()
        val emojiToken = if (token.isNotEmpty()) token else completedEmojiTokenBeforeCursor()
        val previousWordBeforeCursor = previousCompletedWordBeforeCursor()
        val suggestionsKey = if (token.isNotEmpty()) {
            "token:${predictionSuggestionKey(token)}"
        } else {
            previousWordBeforeCursor?.let { "next:${predictionSuggestionKey(it)}" } ?: ""
        }
        if (token.isEmpty() || pendingSavePredictionKey != predictionSuggestionKey(token)) {
            pendingSavePredictionKey = ""
            state.predictionSavePrompt = ""
        }
        state.textShortcutToken = token
        state.predictionSuggestions.clear()
        state.nextWordPredictionSuggestions.clear()
        state.emojiSuggestions.clear()
        if (suggestionsKey.isNotEmpty() && state.dismissedSuggestionsKey == suggestionsKey) {
            return
        }
        if (state.predictiveText) {
            if (token.isNotEmpty()) {
                val currentTokenSuggestion = token.takeIf { shouldSuggestTypedToken(it) }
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
                val permanentSuggestions = permanentDictionarySuggestionsFor(
                    token = token,
                    lang = state.lang,
                    additionalPlaces = state.builtInPlaceNames,
                    maxSuggestions = 30,
                )
                val correctionSuggestions = if (
                    isAutoSpellCheckEnabledFor(state.lang) &&
                    permanentSuggestions.isEmpty() &&
                    historySuggestions.isEmpty() &&
                    staticSuggestions.isEmpty()
                ) {
                    spellingCorrectionSuggestionsFor(
                        token = token,
                        history = state.typingHistory,
                        additionalPlaces = state.builtInPlaceNames,
                        lang = state.lang,
                        selectedLanguages = state.selectedLanguages.filter { it in state.autoSpellCheckLanguages },
                        multilingual = state.multilanguagePrediction,
                        maxSuggestions = 3,
                    )
                } else {
                    emptyList()
                }
                val typedSuggestions = (correctionSuggestions + listOfNotNull(currentTokenSuggestion) + historySuggestions + staticSuggestions)
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .filterNot {
                        !it.equals(token, ignoreCase = true) &&
                            predictionSuggestionKey(it) in state.usedPredictionSuggestions
                    }
                    .map { applyKeyboardCase(it, token) }
                state.predictionSuggestions.addAll(
                    (permanentSuggestions + typedSuggestions)
                        .distinct()
                        .take(30),
                )
                addNextWordSuggestions(token, exclude = state.predictionSuggestions)
            } else {
                previousWordBeforeCursor?.let { addNextWordSuggestions(it) }
            }
        }
        if (state.suggestEmojis && emojiToken.isNotEmpty()) {
            state.emojiSuggestions.addAll(emojiSuggestionsFor(emojiToken))
        }
    }

    private fun dismissSuggestions() {
        suggestionRefreshJob?.cancel()
        val token = currentTextShortcutToken()
        val previousWord = if (token.isEmpty()) previousCompletedWordBeforeCursor() else null
        state.dismissedSuggestionsKey = if (token.isNotEmpty()) {
            "token:${predictionSuggestionKey(token)}"
        } else {
            previousWord?.let { "next:${predictionSuggestionKey(it)}" } ?: "empty"
        }
        pendingSavePredictionKey = ""
        state.predictionSavePrompt = ""
        state.predictionSuggestions.clear()
        state.nextWordPredictionSuggestions.clear()
        state.emojiSuggestions.clear()
        state.clipboardSuggestionSuppressed = true
    }

    private fun currentTextShortcutToken(): String {
        val before = target.textBeforeCursor(96)
        return before.takeLastWhile { it.isLetterOrDigit() || it == '_' || it == '-' }
    }

    private fun cycleCurrentTokenCase(): Boolean {
        if (state.layout == KeyboardLayout.OSMANYA) return false
        if (state.lang in setOf(Lang.AR, Lang.FA, Lang.JA, Lang.ZH, Lang.KO)) return false
        val token = currentTextShortcutToken()
        val letters = token.filter(Char::isLetter)
        if (letters.isEmpty()) return false

        val firstLetterIndex = token.indexOfFirst(Char::isLetter)
        val isAllUppercase = letters.all(Char::isUpperCase)
        val isTitleCase = token[firstLetterIndex].isUpperCase() &&
            token.drop(firstLetterIndex + 1).filter(Char::isLetter).all(Char::isLowerCase)
        val lowercaseToken = token.lowercase(Locale.ROOT)
        val replacement = when {
            isAllUppercase -> lowercaseToken
            isTitleCase -> token.uppercase(Locale.ROOT)
            else -> lowercaseToken.replaceRange(
                firstLetterIndex,
                firstLetterIndex + 1,
                lowercaseToken[firstLetterIndex].uppercase(Locale.ROOT),
            )
        }

        target.replaceBeforeCursor(token.length, replacement)
        state.charCount = target.length
        state.shift = if (!isAllUppercase && isTitleCase) ShiftState.CAPS else ShiftState.NONE
        pendingSavePredictionKey = ""
        state.predictionSavePrompt = ""
        refreshTypingSuggestions()
        return true
    }

    private fun shouldSuggestTypedToken(token: String): Boolean =
        token.length >= 2 && token.any { it.isLetter() } && token.none { it.isDigit() }

    private fun completedEmojiTokenBeforeCursor(): String {
        val token = lastCompletedEmojiToken
        if (token.isEmpty()) return ""
        val before = target.textBeforeCursor(token.length + 1)
        return if (before == "$token ") token else ""
    }

    private fun previousCompletedWordBeforeCursor(): String? {
        val before = target.textBeforeCursor(128).trimEnd()
        if (before.isEmpty()) return null
        val word = before.takeLastWhile { it.isLetterOrDigit() || it == '_' || it == '-' }
        return cleanWordForPrediction(word)
    }

    private fun addNextWordSuggestions(previousWord: String, exclude: List<String> = emptyList()) {
        if (!state.typingHistoryEnabled) return
        val suggestions = nextWordSuggestionsFor(
            previousWord = previousWord,
            history = state.nextWordPredictions,
            lang = state.lang,
            selectedLanguages = state.selectedLanguages,
            multilingual = state.multilanguagePrediction,
            maxSuggestions = 12,
        )
        val blocked = exclude.map { it.lowercase(Locale.ROOT) }.toSet()
        state.nextWordPredictionSuggestions.addAll(
            suggestions
                .filterNot { it.lowercase(Locale.ROOT) in blocked }
                .map { applyKeyboardCase(it, previousWord) }
                .take(12),
        )
    }

    private fun predictionSuggestionKey(prediction: String): String =
        "${state.lang.name}:${prediction.trim().lowercase(Locale.ROOT)}"

    private fun isAutoReplaceEnabledFor(lang: Lang): Boolean =
        lang in state.autoReplaceLanguages

    private fun isAutoSpellCheckEnabledFor(lang: Lang): Boolean =
        lang in state.autoSpellCheckLanguages

    private fun applyKeyboardCase(suggestion: String, typedToken: String): String {
        if (state.layout == KeyboardLayout.OSMANYA) return suggestion
        if (state.lang in setOf(Lang.AR, Lang.FA, Lang.JA, Lang.ZH, Lang.KO, Lang.RU, Lang.UK)) return suggestion
        if (state.shift == ShiftState.CAPS) return suggestion.uppercase(Locale.ROOT)
        if (state.shift == ShiftState.SINGLE || typedToken.firstOrNull()?.isUpperCase() == true) {
            return suggestion.replaceFirstChar { it.uppercase(Locale.ROOT) }
        }
        return suggestion.lowercase(Locale.ROOT)
    }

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
            if (lang !in state.autoSpellCheckLanguages) state.autoSpellCheckLanguages.add(lang)
            autoReplaceLanguagesSaver?.invoke(state.autoReplaceLanguages.distinct())
            autoSpellCheckLanguagesSaver?.invoke(state.autoSpellCheckLanguages.distinct())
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
            state.autoReplaceLanguages.remove(lang)
            state.autoSpellCheckLanguages.remove(lang)
            if (state.lang == lang) setLanguage(state.selectedLanguages.first())
        } else {
            state.selectedLanguages.add(lang)
            if (lang !in state.autoSpellCheckLanguages) state.autoSpellCheckLanguages.add(lang)
        }
        selectedLanguagesSaver?.invoke(state.selectedLanguages.toList())
        autoReplaceLanguagesSaver?.invoke(state.autoReplaceLanguages.distinct())
        autoSpellCheckLanguagesSaver?.invoke(state.autoSpellCheckLanguages.distinct())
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
