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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.util.lerp

/**
 * Shared geometric anchors between MiniPlayer (in KanaBottomNav) and NowPlayingScreen.
 *
 * Cara kerja:
 *  - MiniPlayer melapor posisi Container / Cover / Title / Artist (Modifier.morphMini) -> posisi TUJUAN.
 *  - NowPlayingScreen melapor posisi diam Cover / Title / Artist (Modifier.morphFullAnchor) -> posisi ASAL.
 *  - Selama transisi buka, geser, atau tutup (0f < t < 1f), NowPlayingScreen merender overlay morph
 *    dengan alpha = 1f penuh tanpa fade-out, memindahkan dan mengubah ukuran cover/banner serta teks
 *    langsung menyatu ke posisi MiniPlayer.
 */
enum class MorphPart { Container, Cover, Title, Artist }

@Stable
class PlayerMorphAnchors {
    // Posisi di mini player (tujuan)
    var miniContainer by mutableStateOf<Rect?>(null)
    var miniCover by mutableStateOf<Rect?>(null)
    var miniTitle by mutableStateOf<Rect?>(null)
    var miniArtist by mutableStateOf<Rect?>(null)

    // Posisi di Now Playing saat diam (asal)
    var fullCover by mutableStateOf<Rect?>(null)
    var fullTitle by mutableStateOf<Rect?>(null)
    var fullArtist by mutableStateOf<Rect?>(null)

    /** true selama Now Playing tampil. */
    var sheetOpen by mutableStateOf(false)

    /** Provider progress morph aktif (0f = layar penuh .. 1f = mini player). */
    var progressProvider: (() -> Float)? by mutableStateOf(null)

    /** Sudut rotasi piringan hitam bersama (0..360f), berjalan saat isPlaying = true */
    var vinylRotationDegrees by mutableFloatStateOf(0f)

    /** Morph siap jika posisi cover (asal & tujuan) sudah diketahui. */
    val isReady: Boolean get() = miniCover != null && fullCover != null

    /** Jarak vertikal (px) antara cover penuh dan mini player untuk skala gesture drag. */
    fun travelDistancePx(fallbackPx: Float): Float {
        val m = miniContainer ?: miniCover ?: return fallbackPx.coerceAtLeast(1f)
        val f = fullCover ?: return fallbackPx.coerceAtLeast(1f)
        return (m.top - f.top).coerceAtLeast(240f)
    }

    fun mini(part: MorphPart): Rect? = when (part) {
        MorphPart.Container -> miniContainer
        MorphPart.Cover -> miniCover
        MorphPart.Title -> miniTitle
        MorphPart.Artist -> miniArtist
    }

    fun full(part: MorphPart): Rect? = when (part) {
        MorphPart.Container -> null
        MorphPart.Cover -> fullCover
        MorphPart.Title -> fullTitle
        MorphPart.Artist -> fullArtist
    }

    internal fun setMini(part: MorphPart, rect: Rect?) {
        when (part) {
            MorphPart.Container -> miniContainer = rect
            MorphPart.Cover -> miniCover = rect
            MorphPart.Title -> miniTitle = rect
            MorphPart.Artist -> miniArtist = rect
        }
    }

    internal fun setFull(part: MorphPart, rect: Rect?) {
        when (part) {
            MorphPart.Container -> Unit
            MorphPart.Cover -> fullCover = rect
            MorphPart.Title -> fullTitle = rect
            MorphPart.Artist -> fullArtist = rect
        }
    }
}

/**
 * Tempel di elemen MINI PLAYER (taruh SEBELUM modifier `.shadow(...)` agar shadow ikut tersembunyi saat morph).
 */
fun Modifier.morphMini(anchors: PlayerMorphAnchors?, part: MorphPart): Modifier =
    if (anchors == null) this else composed {
        DisposableEffect(anchors, part) {
            onDispose { anchors.setMini(part, null) }
        }
        Modifier
            .onGloballyPositioned { anchors.setMini(part, it.boundsInRoot()) }
            .graphicsLayer {
                val p = anchors.progressProvider?.invoke() ?: 1f
                val hideForMorph = anchors.sheetOpen && anchors.isReady && p < 0.999f && part != MorphPart.Container
                alpha = if (hideForMorph) 0f else 1f
            }
    }

/**
 * Tempel di elemen diam NOW PLAYING (Cover, Title, Artist) untuk melaporkan posisi asal (t = 0f).
 */
fun Modifier.morphFullAnchor(anchors: PlayerMorphAnchors?, part: MorphPart): Modifier =
    if (anchors == null) this else composed {
        DisposableEffect(anchors, part) {
            onDispose { anchors.setFull(part, null) }
        }
        Modifier.onGloballyPositioned { coords ->
            anchors.setFull(part, coords.boundsInRoot())
        }
    }

fun Rect.scaledAroundCenter(scale: Float): Rect {
    if (scale == 1f) return this
    val cx = center.x
    val cy = center.y
    val halfW = (width * scale) * 0.5f
    val halfH = (height * scale) * 0.5f
    return Rect(cx - halfW, cy - halfH, cx + halfW, cy + halfH)
}

fun lerpRect(start: Rect, stop: Rect, fraction: Float): Rect = Rect(
    left = lerp(start.left, stop.left, fraction),
    top = lerp(start.top, stop.top, fraction),
    right = lerp(start.right, stop.right, fraction),
    bottom = lerp(start.bottom, stop.bottom, fraction)
)
