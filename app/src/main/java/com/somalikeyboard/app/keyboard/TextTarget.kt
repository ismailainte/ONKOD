package com.somalikeyboard.app.keyboard

import android.icu.text.BreakIterator
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.MutableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File

/**
 * Abstracts over "the field currently being typed into" so [KeyboardController] can drive
 * either a real app's [android.view.inputmethod.InputConnection] (the actual IME) or a local
 * Compose text field (the in-app preview screen) with identical logic.
 */
interface TextTarget {
    val length: Int
    fun insert(text: String)
    fun insertImage(imagePath: String, mimeType: String)
    fun enter(mode: EnterMode)
    fun textBeforeCursor(maxChars: Int): String
    fun replaceBeforeCursor(deleteChars: Int, replacement: String)
    fun backspace(count: Int = 1)

    /** Whole current field contents, used by the "save current draft as a clip" feature. */
    fun currentText(): String
}

private const val SURROUNDING_TEXT_LIMIT = 4000
private const val BACKSPACE_LOOKBEHIND_LIMIT = 128

private fun previousGraphemeLength(text: CharSequence): Int {
    if (text.isEmpty()) return 0
    val value = text.toString()
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(value)
    val boundary = iterator.preceding(value.length)
    return if (boundary == BreakIterator.DONE) 1 else value.length - boundary
}

private fun previousGraphemeLength(text: CharSequence, count: Int): Int {
    if (text.isEmpty()) return 0
    val value = text.toString()
    var simpleBoundary = value.length
    var remaining = count.coerceAtLeast(1)
    var simpleText = true
    while (remaining > 0 && simpleBoundary > 0) {
        val codePoint = value.codePointBefore(simpleBoundary)
        val type = Character.getType(codePoint)
        val isSimple = Character.charCount(codePoint) == 1 &&
            codePoint != 0x200D &&
            type != Character.NON_SPACING_MARK.toInt() &&
            type != Character.COMBINING_SPACING_MARK.toInt() &&
            type != Character.ENCLOSING_MARK.toInt()
        if (!isSimple) {
            simpleText = false
            break
        }
        simpleBoundary--
        remaining--
    }
    if (simpleText) {
        return value.length - simpleBoundary
    }
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(value)
    var boundary = value.length
    repeat(count.coerceAtLeast(1)) {
        val previous = iterator.preceding(boundary)
        if (previous == BreakIterator.DONE) return value.length - boundary
        boundary = previous
    }
    return value.length - boundary
}

class InputConnectionTextTarget(private val service: InputMethodService) : TextTarget {
    override var length: Int = 0
        private set

    init {
        refreshCount()
    }

    fun refreshCount() {
        val ic = service.currentInputConnection
        if (ic == null) {
            length = 0
            return
        }
        val before = ic.getTextBeforeCursor(SURROUNDING_TEXT_LIMIT, 0)?.length ?: 0
        val after = ic.getTextAfterCursor(SURROUNDING_TEXT_LIMIT, 0)?.length ?: 0
        length = before + after
    }

    override fun insert(text: String) {
        val ic = service.currentInputConnection ?: return
        ic.commitText(text, 1)
        length += text.length
    }

    override fun insertImage(imagePath: String, mimeType: String) {
        val file = File(imagePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(service, "${service.packageName}.fileprovider", file)
        val content = InputContentInfoCompat(uri, android.content.ClipDescription("Onkod image", arrayOf(mimeType)), null)
        service.currentInputConnection?.commitContent(
            content.unwrap() as android.view.inputmethod.InputContentInfo,
            android.view.inputmethod.InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
            null,
        )
        refreshCount()
    }

    override fun enter(mode: EnterMode) {
        val ic = service.currentInputConnection ?: return
        val info = service.currentInputEditorInfo
        if (mode == EnterMode.ENTER && isMultilineText(info)) {
            ic.commitText("\n", 1)
            length++
            return
        }

        val editorAction = editorAction(info)
        val requestedAction = when {
            editorAction != EditorInfo.IME_ACTION_UNSPECIFIED && editorAction != EditorInfo.IME_ACTION_NONE -> editorAction
            mode == EnterMode.SEARCH -> EditorInfo.IME_ACTION_SEARCH
            else -> EditorInfo.IME_ACTION_UNSPECIFIED
        }

        if (requestedAction != EditorInfo.IME_ACTION_UNSPECIFIED &&
            requestedAction != EditorInfo.IME_ACTION_NONE &&
            ic.performEditorAction(requestedAction)
        ) {
            return
        }

        if (isMultilineText(info) && requestedAction == EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.commitText("\n", 1)
            length++
        } else {
            sendEnterKeyEvents(ic)
        }
    }

    override fun textBeforeCursor(maxChars: Int): String =
        service.currentInputConnection
            ?.getTextBeforeCursor(maxChars, 0)
            ?.toString()
            .orEmpty()

    override fun replaceBeforeCursor(deleteChars: Int, replacement: String) {
        val ic = service.currentInputConnection ?: return
        if (deleteChars > 0) {
            ic.deleteSurroundingText(deleteChars, 0)
        }
        ic.commitText(replacement, 1)
        length = (length - deleteChars.coerceAtLeast(0) + replacement.length).coerceAtLeast(0)
    }

    override fun backspace(count: Int) {
        val ic = service.currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            length = (length - selected.length).coerceAtLeast(0)
        } else {
            val before = ic.getTextBeforeCursor(BACKSPACE_LOOKBEHIND_LIMIT, 0)?.toString().orEmpty()
            val deleteLength = previousGraphemeLength(before, count)
            if (deleteLength > 0) {
                ic.deleteSurroundingText(deleteLength, 0)
                length = (length - deleteLength).coerceAtLeast(0)
            }
        }
    }

    override fun currentText(): String {
        val ic = service.currentInputConnection ?: return ""
        val before = ic.getTextBeforeCursor(SURROUNDING_TEXT_LIMIT, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(SURROUNDING_TEXT_LIMIT, 0)?.toString().orEmpty()
        return before + after
    }

    private fun editorAction(info: EditorInfo?): Int =
        (info?.imeOptions ?: EditorInfo.IME_ACTION_UNSPECIFIED) and EditorInfo.IME_MASK_ACTION

    private fun isMultilineText(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val isText = inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT
        val isMultiline = inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        return isText && isMultiline && !isPassword
    }

    private fun sendEnterKeyEvents(ic: InputConnection) {
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }
}

/** Backs the live keyboard preview embedded in [com.somalikeyboard.app.MainActivity]. */
class LocalTextTarget(private val fieldState: MutableState<TextFieldValue>) : TextTarget {
    override val length: Int
        get() = fieldState.value.text.length

    override fun insert(text: String) {
        val cur = fieldState.value
        val start = cur.selection.start.coerceIn(0, cur.text.length)
        val end = cur.selection.end.coerceIn(0, cur.text.length)
        val newText = cur.text.substring(0, start) + text + cur.text.substring(end)
        fieldState.value = TextFieldValue(newText, TextRange(start + text.length))
    }

    override fun insertImage(imagePath: String, mimeType: String) {
        insert("[image]")
    }

    override fun enter(mode: EnterMode) {
        if (mode == EnterMode.ENTER) insert("\n")
    }

    override fun textBeforeCursor(maxChars: Int): String {
        val cur = fieldState.value
        val start = cur.selection.start.coerceIn(0, cur.text.length)
        return cur.text.substring(0, start).takeLast(maxChars)
    }

    override fun replaceBeforeCursor(deleteChars: Int, replacement: String) {
        val cur = fieldState.value
        val start = cur.selection.start.coerceIn(0, cur.text.length)
        val end = cur.selection.end.coerceIn(0, cur.text.length)
        val deleteStart = (start - deleteChars).coerceAtLeast(0)
        val newText = cur.text.substring(0, deleteStart) + replacement + cur.text.substring(end)
        fieldState.value = TextFieldValue(newText, TextRange(deleteStart + replacement.length))
    }

    override fun backspace(count: Int) {
        val cur = fieldState.value
        val start = cur.selection.start.coerceIn(0, cur.text.length)
        val end = cur.selection.end.coerceIn(0, cur.text.length)
        if (start != end) {
            val newText = cur.text.removeRange(start, end)
            fieldState.value = TextFieldValue(newText, TextRange(start))
        } else if (start > 0) {
            val deleteLength = previousGraphemeLength(cur.text.substring(0, start), count)
            val deleteStart = (start - deleteLength).coerceAtLeast(0)
            val newText = cur.text.removeRange(deleteStart, start)
            fieldState.value = TextFieldValue(newText, TextRange(deleteStart))
        }
    }

    override fun currentText(): String = fieldState.value.text
}
