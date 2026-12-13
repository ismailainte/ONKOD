package com.somalikeyboard.app.preview

import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalTextInputService
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.somalikeyboard.app.keyboard.EnterMode
import com.somalikeyboard.app.keyboard.EmojiCategory
import com.somalikeyboard.app.keyboard.InputFieldKind
import com.somalikeyboard.app.keyboard.KeyboardColors
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardLayout
import com.somalikeyboard.app.keyboard.KeyboardState
import com.somalikeyboard.app.keyboard.Lang
import com.somalikeyboard.app.keyboard.LanguageSwitchMethod
import com.somalikeyboard.app.keyboard.LocalTextTarget
import com.somalikeyboard.app.keyboard.NumberSymbolLayout
import com.somalikeyboard.app.keyboard.Page
import com.somalikeyboard.app.keyboard.ShiftState
import com.somalikeyboard.app.keyboard.ThemeMode
import com.somalikeyboard.app.keyboard.TypingHistoryItem
import com.somalikeyboard.app.keyboard.TypingFeedbackMode
import com.somalikeyboard.app.keyboard.audio.FeedbackPlayer
import com.somalikeyboard.app.keyboard.defaultLayoutForLanguage
import com.somalikeyboard.app.keyboard.keyboardColorsFor
import com.somalikeyboard.app.keyboard.layoutCycleForLanguage
import com.somalikeyboard.app.keyboard.cachePickedImageClip
import com.somalikeyboard.app.keyboard.isPermanentDictionaryWord
import com.somalikeyboard.app.keyboard.loadBuiltInPlaceNames
import com.somalikeyboard.app.keyboard.layoutDisplayName
import com.somalikeyboard.app.keyboard.ui.KeyboardScreen
import com.somalikeyboard.app.settings.SettingsStore
import java.util.Locale

/**
 * Recreates the phone-frame mockup from the original design 1:1 (status bar, app header,
 * Message/Search tabs, textarea) with the real, interactive [KeyboardScreen] embedded below
 * it — driven by a local text field instead of an [android.view.inputmethod.InputConnection]
 * so the whole thing works as a live, no-setup-required preview of the actual keyboard.
 */
@Composable
fun PreviewScreen() {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val state = remember { KeyboardState() }
    val feedback = remember { FeedbackPlayer(context) }
    val fieldState = remember { mutableStateOf(TextFieldValue("")) }
    val target = remember { LocalTextTarget(fieldState) }
    val scope = rememberCoroutineScope()
    val controller = remember {
        KeyboardController(
            state = state,
            target = target,
            feedback = feedback,
            scope = scope,
            emojiVariantSaver = settings::setEmojiVariant,
            recentEmojiSaver = settings::setRecentEmojis,
            clipboardSaver = settings::mergeAndSetClips,
            usedRecommendationSaver = settings::setUsedRecommendationClipIds,
            deletedClipSaver = settings::setDeletedClipKeys,
            textShortcutsSaver = settings::setTextShortcuts,
            typingHistorySaver = settings::setTypingHistory,
            nextWordPredictionSaver = settings::setNextWordPredictions,
            usedPredictionSuggestionSaver = settings::setUsedPredictionSuggestions,
            languageSaver = { settings.language = it },
            selectedLanguagesSaver = settings::setSelectedLanguages,
            autoReplaceLanguagesSaver = settings::setAutoReplaceLanguages,
            autoSpellCheckLanguagesSaver = settings::setAutoSpellCheckLanguages,
            languageSwitchMethodSaver = { settings.languageSwitchMethod = it },
            preferredLayoutsSaver = settings::setPreferredLayouts,
            settingsOpener = {},
        )
    }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val imageClip = cachePickedImageClip(context, uri)
        val saved = imageClip?.let {
            controller.saveExternalClip(
                clip = it,
                recommendForSuggestion = true,
                updateExistingTimestamp = true,
            )
        } == true
        Toast.makeText(
            context,
            if (saved) "Image added to clipboard" else "Unable to add image",
            Toast.LENGTH_SHORT,
        ).show()
    }

    DisposableEffect(Unit) { onDispose { feedback.release() } }

    val systemDark = isSystemInDarkTheme()
    LaunchedEffect(systemDark) { state.systemDark = systemDark }
    LaunchedEffect(Unit) {
        state.haptics = settings.haptics
        state.sound = settings.sound
        state.typingFeedbackMode = settings.typingFeedbackMode
        state.autoCapitalise = settings.autoCapitalise
        state.autoSpacing = settings.autoSpacing
        state.predictiveText = settings.predictiveText
        state.typingHistoryEnabled = settings.typingHistoryEnabled
        state.doubleTapPeriod = settings.doubleTapPeriod
        state.multilanguagePrediction = settings.multilanguagePrediction
        state.suggestEmojis = settings.suggestEmojis
        state.keyFontScale = settings.keyFontScale
        state.themeOverride = settings.themeOverride
        state.lang = settings.language
        state.numberSymbolLayout = settings.numberSymbolLayout
        state.selectedLanguages.clear()
        state.selectedLanguages.addAll(settings.selectedLanguages())
        if (state.lang !in state.selectedLanguages) state.lang = state.selectedLanguages.first()
        state.autoReplaceLanguages.clear()
        state.autoReplaceLanguages.addAll(settings.autoReplaceLanguages().filter { it in state.selectedLanguages })
        state.autoSpellCheckLanguages.clear()
        state.autoSpellCheckLanguages.addAll(settings.autoSpellCheckLanguages().filter { it in state.selectedLanguages })
        state.preferredLayouts.clear()
        state.preferredLayouts.putAll(settings.preferredLayouts())
        val layoutCycle = layoutCycleForLanguage(state.lang)
        state.layout = state.preferredLayouts[state.lang]
            ?.takeIf { it in layoutCycle }
            ?: defaultLayoutForLanguage(state.lang)
        state.languageSwitchMethod = settings.languageSwitchMethod
        state.preferredEmojiVariants.clear()
        state.preferredEmojiVariants.putAll(settings.emojiVariants())
        state.recentEmojis.clear()
        state.recentEmojis.addAll(settings.recentEmojis())
        state.textShortcuts.clear()
        state.textShortcuts.addAll(settings.textShortcuts())
        state.builtInPlaceNames = loadBuiltInPlaceNames(context)
        state.typingHistory.clear()
        state.typingHistory.addAll(
            settings.typingHistory().filterNot {
                isPermanentDictionaryWord(it.text, it.lang, state.builtInPlaceNames)
            },
        )
        state.nextWordPredictions.clear()
        state.nextWordPredictions.addAll(settings.nextWordPredictions())
        state.usedPredictionSuggestions.clear()
        state.usedPredictionSuggestions.addAll(settings.usedPredictionSuggestions())
        state.usedRecommendationClipIds.clear()
        state.usedRecommendationClipIds.addAll(settings.usedRecommendationClipIds())
        state.deletedClipKeys.clear()
        state.deletedClipKeys.addAll(settings.deletedClipKeys())
        state.clips.clear()
        state.clips.addAll(settings.clips())
        controller.normalizeAndSaveClips()
    }
    LaunchedEffect(state.haptics) { settings.haptics = state.haptics }
    LaunchedEffect(state.sound) { settings.sound = state.sound }
    LaunchedEffect(state.typingFeedbackMode) { settings.typingFeedbackMode = state.typingFeedbackMode }
    LaunchedEffect(state.autoCapitalise) { settings.autoCapitalise = state.autoCapitalise }
    LaunchedEffect(state.autoSpacing) { settings.autoSpacing = state.autoSpacing }
    LaunchedEffect(state.predictiveText) { settings.predictiveText = state.predictiveText }
    LaunchedEffect(state.typingHistoryEnabled) { settings.typingHistoryEnabled = state.typingHistoryEnabled }
    LaunchedEffect(state.doubleTapPeriod) { settings.doubleTapPeriod = state.doubleTapPeriod }
    LaunchedEffect(state.multilanguagePrediction) { settings.multilanguagePrediction = state.multilanguagePrediction }
    LaunchedEffect(state.suggestEmojis) { settings.suggestEmojis = state.suggestEmojis }
    LaunchedEffect(state.keyFontScale) { settings.keyFontScale = state.keyFontScale }
    LaunchedEffect(state.themeOverride) { settings.themeOverride = state.themeOverride }
    LaunchedEffect(state.numberSymbolLayout) { settings.numberSymbolLayout = state.numberSymbolLayout }
    LaunchedEffect(fieldState.value) { state.charCount = fieldState.value.text.length }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111111))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LanguageSettings(
            state = state,
            controller = controller,
            onPickImage = {
                imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun LanguageSettings(
    state: KeyboardState,
    controller: KeyboardController,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context) }
    val languageSummary = state.selectedLanguages.joinToString(", ") { it.label }
    var showAutoReplace by remember { mutableStateOf(false) }
    var showAutoSpellCheck by remember { mutableStateOf(false) }
    var showTextShortcuts by remember { mutableStateOf(false) }
    var showSavedText by remember { mutableStateOf(false) }
    var showLanguageTypes by remember { mutableStateOf(false) }
    var showManageLanguages by remember { mutableStateOf(false) }
    var showMoreTypingOptions by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showLayoutPage by remember { mutableStateOf(false) }
    var showFontSizePage by remember { mutableStateOf(false) }
    var showThemePopup by remember { mutableStateOf(false) }
    var showTypingFeedbackPopup by remember { mutableStateOf(false) }
    var suggestStickers by remember { mutableStateOf(true) }
    var keyboardToolbar by remember { mutableStateOf(true) }
    var highContrastKeyboard by remember { mutableStateOf(false) }
    BackHandler(
        enabled = showLayoutPage ||
            showFontSizePage ||
            showAbout ||
            showAutoReplace ||
            showAutoSpellCheck ||
            showTextShortcuts ||
            showSavedText ||
            showManageLanguages ||
            showLanguageTypes ||
            showMoreTypingOptions,
    ) {
        when {
            showLayoutPage -> showLayoutPage = false
            showFontSizePage -> showFontSizePage = false
            showAbout -> showAbout = false
            showAutoReplace -> showAutoReplace = false
            showAutoSpellCheck -> showAutoSpellCheck = false
            showTextShortcuts -> showTextShortcuts = false
            showSavedText -> showSavedText = false
            showManageLanguages -> showManageLanguages = false
            showLanguageTypes -> showLanguageTypes = false
            showMoreTypingOptions -> showMoreTypingOptions = false
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showLayoutPage) {
            LayoutSettingsPage(
                state = state,
                controller = controller,
                onBack = { showLayoutPage = false },
            )
            return@Column
        }
        if (showFontSizePage) {
            FontSizePage(
                state = state,
                controller = controller,
                onBack = { showFontSizePage = false },
            )
            return@Column
        }
        if (showAbout) {
            AboutOnkodPage(
                onBack = { showAbout = false },
            )
            return@Column
        }
        if (showTextShortcuts) {
            TextShortcutsSettings(
                state = state,
                controller = controller,
                onBack = { showTextShortcuts = false },
            )
            return@Column
        }
        if (showAutoReplace) {
            LanguageFeatureSettingsPage(
                title = "Auto replace",
                description = "Replace misspelled words with the best correction when you press space, Enter, or punctuation.",
                state = state,
                enabledLanguages = state.autoReplaceLanguages,
                onBack = { showAutoReplace = false },
                onToggle = controller::setAutoReplaceEnabled,
                subtitleFor = { layoutDisplayName(selectedLayoutFor(state, it), it) },
            )
            return@Column
        }
        if (showAutoSpellCheck) {
            LanguageFeatureSettingsPage(
                title = "Auto spell check",
                description = "Suggest corrections for misspelled words while you type.",
                state = state,
                enabledLanguages = state.autoSpellCheckLanguages,
                onBack = { showAutoSpellCheck = false },
                onToggle = controller::setAutoSpellCheckEnabled,
                subtitleFor = { "" },
            )
            return@Column
        }
        if (showSavedText) {
            SavedTextSettings(
                state = state,
                controller = controller,
                onBack = { showSavedText = false },
            )
            return@Column
        }
        if (showManageLanguages) {
            ManageInputLanguagesPage(
                state = state,
                controller = controller,
                onBack = { showManageLanguages = false },
            )
            return@Column
        }
        if (showLanguageTypes) {
            LanguagesAndTypesPage(
                state = state,
                controller = controller,
                onBack = { showLanguageTypes = false },
                onManageLanguages = { showManageLanguages = true },
            )
            return@Column
        }
        if (showMoreTypingOptions) {
            MoreTypingOptionsPage(
                state = state,
                onBack = { showMoreTypingOptions = false },
            )
            return@Column
        }

        Text("Onkod Keyboard", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Normal)
        SettingsCard {
            SettingsRow(
                title = "Languages and types",
                subtitle = languageSummary,
                onClick = { showLanguageTypes = true },
            )
        }
        Text("Smart typing", color = Color(0xFF8E8E93), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        SettingsCard {
            SettingsRow(
                title = "Auto replace",
                subtitle = enabledLanguageSummary(state.autoReplaceLanguages, state.selectedLanguages),
                onClick = { showAutoReplace = true },
            )
            SettingsDivider()
            SettingsRow(
                title = "Auto spell check",
                subtitle = enabledLanguageSummary(state.autoSpellCheckLanguages, state.selectedLanguages),
                onClick = { showAutoSpellCheck = true },
            )
            SettingsDivider()
            SettingsRow(
                title = "Keyboard Settings",
                subtitle = "Enable Onkod Keyboard in system settings",
                onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
            )
            SettingsDivider()
            SettingsRow(
                title = "More typing options",
                subtitle = "",
                onClick = { showMoreTypingOptions = true },
            )
            SettingsDivider()
            SwitchSettingsRow(
                title = "Predictive text",
                subtitle = languageSummary,
                checked = state.predictiveText,
                onCheckedChange = {
                    state.predictiveText = it
                    controller.refreshTypingSuggestions()
                },
            )
            SettingsDivider()
            SettingsRow(
                title = "Add image to clipboard",
                subtitle = "Choose one image with the system photo picker",
                onClick = onPickImage,
            )
            SettingsDivider()
            SettingsRow(
                title = "Saved text",
                subtitle = "Edit words saved for suggestions",
                trailing = state.typingHistory.size.takeIf { it > 0 }?.toString(),
                onClick = { showSavedText = true },
            )
            SettingsDivider()
            SwitchSettingsRow(
                title = "Suggest emojis",
                subtitle = state.selectedLanguages.joinToString(", ") { it.label },
                checked = state.suggestEmojis,
                onCheckedChange = {
                    state.suggestEmojis = it
                    controller.refreshTypingSuggestions()
                },
            )
            SettingsDivider()
            SwitchSettingsRow(
                title = "Suggest stickers",
                subtitle = "Emoji pairs, Galaxy Avatar, Preloaded and downloaded stickers",
                checked = suggestStickers,
                onCheckedChange = { suggestStickers = it },
            )
            SettingsDivider()
            SettingsRow(
                title = "Switch Keyboard",
                subtitle = "Choose Onkod Keyboard from the input method picker",
                onClick = {
                    val imm = context.getSystemService(InputMethodManager::class.java)
                    imm?.showInputMethodPicker()
                },
            )
            SettingsDivider()
            SettingsRow(
                title = "Text shortcuts",
                subtitle = "Create shortcuts for frequently used phrases",
                onClick = { showTextShortcuts = true },
            )
            SettingsDivider()
            SwitchSettingsRow(
                title = "Typing history",
                subtitle = "Suggest words you typed before",
                checked = state.typingHistoryEnabled,
                onCheckedChange = {
                    state.typingHistoryEnabled = it
                    controller.refreshTypingSuggestions()
                },
            )
            SettingsDivider()
            SettingsRow(
                title = "Typing methods",
                subtitle = state.typingFeedbackMode.label,
                onClick = { showTypingFeedbackPopup = !showTypingFeedbackPopup },
            )
            if (showTypingFeedbackPopup) {
                TypingFeedbackModePopup(
                    selected = state.typingFeedbackMode,
                    onSelect = {
                        state.typingFeedbackMode = it
                        showTypingFeedbackPopup = false
                    },
                )
            }
        }
        Text("Style and layout", color = Color(0xFF8E8E93), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        SettingsCard {
            SettingsRow("Custom symbols", "")
            SettingsDivider()
            SettingsRow(
                title = "Font size",
                subtitle = fontSizeLabel(state.keyFontScale),
                onClick = { showFontSizePage = true },
            )
            SettingsDivider()
            SwitchSettingsRow(
                title = "High contrast keyboard",
                checked = highContrastKeyboard,
                onCheckedChange = { highContrastKeyboard = it },
            )
            SettingsDivider()
            SwitchSettingsRow(
                title = "Keyboard toolbar",
                checked = keyboardToolbar,
                onCheckedChange = { keyboardToolbar = it },
            )
            SettingsDivider()
            SettingsRow(
                title = "Layout",
                subtitle = "",
                onClick = { showLayoutPage = true },
            )
            SettingsDivider()
            SettingsRow("Mode", "Standard keyboard, Standard keyboard")
            SettingsDivider()
            SettingsRow("Size and transparency", "")
            SettingsDivider()
            SettingsRow(
                title = "Theme",
                subtitle = themeSettingLabel(state.themeOverride),
                onClick = { showThemePopup = !showThemePopup },
            )
            if (showThemePopup) {
                ThemeModePopup(
                    selected = state.themeOverride,
                    onSelect = {
                        state.themeOverride = it
                        showThemePopup = false
                    },
                )
            }
        }
        SettingsCard {
            SettingsRow(
                title = "Reset to default settings",
                subtitle = "",
                onClick = {
                    settings.resetToDefaults()
                    state.layout = KeyboardLayout.QWERTY
                    state.lang = Lang.SO
                    state.selectedLanguages.clear()
                    state.selectedLanguages.addAll(listOf(Lang.SO, Lang.EN, Lang.FR, Lang.EL))
                    state.preferredLayouts.clear()
                    state.clips.clear()
                    state.selectedClipIds.clear()
                    state.usedRecommendationClipIds.clear()
                    state.deletedClipKeys.clear()
                    state.clipboardSuggestionSuppressed = false
                    state.clipboardManagementMode = false
                    state.clipboardExpanded = false
                    state.category = EmojiCategory.SMILEY
                    state.preferredEmojiVariants.clear()
                    state.recentEmojis.clear()
                    state.textShortcuts.clear()
                    state.usedPredictionSuggestions.clear()
                    state.textShortcutToken = ""
                    state.predictionSuggestions.clear()
                    state.nextWordPredictionSuggestions.clear()
                    state.emojiSuggestions.clear()
                    state.themeOverride = null
                    state.page = Page.ABC
                    state.shift = ShiftState.NONE
                    state.haptics = true
                    state.sound = false
                    state.typingFeedbackMode = TypingFeedbackMode.SYSTEM
                    state.autoCapitalise = true
                    state.autoSpacing = true
                    state.autoReplaceLanguages.clear()
                    state.autoSpellCheckLanguages.clear()
                    state.autoSpellCheckLanguages.addAll(state.selectedLanguages)
                    settings.setAutoReplaceLanguages(state.autoReplaceLanguages)
                    settings.setAutoSpellCheckLanguages(state.autoSpellCheckLanguages)
                    state.predictiveText = true
                    state.typingHistoryEnabled = true
                    state.doubleTapPeriod = true
                    state.multilanguagePrediction = true
                    state.suggestEmojis = true
                    state.keyFontScale = 1f
                    state.enterModeOverride = null
                    state.languageSwitchMethod = LanguageSwitchMethod.LANGUAGE_KEY_AND_SPACE_BAR_SWIPE
                    state.numberSymbolLayout = NumberSymbolLayout.LANGUAGE_DEPENDENT
                    state.symbolPopupSymbols = emptyList()
                    Toast.makeText(context, "Settings reset", Toast.LENGTH_SHORT).show()
                },
            )
            SettingsDivider()
            SettingsRow(
                title = "About Onkod Keyboard",
                subtitle = "",
                onClick = { showAbout = true },
            )
        }
    }
}

@Composable
private fun LayoutSettingsPage(
    state: KeyboardState,
    controller: KeyboardController,
    onBack: () -> Unit,
) {
    var numberKeys by remember { mutableStateOf(true) }
    var alternativeCharacters by remember { mutableStateOf(false) }
    var generalComma by remember { mutableStateOf(true) }
    var generalPeriod by remember { mutableStateOf(true) }
    var emailPeriod by remember { mutableStateOf(true) }
    var emailDotCom by remember { mutableStateOf(true) }
    var webPeriod by remember { mutableStateOf(true) }
    var webAddressKeys by remember { mutableStateOf(true) }
    var activeSection by remember { mutableStateOf("General") }
    var showKeyboardPreview by remember { mutableStateOf(false) }
    val colors = keyboardColorsFor(state.resolvedTheme)
    fun setActivePreviewSection(section: String) {
        activeSection = section
        state.inputFieldKind = when (section) {
            "Email address input" -> InputFieldKind.EMAIL
            "Web address input" -> InputFieldKind.WEB
            else -> InputFieldKind.NORMAL
        }
        if (state.inputFieldKind == InputFieldKind.WEB) {
            state.webShortcutLabel = "www."
        }
    }

    SettingsHeader(
        title = "Layout",
        onBack = {
            state.inputFieldKind = InputFieldKind.NORMAL
            onBack()
        },
    )
    SettingsCard {
        SettingsRow("Button and symbol layout", "Default")
    }
    SettingsCard {
        SwitchSettingsRow(
            title = "Number keys",
            subtitle = state.selectedLanguages.joinToString(", ") { it.label },
            checked = numberKeys,
            onCheckedChange = { numberKeys = it },
        )
        SettingsDivider()
        SwitchSettingsRow(
            title = "Alternative characters",
            checked = alternativeCharacters,
            onCheckedChange = { alternativeCharacters = it },
        )
    }
    Text(
        "Spacebar row style",
        color = Color(0xFF8E8E93),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 18.dp),
    )
    SettingsCard {
        SpacebarStyleGroup("General")
        SpacebarStyleToggle(",", generalComma) {
            setActivePreviewSection("General")
            generalComma = it
        }
        SpacebarStyleToggle(".", generalPeriod) {
            setActivePreviewSection("General")
            generalPeriod = it
        }
        SpacebarStyleGroup("Email address input")
        SpacebarStyleToggle("@", emailPeriod) {
            setActivePreviewSection("Email address input")
            emailPeriod = it
        }
        SpacebarStyleToggle(".com", emailDotCom) {
            setActivePreviewSection("Email address input")
            emailDotCom = it
        }
        SpacebarStyleGroup("Web address input")
        SpacebarStyleToggle(".", webPeriod) {
            setActivePreviewSection("Web address input")
            webPeriod = it
        }
        SpacebarStyleToggle(listOf("www.", ".com"), webAddressKeys) {
            setActivePreviewSection("Web address input")
            webAddressKeys = it
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Button(onClick = {
            showKeyboardPreview = true
            state.page = Page.ABC
            setActivePreviewSection(activeSection)
        }) {
            Text("Show keyboard", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (showKeyboardPreview) {
        Text(
            activeSection,
            color = Color(0xFF8E8E93),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 18.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bg),
        ) {
            KeyboardScreen(state = state, controller = controller)
        }
    }
}

private const val MIN_KEY_FONT_SCALE = 0.82f
private const val MAX_KEY_FONT_SCALE = 1.22f
private const val KEY_FONT_SCALE_STEP = 0.05f

@Composable
private fun FontSizePage(
    state: KeyboardState,
    controller: KeyboardController,
    onBack: () -> Unit,
) {
    var showKeyboardPreview by remember { mutableStateOf(false) }
    val colors = keyboardColorsFor(state.resolvedTheme)
    fun updateFontScale(value: Float) {
        state.keyFontScale = value.coerceIn(MIN_KEY_FONT_SCALE, MAX_KEY_FONT_SCALE)
    }

    SettingsHeader(title = "Font size", onBack = onBack)
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "−",
                color = Color(0xFFFF4B2B),
                fontSize = 40.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .clickable { updateFontScale(state.keyFontScale - KEY_FONT_SCALE_STEP) }
                    .padding(horizontal = 6.dp),
            )
            Slider(
                value = state.keyFontScale.coerceIn(MIN_KEY_FONT_SCALE, MAX_KEY_FONT_SCALE),
                onValueChange = ::updateFontScale,
                valueRange = MIN_KEY_FONT_SCALE..MAX_KEY_FONT_SCALE,
                steps = 6,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF3F82FF),
                    activeTrackColor = Color(0xFF3F82FF),
                    inactiveTrackColor = Color(0xFF545458),
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color(0xFF8E8E93),
                ),
                modifier = Modifier.weight(1f),
            )
            Text(
                "+",
                color = Color(0xFF18B957),
                fontSize = 46.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .clickable { updateFontScale(state.keyFontScale + KEY_FONT_SCALE_STEP) }
                    .padding(horizontal = 6.dp),
            )
        }
    }
    Spacer(Modifier.height(if (showKeyboardPreview) 28.dp else 420.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Button(
            onClick = {
                showKeyboardPreview = true
                state.page = Page.ABC
                state.inputFieldKind = InputFieldKind.NORMAL
            },
        ) {
            Text("Show keyboard", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (showKeyboardPreview) {
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bg),
        ) {
            KeyboardScreen(state = state, controller = controller)
        }
    }
}

private fun fontSizeLabel(scale: Float): String =
    when {
        scale < 0.95f -> "Small"
        scale > 1.08f -> "Large"
        else -> "Default"
    }

@Composable
private fun SpacebarStyleGroup(title: String) {
    Text(
        title,
        color = Color(0xFF8E8E93),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
    )
}

@Composable
private fun SpacebarStyleToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SpacebarStyleToggle(listOf(label), checked, onCheckedChange)
}

@Composable
private fun SpacebarStyleToggle(
    labels: List<String>,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEach { label ->
                Box(
                    modifier = Modifier
                        .width(if (label.length > 2) 86.dp else 48.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = Color(0xFF1C1C1E), fontSize = 16.sp)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AboutOnkodPage(
    onBack: () -> Unit,
) {
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val packageInfo = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
    }
    val versionName = packageInfo?.versionName ?: "1.0"

    if (showPrivacyPolicy) {
        BackHandler { showPrivacyPolicy = false }
        PrivacyPolicyPage(onBack = { showPrivacyPolicy = false })
        return
    }

    SettingsHeader(title = "About Onkod Keyboard", onBack = onBack)
    SettingsCard {
        SettingsRow(
            title = "Onkod Keyboard",
            subtitle = "Somali keyboard · SH · DH · KH",
        )
        SettingsDivider()
        SettingsRow(
            title = "Version",
            subtitle = versionName,
        )
        SettingsDivider()
        SettingsRow(
            title = "Package name",
            subtitle = context.packageName,
        )
        SettingsDivider()
        SettingsRow(
            title = "Privacy Policy",
            subtitle = "Privacy-first, on-device keyboard policy",
            onClick = { showPrivacyPolicy = true },
        )
    }
}

@Composable
private fun PrivacyPolicyPage(
    onBack: () -> Unit,
) {
    var showSomali by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Text(
            text = if (showSomali) "Siyaasadda Asturnaanta" else "Privacy Policy",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .clickable { showSomali = !showSomali }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (showSomali) "So / En" else "En / So",
                color = Color.Black,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
            )
        }
    }
    SettingsCard {
        Text(
            text = if (showSomali) ONKOD_PRIVACY_POLICY_SO else ONKOD_PRIVACY_POLICY,
            color = Color.White,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

private val ONKOD_PRIVACY_POLICY = """
Privacy Policy for Onkod Keyboard

Effective Date: August 29, 2026
Last Updated: August 29, 2026

Onkod Keyboard (“Onkod,” “we,” “our,” or “the app”) respects your privacy. Onkod is designed with a privacy-first approach: keyboard processing, clipboard features, and personalized typing features operate locally on your device.

Onkod does not operate a server for collecting your typing data, and your typed content is not uploaded to us.

1. Information We Collect

Onkod Keyboard does not collect personal data from you.

We do not collect, upload, transmit, or store on external servers:

• Text you type
• Passwords
• Messages
• Search queries
• Clipboard contents
• Screenshots stored in the clipboard
• Personalized learned words
• Typing patterns
• Contacts
• Photos
• Files
• Location
• Device identifiers for tracking
• Advertising identifiers
• Browsing activity

Onkod does not maintain user accounts or cloud profiles.

2. Text You Type

Onkod Keyboard must process keystrokes locally in order to function as a keyboard.

The text you type is processed on your device for features such as:

• Entering text
• Predictive text
• Word suggestions
• Spell checking
• Auto replacement
• Emoji suggestions
• Other enabled smart typing features

Your typed text is not sent to Onkod servers or any external server.

Onkod does not remotely monitor what you type.

3. Personalized Predictions and On-Device Learning

Onkod may provide personalized text predictions by learning from your typing.

When personalized learning is enabled:

• Learning takes place entirely on your device.
• Learned words and typing patterns remain on your device.
• The learned information is not uploaded to Onkod.
• The information is not shared with third parties.
• The information is not used for advertising.
• The information is not used to create a remote user profile.

Users can disable personalized prediction or learning features through Onkod Keyboard settings.

Users can also clear learned words and personalized typing data from the keyboard settings.

Where Android identifies an input field as a password or another sensitive authentication field, Onkod does not intentionally use that content for personalized learning.

4. Predictive Text

Predictive text may analyze the words being typed locally to provide relevant suggestions.

Prediction processing occurs locally on your device.

Enabling predictive text does not cause your typed content to be uploaded to Onkod.

You can enable or disable predictive text at any time from the keyboard settings.

5. Clipboard

Onkod includes clipboard functionality that may allow you to:

• View recently copied content
• Reuse clipboard items
• Pin clipboard items
• Delete clipboard items
• Add an image you explicitly choose with Android's system photo picker

Clipboard content is handled locally on your device.

Onkod does not upload clipboard contents to a server and does not share clipboard contents with third parties.

You can delete clipboard items or clear clipboard history through the keyboard interface or settings.

Pinned clipboard items may remain stored locally until you manually remove them.

6. Images Added to Clipboard

When you choose “Add image to clipboard”, Android's system photo picker lets you select one image without giving Onkod access to your photo library.

The selected image is copied into Onkod's local clipboard storage on your device.

Onkod does not upload, transmit, analyze remotely, or store the selected image on an Onkod server.

You can delete the selected image from Onkod's clipboard at any time.

7. Sensitive Information

Because keyboards may be used in many types of applications, users may sometimes enter sensitive information.

Onkod is designed to minimize unnecessary storage of sensitive input.

Onkod does not intentionally collect or transmit:

• Passwords
• PIN codes
• One-time passwords (OTPs)
• Payment credentials
• Authentication information

Sensitive input must not be used for remote profiling or remote training because Onkod does not transmit typing data to external servers.

8. Internet and Servers

Onkod Keyboard does not require an Onkod account or Onkod cloud server for its core keyboard functionality.

Typing, predictions, learning, and clipboard processing are designed to operate locally on your device.

Onkod does not maintain a database containing users' typed text.

9. Advertising and Tracking

Onkod does not use your typed content for advertising.

Onkod does not sell your personal information.

Onkod does not sell your typing data.

Onkod does not create advertising profiles based on what you type.

Onkod does not share your keyboard input with advertisers.

10. Analytics and Tracking Technologies

Onkod does not use your typed text for analytics or behavioral tracking.

If analytics, crash reporting, advertising, cloud synchronization, or other network-based services are added to Onkod in the future, this Privacy Policy will be updated to accurately explain what information those services process.

Any future data-processing functionality will be implemented in accordance with applicable privacy requirements.

11. Third-Party Data Sharing

Onkod does not sell, rent, or share your typed text, personalized typing data, or clipboard content with third parties.

Because personalized typing and clipboard processing are performed locally, this information does not need to be transferred to Onkod for those features to work.

12. Data Storage

Certain information may be stored locally on your device to provide features you choose to use.

This may include:

• Learned words
• Personalized prediction information
• Keyboard preferences
• Clipboard history
• Pinned clipboard items
• Text shortcuts
• Language preferences
• Keyboard configuration

This locally stored information remains on your device and is not stored on Onkod servers.

13. Data Retention

Local data may remain on your device for as long as necessary to provide the feature associated with it.

For example:

• Learned words may remain until you clear learned data.
• Clipboard entries may remain according to the clipboard's retention behavior.
• Pinned clipboard items may remain until you remove them.
• Keyboard preferences may remain until they are changed, cleared, or the app is uninstalled.

Because Onkod does not maintain server-side user profiles containing this information, there is no corresponding Onkod cloud database from which this information needs to be deleted.

14. Deleting Your Data

You remain in control of locally stored Onkod data.

Depending on the feature, you may delete data by:

• Clearing learned words and personalized data
• Clearing clipboard history
• Deleting individual clipboard items
• Removing pinned clipboard items
• Resetting keyboard settings
• Clearing the app's data through Android settings
• Uninstalling Onkod Keyboard

Clearing the app's storage or uninstalling the app generally removes locally stored Onkod application data from the device, subject to Android system behavior.

15. Permissions

Onkod may request or rely on Android capabilities necessary to provide keyboard-related functionality.

Permissions or system access are used only for the functionality for which they are required.

Onkod does not use keyboard permissions as a means to secretly collect or transmit what you type.

The exact permissions available may depend on your Android version and the Onkod features you enable.

16. Input Method Access

Android keyboards operate as Input Method Editors (IMEs). As a result, Onkod must receive the keystrokes you enter while Onkod is the active keyboard.

This access is necessary for Onkod to enter text into applications.

Receiving text for local keyboard processing does not mean that Onkod sends that text to us.

Your keyboard input is processed locally according to the functionality described in this Privacy Policy.

17. Children's Privacy

Onkod does not knowingly collect personal information from children or adults through its keyboard input because typed content is not transmitted to Onkod servers.

Onkod does not use children's typed content for advertising or remote profiling.

Parents and guardians should manage device and application access as appropriate for their children.

18. Security

Onkod is designed to minimize privacy risks by keeping keyboard processing and personalized information on the user's device whenever possible.

No method of software storage can guarantee absolute security. However, avoiding unnecessary transmission of typing data reduces exposure associated with remote collection and storage.

Users should also keep their Android device, operating system, and applications appropriately secured.

19. No Sale of Personal Data

Onkod does not sell your personal information.

Onkod does not sell:

• Typed text
• Clipboard content
• Learned words
• Typing patterns
• Keyboard usage content

20. Changes to This Privacy Policy

We may update this Privacy Policy when Onkod's features, technology, or legal requirements change.

If a future version of Onkod introduces functionality that changes how user information is processed, this Privacy Policy will be updated accordingly.

The “Last Updated” date at the top of this policy indicates when the policy was most recently revised.

21. Contact Us

If you have questions, concerns, or requests regarding this Privacy Policy or Onkod Keyboard, you can contact us at:

App: Onkod Keyboard
Developer: Ismail Ainte
Email: mail@ismailainte.com

© 2026 Onkod Keyboard. All rights reserved.
""".trimIndent()

private val ONKOD_PRIVACY_POLICY_SO = """
Siyaasadda Asturnaanta ee Onkod Keyboard

Taariikhda Dhaqan-galka: 29 Agoosto 2026
Markii ugu dambeysay ee la cusboonaysiiyey: 29 Agoosto 2026

Onkod Keyboard (“Onkod”, “annaga”, ama “app-ka”) wuxuu muhiimad weyn siinayaa asturnaanta isticmaalaha. Onkod waxaa loo dhisay qaab privacy-first ah, taas oo ka dhigan in hawlaha keyboard-ka, clipboard-ka, saadaasha qoraalka iyo barashada habka qoraalka ay dhammaantood ka dhacaan qalabkaaga gudihiisa.

Onkod ma laha server lagu ururiyo qoraalka aad qorto, mana soo gudbino qoraalkaaga ama xogta clipboard-ka meel ka baxsan qalabkaaga.

1. Xogta aan ururinno

Onkod Keyboard ma ururiyo xog shakhsiyeed oo isticmaalaha ah.

Ma ururinno, ma dirno, mana kaydinno server dibadda ah:

• Qoraalka aad qorto
• Furayaasha sirta ah (passwords)
• Farriimaha
• Waxyaabaha aad raadiso
• Xogta clipboard-ka
• Screenshots-ka ku jira clipboard-ka
• Erayada keyboard-ku kaa barto
• Habka aad wax u qorto
• Contacts-kaaga
• Sawirradaada
• Faylashaada
• Goobta aad joogto
• Aqoonsiga qalabka ee raadraaca loo adeegsado
• Advertising ID
• Dhaqdhaqaaqaaga internetka

Onkod sidoo kale ma laha user account ama cloud profile lagu kaydiyo xogta isticmaalaha.

2. Qoraalka aad qorto

Si Onkod Keyboard uu u shaqeeyo, waa inuu gudaha qalabka ka farsameeyaa furayaasha aad taabato iyo qoraalka aad gelinayso.

Qoraalka waxaa qalabkaaga gudihiisa loogu isticmaali karaa hawlo ay ka mid yihiin:

• Qorista qoraalka
• Predictive text
• Soo-jeedinta erayada
• Saxidda higgaadda
• Auto replace
• Soo-jeedinta emoji-yada
• Hawlaha kale ee Smart Typing ee aad shiddo

Qoraalka aad qorto looma diro Onkod, server, ama adeeg kale oo dibadda ah.

Onkod meel fog kama daawado mana kaydiyo waxa aad qorto.

3. Saadaasha gaarka ah iyo barashada qalabka gudihiisa

Onkod wuxuu awood u yeelan karaa inuu barto erayada iyo qaabka aad wax u qorto si uu kuu siiyo saadaal iyo soo-jeedin qoraal oo kaa sii habboon.

Marka personalized learning la shido:

• Barashadu waxay ka dhacaysaa qalabkaaga gudihiisa.
• Erayada la bartay waxay ku sii jiraan qalabkaaga.
• Habka qoraalkaaga looma diro Onkod.
• Xogtaas cid saddexaad lama wadaago.
• Looma isticmaalo xayeysiis.
• Looma isticmaalo in lagaa sameeyo profile online ah.

Waxaad mar kasta ka damin kartaa barashada gaarka ah Settings-ka Onkod.

Waxaad sidoo kale tirtiri kartaa erayada iyo xogta uu keyboard-ku kaa bartay.

Onkod si ula kac ah ugama barto qoraalka ku jira meelaha Android u aqoonsado password ama xog kale oo aqoonsi oo xasaasi ah.

4. Predictive Text

Predictive Text wuxuu gudaha qalabkaaga ku falanqayn karaa erayada aad qorayso si uu kuu siiyo erayada xiga ama soo-jeedin ku habboon.

Hawshan oo dhan waxay ka dhacaysaa qalabkaaga gudihiisa.

Shididda Predictive Text macnaheedu ma aha in qoraalkaaga loo diro Onkod.

Waxaad Predictive Text-ka ka shidi ama ka damin kartaa Settings-ka keyboard-ka wakhti kasta.

5. Clipboard

Onkod wuxuu leeyahay clipboard kuu oggolaan kara inaad:

• Aragto waxyaabihii dhowaan aad copy-gareysay
• Dib u isticmaasho qoraal la copy-gareeyey
• Pin-gareyso clipboard items
• Tirtirto clipboard items
• Ku darto sawir aad si cad uga dooratay Android system photo picker-ka

Xogta clipboard-ka waxaa lagu farsameeyaa oo lagu kaydiyaa qalabkaaga gudihiisa.

Onkod ma upload-gareeyo clipboard-ka, mana la wadaago cid saddexaad.

Waxaad tirtiri kartaa clipboard items-ka ama clipboard history-ga wakhti kasta.

Waxyaabaha aad pin-gareyso waxay qalabka ku sii jiri karaan ilaa aad adigu ka tirtirto.

6. Sawirrada lagu daro Clipboard-ka

Markaad doorato “Add image to clipboard”, Android system photo picker-ka ayaa kuu oggolaanaya inaad hal sawir doorato adigoon Onkod siin gelitaanka dhammaan sawirradaada.

Sawirka aad dooratay:

• Waxay ku sii jiraan qalabkaaga
• Looma diro Onkod
• Server laguma kaydiyo
• Meel fog lagama falanqeeyo
• Cid kale lama wadaago

Waxaad sawirkaas ka tirtiri kartaa clipboard-ka Onkod wakhti kasta.

7. Xogta xasaasiga ah

Keyboard waxaa lagu isticmaali karaa apps badan, waxaana dhici karta in isticmaaluhu qoro xog xasaasi ah.

Onkod waxaa loo dhisay inuu yareeyo kaydinta aan loo baahnayn ee xogta noocaas ah.

Onkod si ula kac ah uma ururiyo mana gudbiyo:

• Passwords
• PIN codes
• OTP codes
• Xogta lacag-bixinta
• Xogta lagu xaqiijiyo aqoonsiga

Xogta noocaas ah looma isticmaalo remote training ama profiling, sababtoo ah Onkod qoraalkaaga uma gudbiyo server dibadda ah.

8. Internet iyo Server

Onkod Keyboard uma baahna Onkod account ama Onkod cloud server si uu u fuliyo hawlaha muhiimka ah ee keyboard-ka.

Qorista, saadaasha qoraalka, barashada gaarka ah iyo clipboard-ku waxay dhammaantood u shaqeeyaan gudaha qalabkaaga.

Onkod ma hayo database ay ku jiraan qoraallada ay isticmaalayaashu qoreen.

9. Xayeysiis iyo Raadraac

Onkod qoraalka aad qorto uma isticmaalo xayeysiis.

Onkod:

• Ma iibiyo xogtaada shakhsiyeed
• Ma iibiyo qoraalka aad qorto
• Kama sameeyo advertising profile qoraalkaaga
• Qoraalkaaga lama wadaago xayeysiiyeyaasha

10. Analytics iyo Tracking

Onkod qoraalka aad qorto uma isticmaalo analytics ama behavioral tracking.

Haddii mustaqbalka lagu daro analytics, crash reporting, advertising, cloud synchronization, ama adeeg kale oo internet ku shaqeeya, Siyaasaddan Asturnaanta waa la cusboonaysiin doonaa si ay si cad u sheegto xogta adeegyadaas isticmaalaan iyo sababta loo isticmaalo.

11. La wadaagista xogta cid saddexaad

Onkod ma iibiyo, ma kireeyo, mana la wadaago cid saddexaad:

• Qoraalka aad qorto
• Erayada keyboard-ku kaa bartay
• Habka aad wax u qorto
• Clipboard content-kaaga

Maadaama hawlahani qalabkaaga gudihiisa ka dhacaan, looma baahna in xogtaas loo soo diro Onkod.

12. Xogta lagu kaydiyo qalabkaaga

Onkod wuxuu qalabkaaga gudihiisa ku kaydin karaa xog loo baahan yahay si features-ka aad dooratay ay u shaqeeyaan.

Waxaa ka mid noqon kara:

• Erayada la bartay
• Xogta personalized predictions
• Keyboard preferences
• Clipboard history
• Pinned clipboard items
• Text shortcuts
• Language preferences
• Keyboard configuration

Xogtan waxay ku sii jirtaa qalabkaaga, lagumana kaydiyo Onkod server.

13. Muddada xogta la hayo

Xogta local-ka ah waxay qalabkaaga ku jiri kartaa inta feature-kaas loogu baahan yahay.

Tusaale ahaan:

• Erayada la bartay waxay jiri karaan ilaa aad tirtirto
• Clipboard entries waxay jiri karaan iyadoo ku xiran habka clipboard-ku u shaqeeyo
• Pinned items waxay jiri karaan ilaa aad adigu ka saarto
• Keyboard settings waxay jiri karaan ilaa aad beddesho, reset-gareyso ama app-ka tirtirto

Maadaama Onkod uusan hayn user profile ama database server ku jira, ma jiro server Onkod ah oo xogtan laga tirtirayo.

14. Sida aad xogtaada u tirtiri karto

Adiga ayaa gacanta ku haya xogta Onkod ee qalabkaaga ku kaydsan.

Waxaad xogta tirtiri kartaa adigoo:

• Tirtiraya learned words iyo personalized data
• Nadiifinaya clipboard history
• Tirtiraya clipboard item gaar ah
• Ka saaraya pinned clipboard items
• Reset-gareynaya keyboard settings
• Android Settings ka clear-gareynaya app data
• Uninstall-gareynaya Onkod Keyboard

Marka app data la tirtiro ama Onkod la uninstall-gareeyo, xogta local-ka ah guud ahaan waa laga saaraa qalabka iyadoo la raacayo habka Android u maareeyo app data.

15. Permissions

Onkod wuxuu isticmaali karaa Android permissions ama system access loo baahan yahay si features-ka keyboard-ku u shaqeeyaan.

Permissions-ka waxaa loo isticmaalaa oo keliya hawsha loogu baahan yahay.

Onkod uma isticmaalo keyboard permissions si qarsoodi ah loogu ururiyo ama loogu gudbiyo waxa aad qorto.

Permissions-ka saxda ahi waxay ku xirnaan karaan Android version-kaaga iyo features-ka Onkod ee aad isticmaasho.

16. Input Method Access

Android keyboards waxay u shaqeeyaan sida Input Method Editor (IME). Taas macnaheedu waa in Onkod uu u baahan yahay inuu helo furayaasha aad taabato marka uu yahay keyboard-ka shaqaynaya.

Helitaanka qoraalkan waxaa looga baahan yahay oo keliya inuu qoraalka geliyo app-ka aad isticmaalayso iyo inuu bixiyo features-ka keyboard-ka.

Tani macnaheedu ma aha in qoraalkaaga loo soo diro Onkod.

Qoraalka waxaa lagu farsameeyaa gudaha qalabkaaga.

17. Asturnaanta carruurta

Onkod si ula kac ah ugama ururiyo xog shakhsiyeed carruurta ama dadka waaweyn iyadoo loo marayo qoraalka keyboard-ka, sababtoo ah qoraalka looma gudbiyo Onkod server.

Onkod qoraalka carruurta uma isticmaalo xayeysiis ama remote profiling.

Waalidiinta iyo masuuliyiinta carruurta waxaa lagu dhiirrigelinayaa inay si habboon u maamulaan isticmaalka qalabka iyo apps-ka.

18. Ammaanka

Onkod waxaa loo dhisay inuu yareeyo khataraha asturnaanta isagoo xogta keyboard-ka iyo personalized information-ka ku ilaalinaya qalabka isticmaalaha intii suuragal ah.

Nidaam software ah 100% ammaan lama ballanqaadi karo, laakiin ka fogaanshaha gudbinta aan loo baahnayn ee qoraalka isticmaalaha waxay yaraynaysaa khataraha ka iman kara kaydinta xogta server dibadda ah.

Isticmaalayaasha waxaa sidoo kale lagu dhiirrigelinayaa inay Android-ka iyo apps-kooda si joogto ah u cusboonaysiiyaan.

19. Ma iibinno xogtaada

Onkod ma iibiyo xogtaada shakhsiyeed.

Gaar ahaan ma iibino:

• Qoraalka aad qorto
• Clipboard content-ka
• Learned words
• Typing patterns
• Keyboard usage content

20. Isbeddellada Siyaasaddan Asturnaanta

Waxaan mararka qaar cusboonaysiin karnaa Siyaasaddan Asturnaanta marka features-ka Onkod, teknoolojiyadda ama shuruudaha sharci ay is beddelaan.

Haddii mustaqbalka Onkod lagu daro feature beddelaya sida xogta isticmaalaha loo farsameeyo, Siyaasaddan Asturnaanta waa la cusboonaysiin doonaa.

Taariikhda “Markii ugu dambeysay ee la cusboonaysiiyey” ee kore ayaa muujinaysa goorta policy-ga ugu dambeysay wax laga beddelay.

21. Nala soo xiriir

Haddii aad qabto su'aal, cabasho ama codsi ku saabsan Siyaasaddan Asturnaanta ama Onkod Keyboard, waxaad nagala soo xiriiri kartaa:

App: Onkod Keyboard
Developer: Ainte
Email: mail@ismailainte.com

© 2026 Ainte — Onkod Keyboard. Xuquuqda oo dhan way dhowran tahay.
""".trimIndent()

@Composable
private fun LanguagesAndTypesPage(
    state: KeyboardState,
    controller: KeyboardController,
    onBack: () -> Unit,
    onManageLanguages: () -> Unit,
) {
    var showSwitchingPopup by remember { mutableStateOf(false) }
    var showNumberSymbolsPopup by remember { mutableStateOf(false) }
    var selectedLayoutLanguage by remember { mutableStateOf<Lang?>(null) }

    selectedLayoutLanguage?.let { lang ->
        BackHandler { selectedLayoutLanguage = null }
        LanguageLayoutPage(
            lang = lang,
            state = state,
            controller = controller,
            onBack = { selectedLayoutLanguage = null },
        )
        return
    }
    BackHandler(enabled = showSwitchingPopup || showNumberSymbolsPopup) {
        showSwitchingPopup = false
        showNumberSymbolsPopup = false
    }

    SettingsHeader(title = "Languages and types", onBack = onBack, showMore = true)
    SettingsCard {
        state.selectedLanguages.forEachIndexed { index, lang ->
            LanguageTypeRow(
                lang = lang,
                layout = selectedLayoutFor(state, lang),
                onClick = { selectedLayoutLanguage = lang },
            )
            if (index != state.selectedLanguages.lastIndex) SettingsDivider()
        }
    }
    SettingsCard {
        SettingsRow("Manage input languages", "", onClick = onManageLanguages)
    }
    SettingsCard {
        SettingsRow(
            "Numbers and symbols",
            state.numberSymbolLayout.label,
            onClick = {
                showNumberSymbolsPopup = !showNumberSymbolsPopup
                showSwitchingPopup = false
            },
        )
    }
    SettingsCard {
        SettingsRow(
            "Language switching method",
            state.languageSwitchMethod.label,
            onClick = {
                showSwitchingPopup = !showSwitchingPopup
                showNumberSymbolsPopup = false
            },
        )
    }
    if (showNumberSymbolsPopup) {
        NumberSymbolsPopup(
            selected = state.numberSymbolLayout,
            onSelect = {
                state.numberSymbolLayout = it
                showNumberSymbolsPopup = false
            },
        )
    }
    if (showSwitchingPopup) {
        LanguageSwitchMethodPopup(
            selected = state.languageSwitchMethod,
            onSelect = {
                controller.setLanguageSwitchMethod(it)
                showSwitchingPopup = false
            },
        )
    }
}

@Composable
private fun LanguageLayoutPage(
    lang: Lang,
    state: KeyboardState,
    controller: KeyboardController,
    onBack: () -> Unit,
) {
    val selectedLayout = selectedLayoutFor(state, lang)
    val layouts = layoutCycleForLanguage(lang)

    SettingsHeader(title = lang.label, onBack = onBack)
    SettingsCard {
        layouts.forEachIndexed { index, layout ->
            LayoutChoiceRow(
                label = layoutDisplayName(layout, lang),
                selected = layout == selectedLayout,
                onClick = { controller.setLayoutForLanguage(lang, layout) },
            )
            if (index != layouts.lastIndex) SettingsDivider()
        }
    }
}

@Composable
private fun LayoutChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(16.dp))
        Text(label, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Normal)
    }
}

@Composable
private fun NumberSymbolsPopup(
    selected: NumberSymbolLayout,
    onSelect: (NumberSymbolLayout) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(0.72f)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF3A3A3C))
            .padding(vertical = 14.dp),
    ) {
        NumberSymbolLayout.entries.forEach { method ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(method) }
                    .padding(horizontal = 24.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    method.label,
                    color = if (method == selected) Color(0xFF5F8DEF) else Color.White,
                    fontSize = 18.sp,
                    fontWeight = if (method == selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                if (method == selected) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF5F8DEF),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageSwitchMethodPopup(
    selected: LanguageSwitchMethod,
    onSelect: (LanguageSwitchMethod) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF3A3A3C))
            .padding(vertical = 14.dp),
    ) {
        LanguageSwitchMethod.entries.forEach { method ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(method) }
                    .padding(horizontal = 24.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    method.label,
                    color = if (method == selected) Color(0xFF5F8DEF) else Color.White,
                    fontSize = 18.sp,
                    fontWeight = if (method == selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                if (method == selected) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF5F8DEF),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModePopup(
    selected: ThemeMode?,
    onSelect: (ThemeMode?) -> Unit,
) {
    val options = listOf(
        null to "System mode",
        ThemeMode.DARK to "Dark mode",
        ThemeMode.LIGHT to "Light mode",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF3A3A3C))
            .padding(vertical = 14.dp),
    ) {
        options.forEach { (mode, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 24.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    color = if (mode == selected) Color(0xFF4B8CF7) else Color.White,
                    fontSize = 18.sp,
                    fontWeight = if (mode == selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                if (mode == selected) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF4B8CF7),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingFeedbackModePopup(
    selected: TypingFeedbackMode,
    onSelect: (TypingFeedbackMode) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF3A3A3C))
            .padding(vertical = 14.dp),
    ) {
        TypingFeedbackMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 24.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    mode.label,
                    color = if (mode == selected) Color(0xFF4B8CF7) else Color.White,
                    fontSize = 18.sp,
                    fontWeight = if (mode == selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                if (mode == selected) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF4B8CF7),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

private fun themeSettingLabel(themeOverride: ThemeMode?): String = when (themeOverride) {
    null -> "System mode"
    ThemeMode.DARK -> "Dark mode"
    ThemeMode.LIGHT -> "Light mode"
}

private fun enabledLanguageSummary(enabledLanguages: List<Lang>, selectedLanguages: List<Lang>): String {
    val enabledSelectedLanguages = selectedLanguages.filter { it in enabledLanguages }
    return if (enabledSelectedLanguages.isEmpty()) {
        "Off"
    } else {
        enabledSelectedLanguages.take(5).joinToString(", ") { it.label }
    }
}

@Composable
private fun ManageInputLanguagesPage(
    state: KeyboardState,
    controller: KeyboardController,
    onBack: () -> Unit,
) {
    SettingsHeader(title = "Manage input lan...", onBack = onBack, showSearch = true, showMore = true)
    Text(
        "Downloaded languages",
        color = Color(0xFF8E8E93),
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        modifier = Modifier.padding(start = 18.dp),
    )
    SettingsCard {
        val orderedLanguages = Lang.entries.sortedBy { if (it in state.selectedLanguages) 0 else 1 }
        orderedLanguages.forEachIndexed { index, lang ->
            ManageLanguageRow(
                lang = lang,
                checked = lang in state.selectedLanguages,
                onToggle = { controller.toggleSelectedLanguage(lang) },
            )
            if (index != orderedLanguages.lastIndex) SettingsDivider()
        }
    }
}

@Composable
private fun LanguageFeatureSettingsPage(
    title: String,
    description: String,
    state: KeyboardState,
    enabledLanguages: List<Lang>,
    onBack: () -> Unit,
    onToggle: (Lang, Boolean) -> Unit,
    subtitleFor: (Lang) -> String,
) {
    SettingsHeader(title = title, onBack = onBack)
    Text(
        description,
        color = Color(0xFFE5E5EA),
        fontSize = 16.sp,
        lineHeight = 24.sp,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
    Spacer(Modifier.height(18.dp))
    SettingsCard {
        state.selectedLanguages.forEachIndexed { index, lang ->
            SwitchSettingsRow(
                title = lang.label,
                subtitle = subtitleFor(lang),
                checked = lang in enabledLanguages,
                onCheckedChange = { enabled -> onToggle(lang, enabled) },
            )
            if (index != state.selectedLanguages.lastIndex) SettingsDivider()
        }
    }
}

@Composable
private fun MoreTypingOptionsPage(
    state: KeyboardState,
    onBack: () -> Unit,
) {
    SettingsHeader(title = "More typing options", onBack = onBack)
    SettingsCard {
        SwitchSettingsRow(
            title = "Auto capitalise",
            checked = state.autoCapitalise,
            onCheckedChange = { state.autoCapitalise = it },
        )
        SettingsDivider()
        SettingsRow(
            title = "Auto spacing",
            subtitle = state.selectedLanguages.take(4).joinToString(", ") { it.label },
            onClick = { state.autoSpacing = !state.autoSpacing },
        )
        SettingsDivider()
        SwitchSettingsRow(
            title = "Double tap space bar to add full stop",
            checked = state.doubleTapPeriod,
            onCheckedChange = { state.doubleTapPeriod = it },
        )
        SettingsDivider()
        SwitchSettingsRow(
            title = "Multilanguage text prediction",
            subtitle = "Get predicted text in all of your supported input languages.",
            checked = state.multilanguagePrediction,
            onCheckedChange = { state.multilanguagePrediction = it },
        )
    }
}

@Composable
private fun SettingsHeader(
    title: String,
    onBack: () -> Unit,
    showSearch: Boolean = false,
    showMore: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
        if (showSearch) {
            Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.White, modifier = Modifier.size(31.dp))
            Spacer(Modifier.width(16.dp))
        }
        if (showMore) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun SwitchSettingsRow(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Color(0xFF8E8E93), fontSize = 14.5.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LanguageTypeRow(
    lang: Lang,
    layout: KeyboardLayout,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Text(lang.label, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Normal)
        Spacer(Modifier.height(4.dp))
        Text(layoutDisplayName(layout, lang), color = Color(0xFF5F8DEF), fontSize = 15.sp)
    }
}

@Composable
private fun ManageLanguageRow(lang: Lang, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(lang.label, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Normal)
            Spacer(Modifier.height(4.dp))
            Text(languageSubtitle(lang), color = Color(0xFF8E8E93), fontSize = 16.sp, fontWeight = FontWeight.Normal)
        }
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

private fun selectedLayoutFor(state: KeyboardState, lang: Lang): KeyboardLayout {
    val layouts = layoutCycleForLanguage(lang)
    return state.preferredLayouts[lang]?.takeIf { it in layouts } ?: defaultLayoutForLanguage(lang)
}

private fun languageSubtitle(lang: Lang): String = when (lang) {
    Lang.SO -> "Somali"
    Lang.EN -> "English (US)"
    Lang.EN_UK -> "English (UK)"
    Lang.FR -> "French (FR)"
    Lang.EL -> "Greek"
    Lang.TR -> "Turkish"
    Lang.FA -> "Persian"
    Lang.ES -> "Spanish"
    Lang.AR -> "Arabic"
    Lang.HI -> "Hindi"
    Lang.PT -> "Portuguese"
    Lang.JA -> "Japanese"
    Lang.ZH -> "Chinese (CN)"
    Lang.KO -> "Korean"
    Lang.RU -> "Russian"
    Lang.UK -> "Ukrainian"
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF1C1C1E))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        content = content,
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Normal)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = Color(0xFF5F8DEF), fontSize = 13.5.sp, lineHeight = 18.sp, maxLines = 2)
            }
        }
        if (trailing != null) {
            Text(trailing, color = Color(0xFF5F8DEF), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFF3A3A3C)),
    )
}

@Composable
private fun TextShortcutsSettings(
    state: KeyboardState,
    controller: KeyboardController,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var shortcut by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Text("Text shortcuts", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable { showAddDialog = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add shortcut", tint = Color.White, modifier = Modifier.size(31.dp))
            }
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete shortcuts", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        Text(
            "Create shortcuts for frequently used phrases.\nType a shortcut to see it as a text suggestion. For example, you could set “example@goobolabs.com” to be suggested whenever you type “email.”",
            color = Color(0xFFE5E5EA),
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
        )
        if (state.textShortcuts.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.textShortcuts
                    .sortedBy { it.shortcut.lowercase() }
                    .groupBy { it.shortcut.firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
                    .forEach { (letter, items) ->
                        Text(letter, color = Color(0xFF8E8E93), fontSize = 14.sp, fontWeight = FontWeight.Normal)
                        items.forEach { item ->
                            Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF1C1C1E))
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.shortcut, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Normal)
                            Spacer(Modifier.height(4.dp))
                            Text(item.phrase, color = Color(0xFFAEAEB2), fontSize = 14.5.sp, maxLines = 1)
                        }
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { controller.deleteTextShortcut(item.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete shortcut", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                        }
                }
            }
        }
    }

    if (showAddDialog) {
        Dialog(onDismissRequest = { showAddDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF242426))
                    .padding(horizontal = 26.dp, vertical = 24.dp),
            ) {
                Text("Add shortcut", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = shortcut,
                    onValueChange = { shortcut = it },
                    label = { Text("Shortcut") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it },
                    label = { Text("Expanded phrase") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("Cancel", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFF4A4A4C)))
                    TextButton(
                        enabled = shortcut.isNotBlank() && phrase.isNotBlank(),
                        onClick = {
                            if (controller.addTextShortcut(shortcut, phrase)) {
                                shortcut = ""
                                phrase = ""
                                showAddDialog = false
                            }
                        },
                    ) {
                        Text(
                            "Add",
                            color = if (shortcut.isNotBlank() && phrase.isNotBlank()) Color.White else Color(0xFF8E8E93),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedTextSettings(
    state: KeyboardState,
    controller: KeyboardController,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var savedText by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<TypingHistoryItem?>(null) }
    var editingText by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    val savedItems = state.typingHistory
        .sortedWith(
            compareBy<TypingHistoryItem> { it.text.lowercase(Locale.ROOT) }
                .thenBy { it.lang.label },
        )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Text("Saved text", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable { showAddDialog = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add saved text", tint = Color.White, modifier = Modifier.size(31.dp))
            }
        }
        Text(
            "Edit or delete the words Onkod saved for predictions. New words are saved for your current keyboard language.",
            color = Color(0xFFE5E5EA),
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
        )
        Spacer(Modifier.height(18.dp))
        if (savedItems.isEmpty()) {
            SettingsCard {
                Text("No saved text", color = Color.White, fontSize = 19.sp)
                Spacer(Modifier.height(4.dp))
                Text("Words you use will appear here.", color = Color(0xFF8E8E93), fontSize = 14.5.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                savedItems
                    .groupBy { it.text.firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
                    .forEach { (letter, items) ->
                        Text(letter, color = Color(0xFF8E8E93), fontSize = 14.sp, fontWeight = FontWeight.Normal)
                        items.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xFF1C1C1E))
                                    .clickable {
                                        editingItem = item
                                        editingText = item.text
                                    }
                                    .padding(horizontal = 18.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Normal)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${item.lang.label} • Used ${item.uses.coerceAtLeast(1)} times", color = Color(0xFFAEAEB2), fontSize = 14.5.sp, maxLines = 1)
                                }
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { controller.deleteSavedText(item.text, item.lang) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete saved text", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
            }
        }
    }

    if (showAddDialog) {
        Dialog(onDismissRequest = { showAddDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF242426))
                    .padding(horizontal = 26.dp, vertical = 24.dp),
            ) {
                Text("Add saved text", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = savedText,
                    onValueChange = { savedText = it },
                    label = { Text("Word") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("Cancel", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFF4A4A4C)))
                    TextButton(
                        enabled = savedText.isNotBlank(),
                        onClick = {
                            if (controller.addSavedText(savedText)) {
                                savedText = ""
                                showAddDialog = false
                            }
                        },
                    ) {
                        Text(
                            "Add",
                            color = if (savedText.isNotBlank()) Color.White else Color(0xFF8E8E93),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        Dialog(onDismissRequest = { editingItem = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF242426))
                    .padding(horizontal = 26.dp, vertical = 24.dp),
            ) {
                Text("Edit saved text", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    label = { Text("Word") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { editingItem = null }) {
                        Text("Cancel", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.width(1.dp).height(26.dp).background(Color(0xFF4A4A4C)))
                    TextButton(
                        enabled = editingText.isNotBlank(),
                        onClick = {
                            if (controller.updateSavedText(item.text, item.lang, editingText)) {
                                editingItem = null
                            }
                        },
                    ) {
                        Text(
                            "Save",
                            color = if (editingText.isNotBlank()) Color.White else Color(0xFF8E8E93),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnableKeyboardBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1C1C1E))
            .padding(16.dp),
    ) {
        Text("Enable Somali Keyboard", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Turn it on once in system settings, then switch to it from any text field.",
            color = Color(0xFFAEAEB2),
            fontSize = 12.5.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }) {
                Text("Keyboard Settings")
            }
            Button(onClick = {
                val imm = context.getSystemService(InputMethodManager::class.java)
                imm?.showInputMethodPicker()
            }) {
                Text("Switch Keyboard")
            }
        }
    }
}

@Composable
private fun FakeStatusBar(colors: KeyboardColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("9:41", color = colors.fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.SignalCellularAlt, contentDescription = null, tint = colors.fg, modifier = Modifier.size(14.dp))
            Icon(Icons.Filled.Wifi, contentDescription = null, tint = colors.fg, modifier = Modifier.size(14.dp))
            Icon(Icons.Filled.BatteryFull, contentDescription = null, tint = colors.fg, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AppHeader(state: KeyboardState, controller: KeyboardController, colors: KeyboardColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.accent),
            contentAlignment = Alignment.Center,
        ) {
            Text("SO", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Text("Kiiboodhka Soomaaliga", color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Somali keyboard · SH · DH · KH", color = colors.fg2, fontSize = 11.5.sp)
        }
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.app2)
                .clickable(onClick = controller::toggleTheme),
            contentAlignment = Alignment.Center,
        ) {
            val icon = if (state.resolvedTheme == ThemeMode.DARK) Icons.Filled.DarkMode else Icons.Filled.LightMode
            Icon(icon, contentDescription = "Toggle theme", tint = colors.fg, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun ModeTabs(state: KeyboardState, controller: KeyboardController, colors: KeyboardColors) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ModeTab(
            label = "Message",
            selected = state.resolvedEnterMode == EnterMode.ENTER,
            colors = colors,
            modifier = Modifier.weight(1f),
            onClick = { controller.setEnterModeOverride(EnterMode.ENTER) },
        )
        ModeTab(
            label = "Search",
            selected = state.resolvedEnterMode == EnterMode.SEARCH,
            colors = colors,
            modifier = Modifier.weight(1f),
            onClick = { controller.setEnterModeOverride(EnterMode.SEARCH) },
        )
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    colors: KeyboardColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(colors.app2)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) colors.accent else colors.fg,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TextAreaSection(
    state: KeyboardState,
    fieldState: androidx.compose.runtime.MutableState<TextFieldValue>,
    colors: KeyboardColors,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.app2)
                .padding(14.dp),
        ) {
            if (fieldState.value.text.isEmpty()) {
                Text("Ku qor halkan…", color = colors.fg2, fontSize = 16.sp)
            }
            // The on-screen keyboard below drives this field directly; disabling the platform
            // text-input connection here keeps the system IME from popping up and covering it.
            CompositionLocalProvider(LocalTextInputService provides null) {
                BasicTextField(
                    value = fieldState.value,
                    onValueChange = { fieldState.value = it },
                    textStyle = TextStyle(color = colors.fg, fontSize = 16.sp, lineHeight = 23.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, start = 2.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Haptics ${if (state.haptics) "on" else "off"}",
                color = colors.fg2,
                fontSize = 11.sp,
                modifier = Modifier.clickable { state.haptics = !state.haptics },
            )
            Text(
                "Sound ${if (state.sound) "on" else "off"}",
                color = colors.fg2,
                fontSize = 11.sp,
                modifier = Modifier.clickable { state.sound = !state.sound },
            )
            Spacer(Modifier.weight(1f))
            Text("${state.charCount} chars", color = colors.fg2, fontSize = 11.sp)
        }
    }
}
