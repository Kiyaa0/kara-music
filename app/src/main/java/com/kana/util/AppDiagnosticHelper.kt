package com.kana.util

import android.content.Context
import android.os.Build
import com.kana.library.ThumbnailLoader
import com.kana.lyrics.LyricsRepository
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppDiagnosticHelper {

    fun getFolderSize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        var size = 0L
        if (file.isDirectory) {
            file.listFiles()?.forEach { child ->
                size += getFolderSize(child)
            }
        } else {
            size = file.length()
        }
        return size
    }

    fun getAppCacheSizeBytes(context: Context): Long {
        var total = getFolderSize(context.cacheDir)
        context.externalCacheDir?.let {
            total += getFolderSize(it)
        }
        return total
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun clearAppCache(
        context: Context,
        thumbnailLoader: ThumbnailLoader? = null,
        lyricsRepo: LyricsRepository? = null
    ): Long {
        val initialSize = getAppCacheSizeBytes(context)

        // Bersihkan memori cache in-memory
        thumbnailLoader?.clearCache()
        lyricsRepo?.clearDiskCache()

        // Hapus file di cacheDir
        try {
            context.cacheDir?.listFiles()?.forEach { file ->
                deleteRecursively(file)
            }
        } catch (_: Exception) {}

        // Hapus file di externalCacheDir jika ada
        try {
            context.externalCacheDir?.listFiles()?.forEach { file ->
                deleteRecursively(file)
            }
        } catch (_: Exception) {}

        return initialSize
    }

    private fun deleteRecursively(file: File): Boolean {
        if (file.isDirectory) {
            file.listFiles()?.forEach { child ->
                deleteRecursively(child)
            }
        }
        return try {
            file.delete()
        } catch (_: Exception) {
            false
        }
    }

    fun collectLogReport(context: Context): String {
        val sb = StringBuilder()
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        sb.appendLine("==========================================")
        sb.appendLine("        KANA MUSIC - BUG & SYSTEM LOG     ")
        sb.appendLine("==========================================")
        sb.appendLine("Waktu Laporan : $timestamp")
        sb.appendLine("Paket Aplikasi: ${context.packageName}")
        sb.appendLine("Versi Aplikasi: 1.0")
        sb.appendLine("Perangkat     : ${Build.MANUFACTURER} ${Build.MODEL} (${Build.PRODUCT})")
        sb.appendLine("Versi Android : Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        sb.appendLine("Arsitektur ABI: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        val maxMemMb = Runtime.getRuntime().maxMemory() / (1024 * 1024)
        val totalMemMb = Runtime.getRuntime().totalMemory() / (1024 * 1024)
        val freeMemMb = Runtime.getRuntime().freeMemory() / (1024 * 1024)
        sb.appendLine("Alokasi Memori: Max ${maxMemMb}MB | Total ${totalMemMb}MB | Free ${freeMemMb}MB")
        sb.appendLine()
        sb.appendLine("---------------- LOGCAT TERAKHIR ----------------")

        try {
            val process = Runtime.getRuntime().exec("logcat -d -v time -t 250")
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            var line: String?
            var count = 0
            while (reader.readLine().also { line = it } != null) {
                sb.appendLine(line)
                count++
            }
            reader.close()
            process.destroy()
            if (count == 0) {
                sb.appendLine("(Buffer logcat sistem kosong atau tidak tersedia)")
            }
        } catch (e: Exception) {
            sb.appendLine("Gagal membaca buffer logcat: ${e.message}")
        }

        sb.appendLine("================ AKHIR LOG ================")
        return sb.toString()
    }
}
