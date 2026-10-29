package com.kana.util

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import androidx.core.graphics.ColorUtils as AndroidColorUtils
import kotlin.math.pow

object ColorUtils {

    val SCRIM_CANDIDATES = floatArrayOf(0.30f, 0.35f, 0.40f, 0.45f, 0.50f, 0.55f, 0.60f, 0.65f)

    /**
     * Menghitung relative luminance per spesifikasi WCAG 2.1.
     */
    fun calculateLuminance(r: Int, g: Int, b: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun calculateContrastRatio(l1: Double, l2: Double): Double {
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Logika inti ensureContrast dari array luminansi terurut atau acak (DESIGN.md §5.3).
     */
    fun ensureContrastFromLuminances(luminances: DoubleArray): Float {
        if (luminances.isEmpty()) return 0.30f

        val sorted = luminances.clone().apply { sort() }
        val p90Index = (sorted.size * 0.90).toInt().coerceIn(0, sorted.lastIndex)
        val p90Luminance = sorted[p90Index]

        for (s in SCRIM_CANDIDATES) {
            val bgLuminance = p90Luminance * (1.0 - s)
            val textLuminance = 0.70 * 1.0 + 0.30 * bgLuminance
            val contrast = calculateContrastRatio(textLuminance, bgLuminance)
            if (contrast >= 4.5) {
                return s
            }
        }

        return 0.65f
    }

    /**
     * DESIGN.md §5.3:
     * Cari s terkecil dari {0.30, 0.35, 0.40, 0.45, 0.50, 0.55, 0.60, 0.65}
     * sehingga rasio kontras WCAG antara teks sekunder (putih 70%) dan latar terburuk >= 4.5:1.
     * Bila tidak ada nilai yang memenuhi, pakai 0.65.
     */
    fun ensureContrast(bitmap: Bitmap?): Float {
        if (bitmap == null || bitmap.isRecycled || bitmap.width == 0 || bitmap.height == 0) {
            return 0.30f
        }

        return try {
            val nonHardwareBitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                bitmap.config == Bitmap.Config.HARDWARE
            ) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            } ?: bitmap

            val scaled = Bitmap.createScaledBitmap(nonHardwareBitmap, 32, 32, true)
            val pixels = IntArray(32 * 32)
            scaled.getPixels(pixels, 0, 32, 0, 0, 32, 32)
            if (scaled != nonHardwareBitmap && scaled != bitmap) {
                scaled.recycle()
            }
            if (nonHardwareBitmap != bitmap) {
                nonHardwareBitmap.recycle()
            }

            val luminances = DoubleArray(pixels.size)
            for (i in pixels.indices) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                luminances[i] = calculateLuminance(r, g, b)
            }

            ensureContrastFromLuminances(luminances)
        } catch (_: Exception) {
            0.30f
        }
    }

    /**
     * DESIGN.md §5.4:
     * accent = swatch vibrant / lightVibrant / darkVibrant / dominant dari Palette.
     * Disesuaikan luminansi dan saturasinya dengan tema gelap/terang agar selalu memiliki
     * kontras yang optimal (tidak pernah putih solid atau warna pucat tak terbaca).
     */
    fun extractAccentColor(
        bitmap: Bitmap?,
        isLight: Boolean = false,
        defaultColor: Color = if (isLight) Color(0xFF2B5BBD) else Color(0xFF8AB4FF)
    ): Color {
        if (bitmap == null || bitmap.isRecycled) return defaultColor

        return try {
            val nonHardwareBitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                bitmap.config == Bitmap.Config.HARDWARE
            ) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            } ?: bitmap

            val palette = Palette.from(nonHardwareBitmap).generate()
            if (nonHardwareBitmap != bitmap) {
                nonHardwareBitmap.recycle()
            }

            val swatch = if (isLight) {
                palette.darkVibrantSwatch
                    ?: palette.vibrantSwatch
                    ?: palette.darkMutedSwatch
                    ?: palette.dominantSwatch
                    ?: palette.mutedSwatch
            } else {
                palette.vibrantSwatch
                    ?: palette.lightVibrantSwatch
                    ?: palette.dominantSwatch
                    ?: palette.mutedSwatch
            }

            if (swatch != null) {
                val hsl = FloatArray(3)
                AndroidColorUtils.colorToHSL(swatch.rgb, hsl)

                if (isLight) {
                    // Tema Terang: Pastikan kontras tinggi terhadap latar terang (~0.95 lum)
                    // Lightness disesuaikan ke rentang 0.28..0.40 dan saturasi dipastikan kaya
                    hsl[1] = hsl[1].coerceAtLeast(0.60f)
                    hsl[2] = hsl[2].coerceIn(0.28f, 0.40f)
                } else {
                    // Tema Gelap: Pastikan kontras tinggi terhadap latar gelap (~0.05 lum)
                    // Lightness disesuaikan ke rentang 0.55..0.72 dan saturasi dipastikan hidup
                    hsl[1] = hsl[1].coerceAtLeast(0.50f)
                    hsl[2] = hsl[2].coerceIn(0.55f, 0.72f)
                }

                val adjustedRgb = AndroidColorUtils.HSLToColor(hsl)
                Color(adjustedRgb)
            } else {
                defaultColor
            }
        } catch (_: Exception) {
            defaultColor
        }
    }

    fun extractAccentColor(
        bitmap: Bitmap?,
        defaultColor: Color
    ): Color = extractAccentColor(bitmap, isLight = false, defaultColor = defaultColor)
}
