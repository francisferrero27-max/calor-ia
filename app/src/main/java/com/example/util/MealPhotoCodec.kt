package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Encodes captured meal photos into compact, crisp JPEG Base64 thumbnails suitable for
 * Firestore persistence, and decodes them with an in-memory LRU cache for smooth 60fps lists.
 */
object MealPhotoCodec {
    private const val MAX_BASE64_LENGTH = 110_000
    private val decodeCache = LruCache<String, Bitmap>(36)

    fun encodeThumbnailBase64(source: Bitmap): String {
        return try {
            val square = centerCropSquare(source)
            var current = scaleBitmap(square, maxSize = 280)
            var encoded = compressToBase64(current, quality = 74)
            if (encoded.length > MAX_BASE64_LENGTH) {
                encoded = compressToBase64(current, quality = 56)
            }
            if (encoded.length > MAX_BASE64_LENGTH) {
                current = scaleBitmap(square, maxSize = 200)
                encoded = compressToBase64(current, quality = 52)
            }
            if (encoded.length <= 120_000) encoded else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun decodeThumbnail(cacheKey: String, base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = if (cacheKey.isNotBlank()) "$cacheKey:${base64.length}" else base64.hashCode().toString()
        decodeCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bitmap != null) {
                decodeCache.put(key, bitmap)
            }
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun centerCropSquare(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return source
        val size = min(w, h)
        val x = (w - size) / 2
        val y = (h - size) / 2
        return Bitmap.createBitmap(source, x, y, size, size)
    }

    private fun scaleBitmap(source: Bitmap, maxSize: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxSize && h <= maxSize) return source
        val ratio = maxSize.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun compressToBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
