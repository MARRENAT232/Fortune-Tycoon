package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Безопасное сохранение и загрузка пользовательского аватара из Photo Picker
 * без разрешений на хранилище: копирует, центрирует и сжимает изображение в filesDir,
 * а также кодирует/декодирует JPEG в Base64 для облачного сохранения.
 */
object AvatarStorage {
    private const val AVATAR_DIR = "avatars"
    private const val TARGET_SIZE_PX = 384
    private const val CLOUD_MAX_BASE64_CHARS = 240_000

    suspend fun saveAvatarFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@withContext null

            var sampleSize = 1
            while ((srcW / sampleSize) > TARGET_SIZE_PX * 2 && (srcH / sampleSize) > TARGET_SIZE_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val side = min(decoded.width, decoded.height)
            val offsetX = ((decoded.width - side) / 2).coerceAtLeast(0)
            val offsetY = ((decoded.height - side) / 2).coerceAtLeast(0)
            val square = Bitmap.createBitmap(decoded, offsetX, offsetY, side, side)
            if (square !== decoded) {
                decoded.recycle()
            }

            val finalBitmap = if (side != TARGET_SIZE_PX) {
                Bitmap.createScaledBitmap(square, TARGET_SIZE_PX, TARGET_SIZE_PX, true).also {
                    if (it !== square) square.recycle()
                }
            } else {
                square
            }

            val dir = File(context.filesDir, AVATAR_DIR)
            if (!dir.exists()) dir.mkdirs()
            dir.listFiles()?.forEach { old -> old.delete() }

            val outFile = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            finalBitmap.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun encodeAvatarToBase64(
        avatarPath: String?,
        maxSizePx: Int = 256,
        quality: Int = 72
    ): String? = withContext(Dispatchers.IO) {
        if (avatarPath.isNullOrBlank()) return@withContext null
        try {
            val file = File(avatarPath)
            if (!file.exists() || !file.canRead()) return@withContext null
            val rawBitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext null
            val scaled = if (rawBitmap.width > maxSizePx || rawBitmap.height > maxSizePx) {
                Bitmap.createScaledBitmap(rawBitmap, maxSizePx, maxSizePx, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            var currentQuality = quality
            var encoded = compressBitmapToBase64(scaled, currentQuality)
            while (encoded.length > CLOUD_MAX_BASE64_CHARS && currentQuality > 30) {
                currentQuality -= 14
                encoded = compressBitmapToBase64(scaled, currentQuality)
            }
            scaled.recycle()
            encoded.takeIf { it.isNotBlank() && it.length <= CLOUD_MAX_BASE64_CHARS }
        } catch (_: Exception) {
            null
        }
    }

    private fun compressBitmapToBase64(bitmap: Bitmap, quality: Int): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(20, 95), baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun saveAvatarFromBase64(context: Context, base64: String?): String? = withContext(Dispatchers.IO) {
        if (base64.isNullOrBlank()) return@withContext null
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            val dir = File(context.filesDir, AVATAR_DIR)
            if (!dir.exists()) dir.mkdirs()
            dir.listFiles()?.forEach { old -> old.delete() }

            val outFile = File(dir, "avatar_cloud_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            decoded.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun getCachedBitmap(avatarPath: String?): ImageBitmap? {
        if (avatarPath.isNullOrBlank()) return null
        return bitmapCache.get(avatarPath)
    }

    suspend fun preloadAvatarBitmap(avatarPath: String?): ImageBitmap? {
        if (avatarPath.isNullOrBlank()) return null
        bitmapCache.get(avatarPath)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val file = File(avatarPath)
                if (file.exists() && file.canRead()) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also { img ->
                        bitmapCache.put(avatarPath, img)
                    }
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    fun clearSavedAvatars(context: Context) {
        try {
            bitmapCache.evictAll()
            val dir = File(context.filesDir, AVATAR_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        } catch (_: Exception) {
        }
    }

    private val bitmapCache = android.util.LruCache<String, ImageBitmap>(6)
}

@Composable
fun rememberSavedAvatarBitmap(avatarPath: String?): ImageBitmap? {
    val cached = androidx.compose.runtime.remember(avatarPath) {
        AvatarStorage.getCachedBitmap(avatarPath)
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = avatarPath) {
        value = if (avatarPath.isNullOrBlank()) {
            null
        } else {
            AvatarStorage.preloadAvatarBitmap(avatarPath)
        }
    }
    return bitmap
}
