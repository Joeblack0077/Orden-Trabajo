package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream

data class FitRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

object SignatureUtils {
    fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    fun base64ToBitmap(base64Str: String?): Bitmap? {
        if (base64Str.isNullOrBlank()) return null
        return try {
            val decodedBytes = Base64.decode(base64Str, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Trims surrounding transparent margins so the full signature scales cleanly
     * inside its PDF box without wasting space on empty borders.
     */
    fun trimTransparentBorders(bitmap: Bitmap, paddingPx: Int = 4): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 1 || h <= 1) return bitmap

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val pixel = pixels[rowOffset + x]
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha > 10) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            return bitmap
        }

        val cropLeft = (minX - paddingPx).coerceAtLeast(0)
        val cropTop = (minY - paddingPx).coerceAtLeast(0)
        val cropRight = (maxX + paddingPx).coerceAtMost(w - 1)
        val cropBottom = (maxY + paddingPx).coerceAtMost(h - 1)
        val cropW = (cropRight - cropLeft + 1).coerceAtLeast(1)
        val cropH = (cropBottom - cropTop + 1).coerceAtLeast(1)

        if (cropLeft == 0 && cropTop == 0 && cropW == w && cropH == h) {
            return bitmap
        }

        return Bitmap.createBitmap(bitmap, cropLeft, cropTop, cropW, cropH)
    }

    /**
     * Calculates a centered, aspect-ratio-preserving destination rectangle
     * strictly inside the given signature box bounds.
     */
    fun calculateFitRect(
        contentWidth: Float,
        contentHeight: Float,
        boxLeft: Float,
        boxTop: Float,
        boxWidth: Float,
        boxHeight: Float,
        paddingX: Float = 6f,
        paddingY: Float = 2f
    ): FitRect {
        val safeContentW = contentWidth.coerceAtLeast(1f)
        val safeContentH = contentHeight.coerceAtLeast(1f)
        val availW = (boxWidth - paddingX * 2f).coerceAtLeast(1f)
        val availH = (boxHeight - paddingY * 2f).coerceAtLeast(1f)

        val scale = minOf(availW / safeContentW, availH / safeContentH, 2.0f)
        val drawW = (safeContentW * scale).coerceAtMost(availW)
        val drawH = (safeContentH * scale).coerceAtMost(availH)

        val left = boxLeft + (boxWidth - drawW) / 2f
        val top = boxTop + (boxHeight - drawH) / 2f
        return FitRect(
            left = left,
            top = top,
            right = left + drawW,
            bottom = top + drawH
        )
    }
}
