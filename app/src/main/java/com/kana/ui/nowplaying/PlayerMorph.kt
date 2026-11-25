package com.kana.ui.nowplaying

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Cara kerja:
 *  - MiniPlayer melapor posisi cover/judul/artisnya (Modifier.morphMini)  -> posisi TUJUAN (tetap)
 *  - NowPlayingScreen melapor posisi cover/judul/artisnya saat diam (Modifier.morphFull) -> posisi ASAL
 *  - Saat sheet digeser turun, tiap elemen di-transform (geser + kecilkan) dari ASAL ke TUJUAN.
 *
 * Satu instance harus DISHARE antara MiniPlayer dan NowPlayingScreen
 * (bikin di parent yang sama: val anchors = remember { PlayerMorphAnchors() }).
 */
enum class MorphPart { Cover, Title, Artist }

@Stable
class PlayerMorphAnchors {
    // Posisi di mini player (tujuan)
    var miniCover by mutableStateOf<Rect?>(null)
    var miniTitle by mutableStateOf<Rect?>(null)
    var miniArtist by mutableStateOf<Rect?>(null)

    // Posisi di Now Playing saat sheet diam (asal)
    var fullCover by mutableStateOf<Rect?>(null)
    var fullTitle by mutableStateOf<Rect?>(null)
    var fullArtist by mutableStateOf<Rect?>(null)

    /** true selama Now Playing terbuka; mini player menyembunyikan cover/judul/artisnya. */
    var sheetOpen by mutableStateOf(false)

    /** Provider progress morph aktif (0f..1f) untuk crossfade hand-off tanpa jeda */
    var progressProvider: (() -> Float)? by mutableStateOf(null)

    /** Sudut rotasi piringan hitam bersama (0..360f), berjalan saat isPlaying = true */
    var vinylRotationDegrees by mutableFloatStateOf(0f)

    /** Morph baru aktif kalau posisi cover (asal & tujuan) sudah diketahui. */
    val isReady: Boolean get() = miniCover != null && fullCover != null

    /** Jarak geser sheet (px) sampai cover persis di posisi mini player. */
    fun travelDistancePx(): Float {
        val m = miniCover ?: return 1f
        val f = fullCover ?: return 1f
        return (m.top - f.top).coerceAtLeast(1f)
    }

    fun mini(part: MorphPart): Rect? = when (part) {
        MorphPart.Cover -> miniCover
        MorphPart.Title -> miniTitle
        MorphPart.Artist -> miniArtist
    }

    fun full(part: MorphPart): Rect? = when (part) {
        MorphPart.Cover -> fullCover
        MorphPart.Title -> fullTitle
        MorphPart.Artist -> fullArtist
    }

    internal fun setMini(part: MorphPart, rect: Rect?) {
        when (part) {
            MorphPart.Cover -> miniCover = rect
            MorphPart.Title -> miniTitle = rect
            MorphPart.Artist -> miniArtist = rect
        }
    }

    internal fun setFull(part: MorphPart, rect: Rect?) {
        when (part) {
            MorphPart.Cover -> fullCover = rect
            MorphPart.Title -> fullTitle = rect
            MorphPart.Artist -> fullArtist = rect
        }
    }
}

/**
 * Tempel di cover / judul / artis milik MINI PLAYER (taruh paling akhir di chain modifier).
 * Melapor posisinya, dan menghilang selama Now Playing terbuka (yang tampil elemen "terbang"-nya).
 */
fun Modifier.morphMini(anchors: PlayerMorphAnchors?, part: MorphPart): Modifier =
    if (anchors == null) this else composed {
        DisposableEffect(anchors, part) {
            onDispose { anchors.setMini(part, null) } // mini player hilang -> jangan morph ke posisi basi
        }
        Modifier
            .onGloballyPositioned { anchors.setMini(part, it.boundsInRoot()) }
            .graphicsLayer {
                alpha = if (!anchors.sheetOpen) {
                    1f
                } else {
                    val t = anchors.progressProvider?.invoke() ?: 0f
                    if (t > 0.88f) ((t - 0.88f) / 0.12f).coerceIn(0f, 1f) else 0f
                }
            }
    }

/**
 * Tempel di cover / judul / artis milik NOW PLAYING.
 *
 * @param active       true kalau morph sedang dipakai (anchors.isReady && bukan mode full-bleed)
 * @param sheetOffsetY () -> translasi Y sheet saat ini (px), yaitu offsetY.value
 * @param progress     () -> 0f (penuh) .. 1f (sudah jadi mini)
 */
fun Modifier.morphFull(
    anchors: PlayerMorphAnchors,
    part: MorphPart,
    active: Boolean,
    sheetOffsetY: () -> Float,
    progress: () -> Float,
): Modifier = this
    .onGloballyPositioned { coords ->
        // Catat posisi "diam" saja. Kalau sheet lagi digeser, posisinya ikut bergeser -> jangan dicatat.
        if (sheetOffsetY() == 0f) anchors.setFull(part, coords.boundsInRoot())
    }
    .graphicsLayer {
        val t = if (active) progress() else 0f
        val full = anchors.full(part)
        val mini = anchors.mini(part)
        transformOrigin = TransformOrigin(0f, 0f) // pojok kiri-atas

        if (t > 0f && full != null && mini != null && full.width > 0f && full.height > 0f) {
            // Cover diskala dari lebarnya, teks diskala dari perbandingan tinggi/font
            val targetScale = if (part == MorphPart.Cover) {
                mini.width / full.width
            } else {
                (mini.height / full.height).coerceIn(0.48f, 0.72f)
            }
            val s = 1f + (targetScale - 1f) * t
            scaleX = s
            scaleY = s

            // Sheet sendiri sudah turun sejauh offsetY, jadi dikurangi supaya posisi akhir
            // di layar = lerp(asal, tujuan, t) persis.
            translationX = (mini.left - full.left) * t
            translationY = (mini.top - full.top) * t - sheetOffsetY().coerceAtLeast(0f)

            // Buang kartu prev/next yang nongol di samping cover saat mengecil
            clip = part == MorphPart.Cover && t > 0.02f
            // Hand-off mulus saat menyentuh mini player (sinkron dengan morphMini fade-in di 0.88..1.0)
            alpha = if (t > 0.88f) ((1f - t) / 0.12f).coerceIn(0f, 1f) else 1f
        } else if (t > 0f) {
            // Belum ada pasangan di mini player -> pudar saja
            alpha = (1f - t * 2.5f).coerceIn(0f, 1f)
        }
    }
