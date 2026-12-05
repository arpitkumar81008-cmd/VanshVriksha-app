package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Zero-permission portrait processing for Android Photo Picker URIs.
 * Center-crops and compresses into a <= 60 KB JPEG base64 data URI matching firestore.rules.
 */
object PortraitUtils {
    private const val MAX_PHOTO_BASE64_LENGTH = 62_000
    private val bitmapCache = LruCache<Int, ImageBitmap>(64)

    suspend fun compressUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return@withContext null

            var sampleSize = 1
            while (rawW / sampleSize > 512 && rawH / sampleSize > 512) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@withContext null

            val side = min(decoded.width, decoded.height)
            val offsetX = (decoded.width - side) / 2
            val offsetY = (decoded.height - side) / 2
            val cropped = Bitmap.createBitmap(decoded, offsetX, offsetY, side, side)
            val scaled = Bitmap.createScaledBitmap(cropped, 240, 240, true)

            if (cropped !== decoded) decoded.recycle()
            if (scaled !== cropped) cropped.recycle()

            var quality = 78
            var result: String? = null
            while (quality >= 38) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val encoded = "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= MAX_PHOTO_BASE64_LENGTH) {
                    result = encoded
                    break
                }
                quality -= 10
            }
            scaled.recycle()
            result
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToImageBitmap(dataUrl: String): ImageBitmap? {
        if (dataUrl.isBlank()) return null
        val key = dataUrl.hashCode()
        bitmapCache.get(key)?.let { return it }
        return try {
            val pureBase64 = if (dataUrl.contains(",")) {
                dataUrl.substringAfter(",")
            } else {
                dataUrl
            }
            val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            if (bmp != null) {
                bitmapCache.put(key, bmp)
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }
}
