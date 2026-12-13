package com.somalikeyboard.app.keyboard

import android.content.Context
import android.net.Uri
import java.io.File
import java.security.MessageDigest

fun cachePickedImageClip(context: Context, uri: Uri): ClipItem? {
    val mimeType = runCatching { context.contentResolver.getType(uri) }
        .getOrNull()
        ?.takeIf { it.startsWith("image/") }
        ?: return null
    val bytes = runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull() ?: return null
    val hash = MessageDigest.getInstance("SHA-256")
        .digest(bytes)
        .joinToString("") { "%02x".format(it) }
    val extension = when (mimeType) {
        "image/jpeg" -> "jpg"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        else -> "png"
    }
    val directory = File(context.filesDir, "clipboard_images").apply { mkdirs() }
    val imageFile = File(directory, "$hash.$extension")
    if (!imageFile.exists()) imageFile.writeBytes(bytes)
    return ClipItem(
        id = "img_$hash",
        text = "Image",
        createdAt = System.currentTimeMillis(),
        imagePath = imageFile.absolutePath,
        mimeType = mimeType,
    )
}
