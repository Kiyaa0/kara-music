package com.kana.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.drawCartoonOutline
import kotlinx.coroutines.launch
import kotlin.math.min

/*
 * ExpandablePlayer:
 * Satu nilai `progress` (0f = mini player, 1f = layar penuh)
 * menggerakkan SEMUA elemen secara simultan: cover, judul, artis, bentuk kartu,
 * dan border progress lagu.
 *
 * Menggunakan SATU Text untuk judul dan SATU Text untuk artis (bukan crossfade),
 * ditransformasikan via graphicsLayer (scaleX, scaleY, transformOrigin = (0, 0))
 * dan offset lambda per frame untuk mencegah jank/relayout.
 *
 * Mendukung opsional parameter tema khusus (seperti Kawaii Pop):
 * outline tebal kartun, solid shadow, custom text color, dan full background slot.
 */

// ---------- Ukuran mini player ----------
private val MiniHeight = 72.dp
private val MiniCover = 52.dp
private val MiniPad = 10.dp
private val MiniHMargin = 12.dp
private val MiniTextX = MiniPad + MiniCover + 12.dp

// ---------- Ukuran font referensi ----------
private const val FullTitleSp = 24f
private const val MiniTitleSp = 14.5f
private const val FullArtistSp = 18f
private const val MiniArtistSp = 12f

private val SheetSpec = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)

@Stable
class PlayerSheetState(initialProgress: Float = 0f) {
    internal val anim = Animatable(initialProgress)
    val progress: Float get() = anim.value
    val isExpanded: Boolean get() = anim.value > 0.5f

    suspend fun expand() { anim.animateTo(1f, SheetSpec) }
    suspend fun collapse() { anim.animateTo(0f, SheetSpec) }
    suspend fun snapTo(target: Float) { anim.snapTo(target.coerceIn(0f, 1f)) }
}

@Composable
fun rememberPlayerSheetState(initialProgress: Float = 0f) = remember { PlayerSheetState(initialProgress) }

@Composable
fun ExpandablePlayer(
    state: PlayerSheetState,
    title: String,
    artist: String,
    songProgress: Float,
    accent: Color,
    miniColor: Color,
    fullColor: Color,
    cover: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    miniBottomOffset: Dp = 80.dp, // tinggi bottom nav + jarak dari tepi bawah
    titleColor: Color = KanaTheme.colors.onBackground,
    artistColor: Color = KanaTheme.colors.onSurfaceVariant,
    outlineColor: Color = Color.Unspecified, // outline statis kartu mini (opsional)
    outlineWidth: Dp = 0.dp,
    shadowOffset: Dp = 0.dp, // bayangan solid kartun tanpa blur (opsional)
    fullBackground: (@Composable BoxScope.() -> Unit)? = null, // latar layar penuh custom (opsional)
    miniControls: @Composable RowScope.() -> Unit = {},
    fullContent: @Composable ColumnScope.() -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val p = state.progress.coerceIn(0f, 1f)
    val measure = remember { PathMeasure() }

    BackHandler(enabled = p > 0.01f) {
        scope.launch { state.collapse() }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val screenW = maxWidth
        val screenH = maxHeight
        val density = LocalDensity.current
        val dragRangePx = with(density) { (screenH - MiniHeight - miniBottomOffset).toPx() }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        // ----- Posisi mini (mini) dan penuh (full), relatif ke container player -----
        val fullCover = min(screenW.value - 64f, screenH.value * 0.42f).dp
        val fullCoverX = (screenW - fullCover) / 2
        val fullCoverY = statusTop + 24.dp
        val fullTitleY = fullCoverY + fullCover + 28.dp
        val fullArtistY = fullTitleY + 36.dp
        val fullContentY = fullArtistY + 38.dp
        val fullTextW = screenW - 48.dp

        val miniCoverY = (MiniHeight - MiniCover) / 2
        val miniTextW = (screenW - MiniHMargin * 2 - MiniTextX - 110.dp).coerceAtLeast(100.dp)

        // ----- Nilai dinamis yang bertransisi mengikuti progress -----
        val hMargin = lerp(MiniHMargin, 0.dp, p)
        val bottomPad = lerp(miniBottomOffset, 0.dp, p)
        val height = lerp(MiniHeight, screenH, p)
        val corner = lerp(24.dp, 0.dp, p)
        val shape = RoundedCornerShape(corner)
        val containerColor = lerp(miniColor, fullColor, p)

        val borderAlpha = (1f - p * 2.5f).coerceIn(0f, 1f)
        val miniAlpha = (1f - p * 2.5f).coerceIn(0f, 1f)
        val fullAlpha = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = hMargin, end = hMargin, bottom = bottomPad)
                .fillMaxWidth()
                .height(height)
                .drawBehind {
                    if (shadowOffset > 0.dp && borderAlpha > 0f && outlineColor != Color.Unspecified) {
                        val outline = shape.createOutline(size, layoutDirection, this)
                        val o = shadowOffset.toPx()
                        translate(o, o) {
                            drawCartoonOutline(outline, outlineColor.copy(alpha = borderAlpha))
                        }
                    }
                }
                .clip(shape)
                .background(containerColor)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            state.snapTo(state.progress - delta / dragRangePx)
                        }
                    },
                    onDragStopped = { velocity ->
                        val open = when {
                            velocity < -700f -> true
                            velocity > 700f -> false
                            else -> state.progress > 0.45f
                        }
                        scope.launch {
                            if (open) state.expand() else state.collapse()
                        }
                    },
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = p < 0.05f,
                ) { scope.launch { state.expand() } }
                .drawWithContent {
                    drawContent()
                    if (borderAlpha > 0f) {
                        // Outline statis kartun opsional
                        if (outlineWidth > 0.dp && outlineColor != Color.Unspecified) {
                            drawCartoonOutline(
                                shape.createOutline(size, layoutDirection, this),
                                outlineColor.copy(alpha = borderAlpha),
                                style = Stroke(outlineWidth.toPx() * 2f),
                            )
                        }

                        // Border melingkar sebagai progress bar lagu di sekitar mini player
                        val stroke = 2.5.dp.toPx()
                        val inset = outlineWidth.toPx() + stroke / 2f
                        val path = roundedBorderPath(
                            w = size.width - inset * 2f,
                            h = size.height - inset * 2f,
                            r = (corner.toPx() - inset).coerceAtLeast(0f),
                        )
                        translate(inset, inset) {
                            drawPath(path, accent.copy(alpha = 0.16f * borderAlpha), style = Stroke(stroke))
                            measure.setPath(path, false)
                            val seg = Path()
                            measure.getSegment(0f, measure.length * songProgress.coerceIn(0f, 1f), seg, true)
                            drawPath(
                                seg,
                                accent.copy(alpha = borderAlpha),
                                style = Stroke(stroke, cap = StrokeCap.Round),
                            )
                        }
                    }
                },
        ) {
            // ----- Latar layar penuh custom: fade in mengikuti progress -----
            if (fullBackground != null && p > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = p },
                    content = fullBackground
                )
            }

            // ----- 1. COVER: Satu composable, ukuran dan posisi di-lerp lancar -----
            val coverSize = lerp(MiniCover, fullCover, p)
            val coverX = lerp(MiniPad, fullCoverX, p)
            val coverY = lerp(miniCoverY, fullCoverY, p)
            Box(
                Modifier
                    .offset { IntOffset(coverX.roundToPx(), coverY.roundToPx()) }
                    .size(coverSize)
            ) {
                cover(Modifier.fillMaxSize())
            }

            // ----- 2. JUDUL: Satu Text, bergerak & mengecil via graphicsLayer -----
            MorphingText(
                text = title.ifBlank { "Tidak Ada Lagu" },
                style = KanaTheme.typography.titleNowPlaying.copy(
                    fontSize = FullTitleSp.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = titleColor,
                miniScale = MiniTitleSp / FullTitleSp,
                p = p,
                miniX = MiniTextX,
                miniY = 14.dp,
                miniWidth = miniTextW,
                fullX = 24.dp,
                fullY = fullTitleY,
                fullWidth = fullTextW,
            )

            // ----- 3. ARTIS: Satu Text, bergerak & mengecil via graphicsLayer -----
            MorphingText(
                text = artist.ifBlank { "Pilih lagu untuk diputar" },
                style = KanaTheme.typography.artistNowPlaying.copy(
                    fontSize = FullArtistSp.sp
                ),
                color = artistColor,
                miniScale = MiniArtistSp / FullArtistSp,
                p = p,
                miniX = MiniTextX,
                miniY = 38.dp,
                miniWidth = miniTextW,
                fullX = 24.dp,
                fullY = fullArtistY,
                fullWidth = fullTextW,
            )

            // ----- 4. KONTROL MINI: Fade out di paruh pertama ekspansi -----
            if (miniAlpha > 0f) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .height(MiniHeight)
                        .padding(end = MiniPad)
                        .graphicsLayer { alpha = miniAlpha },
                    verticalAlignment = Alignment.CenterVertically,
                    content = miniControls,
                )
            }

            // ----- 5. KONTEN LAYAR PENUH: Fade in di paruh kedua ekspansi -----
            if (fullAlpha > 0f) {
                Column(
                    Modifier
                        .offset { IntOffset(0, fullContentY.roundToPx()) }
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .graphicsLayer { alpha = fullAlpha },
                    content = fullContent,
                )
            }
        }
    }
}

/**
 * MorphingText:
 * Merender SATU Text yang posisinya digeser dari posisi mini ke posisi penuh
 * dan diskalakan via `graphicsLayer`.
 *
 * Keunggulan:
 * - Tidak mengubah `fontSize` per frame (mencegah jank & relayout pass).
 * - `transformOrigin = (0f, 0f)` memastikan teks mengecil presisi ke pojok kiri-atas target mini player.
 * - Marquee aktif hanya saat diam di posisi penuh (p == 1f) agar tidak meng-clip saat transisi.
 */
@Composable
private fun MorphingText(
    text: String,
    style: TextStyle,
    color: Color,
    miniScale: Float,
    p: Float,
    miniX: Dp,
    miniY: Dp,
    miniWidth: Dp,
    fullX: Dp,
    fullY: Dp,
    fullWidth: Dp,
) {
    val scale = lerp(miniScale, 1f, p)
    val x = lerp(miniX, fullX, p)
    val y = lerp(miniY, fullY, p)

    // Layout width stabil di fullWidth agar tidak memicu re-measurement berulang
    // Saat p mendekati 0f, text akan diskala mengecil pas ke dalam area miniWidth
    val isRestingFull = p >= 0.98f
    val isRestingMini = p <= 0.02f

    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .offset { IntOffset(x.roundToPx(), y.roundToPx()) }
            .width(if (isRestingMini) miniWidth / miniScale else fullWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f) // mengecil ke pojok kiri atas
            }
            .then(
                if (isRestingFull) Modifier.basicMarquee() else Modifier
            ),
    )
}

/** Jalur persegi membulat mengelilingi kartu mini, mulai dari tengah atas */
private fun roundedBorderPath(w: Float, h: Float, r: Float): Path = Path().apply {
    val d = r * 2f
    moveTo(w / 2f, 0f)
    lineTo(w - r, 0f)
    arcTo(Rect(w - d, 0f, w, d), -90f, 90f, false)
    lineTo(w, h - r)
    arcTo(Rect(w - d, h - d, w, h), 0f, 90f, false)
    lineTo(r, h)
    arcTo(Rect(0f, h - d, d, h), 90f, 90f, false)
    lineTo(0f, r)
    arcTo(Rect(0f, 0f, d, d), 180f, 90f, false)
    close()
}
