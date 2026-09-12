package com.somalikeyboard.app.ime

import android.Manifest
import android.content.ContentUris
import android.content.ClipboardManager
import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.SharedPreferences
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.provider.MediaStore
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import com.somalikeyboard.app.MainActivity
import com.somalikeyboard.app.keyboard.ClipItem
import androidx.compose.ui.platform.ComposeView
import com.somalikeyboard.app.keyboard.EnterMode
import com.somalikeyboard.app.keyboard.InputFieldKind
import com.somalikeyboard.app.keyboard.InputConnectionTextTarget
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardState
import com.somalikeyboard.app.keyboard.Page
import com.somalikeyboard.app.keyboard.ShiftState
import com.somalikeyboard.app.keyboard.audio.FeedbackPlayer
import com.somalikeyboard.app.keyboard.defaultLayoutForLanguage
import com.somalikeyboard.app.keyboard.layoutCycleForLanguage
import com.somalikeyboard.app.keyboard.ui.KeyboardScreen
import com.somalikeyboard.app.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import java.security.MessageDigest

/**
 * The real, system-wide Somali keyboard. Renders the same [KeyboardScreen] used by the
 * in-app preview, but backed by the focused app's [android.view.inputmethod.InputConnection]
 * instead of a local text field.
 */
class SomaliKeyboardService : LifecycleInputMethodService() {

    private val state = KeyboardState()
    private lateinit var settings: SettingsStore
    private lateinit var feedback: FeedbackPlayer
    private lateinit var target: InputConnectionTextTarget
    private lateinit var controller: KeyboardController
    private lateinit var clipboardManager: ClipboardManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        controller.syncSystemClipboard(recommendForSuggestion = true)
    }

    private val screenshotObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            importScreenshotsToClipboard()
        }
    }

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        syncSettings()
    }

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        feedback = FeedbackPlayer(this)
        target = InputConnectionTextTarget(this)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        controller = KeyboardController(
            state = state,
            target = target,
            feedback = feedback,
            scope = serviceScope,
            clipboardTextProvider = ::readClipboardText,
            clipboardImageProvider = ::readPrimaryClipboardImage,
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
            settingsOpener = ::openSettingsApp,
        )
        syncSettings()
        importScreenshotsToClipboard()
        controller.syncSystemClipboard()
        controller.normalizeAndSaveClips()
        settings.registerListener(prefsListener)
        clipboardManager.addPrimaryClipChangedListener(clipboardListener)
        contentResolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, screenshotObserver)
        applySystemDarkMode(resources.configuration)
    }

    override fun onCreateInputView(): View {
        val composeView = ComposeView(this)
        composeView.attachComposeOwners()
        composeView.setContent {
            KeyboardScreen(state = state, controller = controller)
        }
        return composeView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        state.page = Page.ABC
        state.shift = ShiftState.NONE
        state.toast = ""
        state.defaultEnterMode = enterModeFor(info)
        state.inputFieldKind = inputFieldKindFor(info, state.defaultEnterMode)
        state.webShortcutLabel = if (state.defaultEnterMode == EnterMode.SEARCH) ".com" else "www."
        target.refreshCount()
        controller.syncWebShortcutLabel()
        controller.syncAutoCapitaliseShift()
        importScreenshotsToClipboard()
        controller.syncSystemClipboard()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        target.refreshCount()
        controller.syncWebShortcutLabel()
        controller.refreshTypingSuggestions()
        controller.syncAutoCapitaliseShift()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applySystemDarkMode(newConfig)
    }

    override fun onDestroy() {
        settings.unregisterListener(prefsListener)
        clipboardManager.removePrimaryClipChangedListener(clipboardListener)
        contentResolver.unregisterContentObserver(screenshotObserver)
        feedback.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun openSettingsApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    private fun syncSettings() {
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
        state.saveScreenshotsToClipboard = settings.saveScreenshotsToClipboard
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
        state.typingHistory.clear()
        state.typingHistory.addAll(settings.typingHistory())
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
        controller.refreshTypingSuggestions()
    }

    private fun applySystemDarkMode(config: Configuration) {
        val nightMode = config.uiMode and Configuration.UI_MODE_NIGHT_MASK
        state.systemDark = nightMode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun readClipboardText(): String? {
        val clip = clipboardManager.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        if (clip.isOlderThanClipboardReset()) return null
        if (readPrimaryClipboardImage() != null) return null
        return clip.getItemAt(0)
            .coerceToText(this)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    private fun readPrimaryClipboardImage(): ClipItem? {
        val clip = clipboardManager.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        if (clip.isOlderThanClipboardReset()) return null
        return imageUrisFrom(clip)
            .firstNotNullOfOrNull { uri ->
                val mimeType = imageMimeType(uri, clip.description) ?: return@firstNotNullOfOrNull null
                val imageFile = cacheClipboardImage(uri, mimeType) ?: return@firstNotNullOfOrNull null
                ClipItem(
                        id = "img_${imageFile.nameWithoutExtension}",
                        text = "Image",
                        imagePath = imageFile.absolutePath,
                        mimeType = mimeType,
                    )
            }
    }

    private fun importScreenshotsToClipboard() {
        if (!settings.saveScreenshotsToClipboard) return
        readLatestScreenshotImage()?.let { clip ->
            controller.saveExternalClip(
                clip = clip,
                recommendForSuggestion = true,
                updateExistingTimestamp = false,
            )
        }
    }

    private fun readLatestScreenshotImage(): ClipItem? {
        if (!hasImageReadPermission()) return null
        val projection = mutableListOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection.add(MediaStore.Images.Media.RELATIVE_PATH)
        }
        val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        return runCatching {
            contentResolver.query(uri, projection.toTypedArray(), null, null, sortOrder)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)
                } else {
                    -1
                }
                while (cursor.moveToNext()) {
                    val displayName = cursor.getString(nameColumn).orEmpty()
                    val relativePath = if (pathColumn >= 0) cursor.getString(pathColumn).orEmpty() else ""
                    if (!isScreenshotImage(displayName, relativePath)) continue
                    val dateAddedMs = (cursor.getLong(dateColumn) * 1000).coerceAtLeast(1L)
                    val dateTakenMs = cursor.getLong(dateTakenColumn).coerceAtLeast(0L)
                    val screenshotTimestamp = maxOf(dateAddedMs, dateTakenMs).coerceAtLeast(1L)
                    if (screenshotTimestamp <= settings.clipboardResetAt) return@use null
                    val importedAt = maxOf(screenshotTimestamp, System.currentTimeMillis())
                    val mimeType = cursor.getString(mimeColumn)?.takeIf { it.startsWith("image/") } ?: "image/png"
                    val imageUri = ContentUris.withAppendedId(uri, cursor.getLong(idColumn))
                    val imageFile = cacheClipboardImage(imageUri, mimeType) ?: return@use null
                    return@use ClipItem(
                        id = "img_${imageFile.nameWithoutExtension}",
                        text = "Image",
                        createdAt = importedAt,
                        imagePath = imageFile.absolutePath,
                        mimeType = mimeType,
                    )
                }
                null
            }
        }.getOrNull()
    }

    private fun hasImageReadPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun isScreenshotImage(displayName: String, relativePath: String): Boolean {
        val haystack = "$relativePath/$displayName".lowercase()
        return haystack.contains("screenshot") || haystack.contains("screenshots")
    }

    private fun imageUrisFrom(clip: ClipData): Sequence<Uri> = sequence {
        for (i in 0 until clip.itemCount) {
            val item = clip.getItemAt(i)
            item.uri?.let { yield(it) }
            item.intent?.data?.let { yield(it) }
            item.intent?.clipData?.let { nested -> yieldAll(imageUrisFrom(nested)) }
            item.text
                ?.toString()
                ?.trim()
                ?.takeIf { it.startsWith("content://") || it.startsWith("file://") }
                ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                ?.let { yield(it) }
        }
    }.distinctBy { it.toString() }

    private fun imageMimeType(uri: Uri, description: ClipDescription): String? {
        val resolverType = runCatching { contentResolver.getType(uri) }.getOrNull()
        if (resolverType?.startsWith("image/") == true) return resolverType
        for (i in 0 until description.mimeTypeCount) {
            val type = description.getMimeType(i)
            if (type.startsWith("image/")) return type
        }
        return null
    }

    private fun ClipData.isOlderThanClipboardReset(): Boolean {
        val resetAt = settings.clipboardResetAt
        if (resetAt <= 0L || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val timestamp = description.timestamp
        return timestamp in 1 until resetAt
    }

    private fun cacheClipboardImage(uri: Uri, mimeType: String): File? {
        val bytes = runCatching {
            contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return null
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val ext = when (mimeType) {
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "png"
        }
        val dir = File(filesDir, "clipboard_images").apply { mkdirs() }
        val file = File(dir, "$hash.$ext")
        if (!file.exists()) file.writeBytes(bytes)
        return file
    }

    /** A real keyboard should show a search glyph when the focused field asked for one. */
    private fun enterModeFor(info: EditorInfo?): EnterMode {
        val action = (info?.imeOptions ?: EditorInfo.IME_ACTION_UNSPECIFIED) and EditorInfo.IME_MASK_ACTION
        return if (action == EditorInfo.IME_ACTION_SEARCH) EnterMode.SEARCH else EnterMode.ENTER
    }

    private fun inputFieldKindFor(info: EditorInfo?, enterMode: EnterMode): InputFieldKind {
        if (enterMode == EnterMode.SEARCH) return InputFieldKind.WEB
        val inputType = info?.inputType ?: return InputFieldKind.NORMAL
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (inputClass != InputType.TYPE_CLASS_TEXT) return InputFieldKind.NORMAL
        return when (variation) {
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> InputFieldKind.EMAIL
            InputType.TYPE_TEXT_VARIATION_URI,
            InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT -> InputFieldKind.WEB
            else -> InputFieldKind.NORMAL
        }
    }
}
