package com.kana.playback

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.kana.library.ThumbnailLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Custom [BitmapLoader] untuk Media3 MediaSession & MediaNotificationProvider.
 * Memuat cover art lagu secara asinkron dari MediaStore atau embedded tag audio (ID3/FLAC/MP4)
 * menggunakan [ThumbnailLoader] agar cover art lagu tampil di notifikasi sistem dan lockscreen.
 */
@UnstableApi
class KanaBitmapLoader(
    private val thumbnailLoader: ThumbnailLoader
) : BitmapLoader {

    private val loaderScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun supportsMimeType(mimeType: String): Boolean = true

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
        return if (bitmap != null) {
            Futures.immediateFuture(bitmap)
        } else {
            Futures.immediateFailedFuture(IllegalArgumentException("Gagal mendecode data gambar bitmap"))
        }
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        // 1. Coba ambil dari memory cache terlebih dahulu jika sudah pernah dimuat
        val cached = thumbnailLoader.getCachedThumbnail(uri, sizeDp = 320)
        if (cached != null) {
            return Futures.immediateFuture(cached)
        }

        // 2. Muat asinkron melalui ThumbnailLoader (MediaStore / embedded picture / stream)
        val settableFuture = SettableFuture.create<Bitmap>()
        loaderScope.launch {
            try {
                val bitmap = thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
                if (bitmap != null) {
                    settableFuture.set(bitmap)
                } else {
                    settableFuture.setException(IllegalArgumentException("Cover art tidak ditemukan untuk $uri"))
                }
            } catch (e: Throwable) {
                settableFuture.setException(e)
            }
        }
        return settableFuture
    }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        if (metadata.artworkData != null) {
            return decodeBitmap(metadata.artworkData!!)
        }
        val uri = metadata.artworkUri
        if (uri != null) {
            return loadBitmap(uri)
        }
        return null
    }
}
