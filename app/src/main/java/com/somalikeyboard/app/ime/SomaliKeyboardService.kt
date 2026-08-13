package com.somalikeyboard.app.ime

import android.content.ClipboardManager
import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.net.Uri
import android.view.View
import android.view.inputmethod.EditorInfo
import com.somalikeyboard.app.keyboard.ClipItem
import androidx.compose.ui.platform.ComposeView
import com.somalikeyboard.app.keyboard.EnterMode
import com.somalikeyboard.app.keyboard.InputConnectionTextTarget
import com.somalikeyboard.app.keyboard.KeyboardController
import com.somalikeyboard.app.keyboard.KeyboardState
import com.somalikeyboard.app.keyboard.Page
import com.somalikeyboard.app.keyboard.ShiftState
import com.somalikeyboard.app.keyboard.audio.FeedbackPlayer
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
        controller.syncSystemClipboard(recommendForSuggestion = false)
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
            clipboardImageProvider = ::readClipboardImage,
            emojiVariantSaver = settings::setEmojiVariant,
            recentEmojiSaver = settings::setRecentEmojis,
            clipboardSaver = settings::mergeAndSetClips,
            usedRecommendationSaver = settings::setUsedRecommendationClipIds,
            textShortcutsSaver = settings::setTextShortcuts,
        )
        syncSettings()
        controller.syncSystemClipboard()
        controller.normalizeAndSaveClips()
        settings.registerListener(prefsListener)
        clipboardManager.addPrimaryClipChangedListener(clipboardListener)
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
        target.refreshCount()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applySystemDarkMode(newConfig)
    }

    override fun onDestroy() {
        settings.unregisterListener(prefsListener)
        clipboardManager.removePrimaryClipChangedListener(clipboardListener)
        feedback.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun syncSettings() {
        state.haptics = settings.haptics
        state.sound = settings.sound
        state.preferredEmojiVariants.clear()
        state.preferredEmojiVariants.putAll(settings.emojiVariants())
        state.recentEmojis.clear()
        state.recentEmojis.addAll(settings.recentEmojis())
        state.textShortcuts.clear()
        state.textShortcuts.addAll(settings.textShortcuts())
        state.usedRecommendationClipIds.clear()
        state.usedRecommendationClipIds.addAll(settings.usedRecommendationClipIds())
        state.clips.clear()
        state.clips.addAll(settings.clips())
    }

    private fun applySystemDarkMode(config: Configuration) {
        val nightMode = config.uiMode and Configuration.UI_MODE_NIGHT_MASK
        state.systemDark = nightMode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun readClipboardText(): String? {
        val clip = clipboardManager.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        if (readClipboardImage() != null) return null
        return clip.getItemAt(0)
            .coerceToText(this)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    private fun readClipboardImage(): ClipItem? {
        val clip = clipboardManager.primaryClip ?: return null
        if (clip.itemCount == 0) return null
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
}
