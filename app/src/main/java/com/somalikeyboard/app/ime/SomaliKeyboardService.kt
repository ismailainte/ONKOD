package com.somalikeyboard.app.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.view.View
import android.view.inputmethod.EditorInfo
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
        controller.syncSystemClipboard()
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
            emojiVariantSaver = settings::setEmojiVariant,
            recentEmojiSaver = settings::setRecentEmojis,
            clipboardSaver = settings::mergeAndSetClips,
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
        return clip.getItemAt(0)
            .coerceToText(this)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    /** A real keyboard should show a search glyph when the focused field asked for one. */
    private fun enterModeFor(info: EditorInfo?): EnterMode {
        val action = (info?.imeOptions ?: EditorInfo.IME_ACTION_UNSPECIFIED) and EditorInfo.IME_MASK_ACTION
        return if (action == EditorInfo.IME_ACTION_SEARCH) EnterMode.SEARCH else EnterMode.ENTER
    }
}
