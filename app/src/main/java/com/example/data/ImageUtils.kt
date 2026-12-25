package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Compresses real photos from Camera (`TakePicturePreview`) or zero-permission Photo Picker
 * (`PickVisualMedia`) into compact JPEG Base64 strings safe for Firestore documents.
 */
object ImageUtils {

    fun bitmapToCompactBase64(bitmap: Bitmap, maxDimPx: Int = 320, quality: Int = 58): String {
        val scaled = scaleDown(bitmap, maxDimPx)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(30, 85), out)
        val bytes = out.toByteArray()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun uriToCompactBase64(context: Context, uri: Uri, maxDimPx: Int = 320, quality: Int = 58): String? =
        runCatching {
            val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
            stream.use { input ->
                val raw = BitmapFactory.decodeStream(input) ?: return@use null
                bitmapToCompactBase64(raw, maxDimPx = maxDimPx, quality = quality)
            }
        }.getOrNull()

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun scaleDown(bitmap: Bitmap, maxDimPx: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = max(w, h)
        if (largest <= maxDimPx || largest <= 0) return bitmap
        val ratio = maxDimPx.toFloat() / largest.toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
