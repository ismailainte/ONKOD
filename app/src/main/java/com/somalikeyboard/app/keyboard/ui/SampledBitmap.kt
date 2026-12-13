package com.somalikeyboard.app.keyboard.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory

internal fun decodeSampledBitmap(
    path: String,
    requiredWidth: Int,
    requiredHeight: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateSampleSize(
            width = bounds.outWidth,
            height = bounds.outHeight,
            requiredWidth = requiredWidth,
            requiredHeight = requiredHeight,
        )
    }
    return BitmapFactory.decodeFile(path, options)
}

private fun calculateSampleSize(
    width: Int,
    height: Int,
    requiredWidth: Int,
    requiredHeight: Int,
): Int {
    var sampleSize = 1
    val halfWidth = width / 2
    val halfHeight = height / 2
    while (
        halfWidth / sampleSize >= requiredWidth &&
        halfHeight / sampleSize >= requiredHeight
    ) {
        sampleSize *= 2
    }
    return sampleSize
}
