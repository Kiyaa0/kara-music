package com.kana.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.util.Size
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ThumbnailLoader(private val context: Context) {

    private val maxMemory = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSize = maxMemory / 8

    private val memoryCache = object : LruCache<String, Bitmap>(cacheSize) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    // Cache negatif untuk URI yang tidak memiliki cover art agar tidak memicu MediaMetadataRetriever berulang kali
    private val noThumbnailCache = object : LruCache<String, Boolean>(2048) {}

    fun getCachedThumbnail(uri: Uri?, sizeDp: Int = 160): Bitmap? {
        if (uri == null) return null
        return memoryCache.get("${uri}_$sizeDp")
            ?: memoryCache.get("${uri}_320")
            ?: memoryCache.get("${uri}_360")
            ?: memoryCache.get("${uri}_400")
            ?: memoryCache.get("${uri}_240")
            ?: memoryCache.get("${uri}_160")
            ?: memoryCache.get("${uri}_48")
    }

    fun isFailed(uri: Uri?, sizeDp: Int = 160): Boolean {
        if (uri == null) return true
        return noThumbnailCache.get("${uri}_$sizeDp") == true
    }

    fun putBitmap(uri: Uri?, bitmap: Bitmap, sizeDp: Int = 160) {
        if (uri == null) return
        val cacheKey = "${uri}_$sizeDp"
        memoryCache.put(cacheKey, bitmap)
        noThumbnailCache.remove(cacheKey)
    }

    fun clearCache() {
        memoryCache.evictAll()
        noThumbnailCache.evictAll()
    }

    suspend fun loadThumbnail(uri: Uri, sizeDp: Int = 160): Bitmap? {
        val cacheKey = "${uri}_$sizeDp"
        memoryCache.get(cacheKey)?.let { return it }
        if (noThumbnailCache.get(cacheKey) == true) return null

        return withContext(Dispatchers.IO) {
            memoryCache.get(cacheKey)?.let { return@withContext it }
            if (noThumbnailCache.get(cacheKey) == true) return@withContext null

            val density = context.resources.displayMetrics.density
            val sizePx = (sizeDp * density).toInt().coerceAtLeast(120)

            // 1. Coba load via File langsung jika scheme "file", atau ContentResolver loadThumbnail
            var bitmap: Bitmap? = if (uri.scheme == "file") {
                try {
                    val file = uri.path?.let { File(it) }
                    if (file != null && file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)
                    } else null
                } catch (_: Exception) { null }
            } else {
                try {
                    context.contentResolver.loadThumbnail(
                        uri,
                        Size(sizePx, sizePx),
                        null
                    )
                } catch (e: Exception) {
                    null
                }
            }

            // 2. Fallback: Ekstrak via openInputStream jika URI bertipe file/content gambar langsung
            if (bitmap == null && (uri.scheme == "content" || uri.scheme == "file")) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val rawBitmap = BitmapFactory.decodeStream(stream)
                        if (rawBitmap != null) {
                            bitmap = if (rawBitmap.width > sizePx * 2 || rawBitmap.height > sizePx * 2) {
                                Bitmap.createScaledBitmap(rawBitmap, sizePx, sizePx, true).also {
                                    if (it != rawBitmap) rawBitmap.recycle()
                                }
                            } else {
                                rawBitmap
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            // 3. Fallback: Ekstrak cover art langsung dari audio file (ID3/FLAC/MP4 tags)
            if (bitmap == null) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val pictureBytes = retriever.embeddedPicture
                    if (pictureBytes != null) {
                        val rawBitmap = BitmapFactory.decodeByteArray(pictureBytes, 0, pictureBytes.size)
                        if (rawBitmap != null) {
                            bitmap = if (rawBitmap.width > sizePx * 2 || rawBitmap.height > sizePx * 2) {
                                Bitmap.createScaledBitmap(rawBitmap, sizePx, sizePx, true).also {
                                    if (it != rawBitmap) rawBitmap.recycle()
                                }
                            } else {
                                rawBitmap
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore fallback error
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {}
                }
            }

            if (bitmap != null) {
                memoryCache.put(cacheKey, bitmap)
            } else {
                noThumbnailCache.put(cacheKey, true)
            }
            bitmap
        }
    }
}
