package com.kana.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

// =====================================================================
// 1. TOKEN DESAIN BERRY POP (sesuai DESIGN.md: Revisi Tema)
// =====================================================================
object BerryPopTokens {
    // Warna
    val Ink = Color(0xFF2B2559)       // Outline, bayangan solid, teks judul, tombol play, piringan vinyl
    val InkSoft = Color(0xFF5B5486)   // Teks artis, ikon sekunder
    val Lavender = Color(0xFFA9A4F5)  // Ujung atas gradasi latar
    val Pink = Color(0xFFF4A3C0)      // Ujung bawah gradasi latar
    val Blush = Color(0xFFFFE0E6)     // Tombol prev/next, pill
    val Paper = Color(0xFFFFF7FA)     // Bottom bar, permukaan terang
    val Accent = Color(0xFF8E5BD0)    // Waveform bagian yang sudah diputar, ikon aktif
    val AccentDim = Color(0xFFC9B8EE) // Waveform bagian yang belum diputar

    // Outline, Radius, Bayangan
    val StrokeWidth = 2.5.dp
    val PillStrokeWidth = 2.dp
    val ShadowOffset = 4.dp
    val PillShadowOffset = 3.dp
    val PressedShift = 2.dp
    val PressedShadowOffset = 2.dp
    val PlayShadowGap = 4.dp
    val RadiusCover = 24.dp
    val RadiusPill = 999.dp
    val DotsMaxAlpha = 0.08f
}

/** Alias kompatibilitas untuk komponen tema yang sudah ada agar selaras dengan token Berry Pop. */
object KawaiiColors {
    val Navy = BerryPopTokens.Ink
    val InkSoft = BerryPopTokens.InkSoft
    val Pink = BerryPopTokens.Accent
    val PinkSoft = BerryPopTokens.Blush
    val Blue = BerryPopTokens.Lavender
    val Red = Color(0xFFE8334A)
    val Cream = BerryPopTokens.Paper
    val GradTop = BerryPopTokens.Lavender
    val GradBottom = BerryPopTokens.Pink
    val AccentDim = BerryPopTokens.AccentDim
}

/** Gambar outline manual kompatibel dengan Compose DrawScope */
fun DrawScope.drawCartoonOutline(
    outline: Outline,
    color: Color,
    style: DrawStyle = Fill
) {
    when (outline) {
        is Outline.Rectangle -> drawRect(
            color = color,
            topLeft = Offset(outline.rect.left, outline.rect.top),
            size = outline.rect.size,
            style = style
        )
        is Outline.Rounded -> drawRoundRect(
            color = color,
            topLeft = Offset(outline.roundRect.left, outline.roundRect.top),
            size = Size(outline.roundRect.width, outline.roundRect.height),
            cornerRadius = CornerRadius(
                outline.roundRect.bottomLeftCornerRadius.x,
                outline.roundRect.bottomLeftCornerRadius.y
            ),
            style = style
        )
        is Outline.Generic -> drawPath(outline.path, color, style = style)
    }
}

private fun Outline.toPath(): Path = Path().apply {
    when (this@toPath) {
        is Outline.Rectangle -> addRect(rect)
        is Outline.Rounded -> addRoundRect(roundRect)
        is Outline.Generic -> addPath(path)
    }
}

// =====================================================================
// 2. MODIFIER STIKER BERRY POP: fill datar + outline 2.5dp + bayangan solid 4dp
//    Saat ditekan: elemen bergeser 2dp ke kanan bawah & bayangan mengecil jadi 2dp.
//    Untuk tombol Play/Pause berwarna `ink`, `shadowGap = 4.dp` memberi jarak 4dp
//    antara outline tombol dengan bayangan solidnya.
// =====================================================================
fun Modifier.stickerOutline(
    shape: Shape = RoundedCornerShape(BerryPopTokens.RadiusCover),
    fill: Color? = BerryPopTokens.Paper,
    strokeWidth: Dp = BerryPopTokens.StrokeWidth,
    shadowOffset: Dp = BerryPopTokens.ShadowOffset,
    outlineColor: Color = BerryPopTokens.Ink,
    shadowColor: Color = BerryPopTokens.Ink,
    shadowGap: Dp = 0.dp,
    isPressed: Boolean = false
): Modifier {
    val shiftDp = if (isPressed) (shadowOffset - 2.dp).coerceIn(1.dp, BerryPopTokens.PressedShift) else 0.dp
    val effectiveShadowDp = if (isPressed) (shadowOffset - shiftDp).coerceAtLeast(1.dp) else shadowOffset

    return this
        .graphicsLayer {
            val shiftPx = shiftDp.toPx()
            translationX = shiftPx
            translationY = shiftPx
        }
        .drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            val o = effectiveShadowDp.toPx()
            if (shadowGap <= 0.dp) {
                translate(o, o) { drawCartoonOutline(outline, shadowColor) }
            } else {
                val gapPx = shadowGap.toPx()
                val totalShift = o + gapPx * 0.55f
                val shadowPath = outline.toPath().apply {
                    translate(Offset(totalShift, totalShift))
                }
                val cutoutPath = Path().apply {
                    val expanded = Rect(
                        left = -gapPx,
                        top = -gapPx,
                        right = size.width + gapPx,
                        bottom = size.height + gapPx
                    )
                    if (shape == CircleShape) {
                        addOval(expanded)
                    } else {
                        val basePath = outline.toPath()
                        val bounds = basePath.getBounds()
                        val cornerR = (bounds.minDimension / 2f) + gapPx
                        addRoundRect(RoundRect(expanded, CornerRadius(cornerR, cornerR)))
                    }
                }
                val gappedShadow = Path().apply {
                    op(shadowPath, cutoutPath, PathOperation.Difference)
                }
                drawPath(gappedShadow, shadowColor)
            }
        }
        .clip(shape)
        .then(if (fill != null) Modifier.background(fill) else Modifier)
        .then(if (strokeWidth > 0.dp) Modifier.border(strokeWidth, outlineColor, shape) else Modifier)
}

/** Alias kompatibilitas yang meneruskan ke [stickerOutline] */
fun Modifier.cartoon(
    shape: Shape = RoundedCornerShape(BerryPopTokens.RadiusCover),
    fill: Color = BerryPopTokens.Paper,
    borderWidth: Dp = BerryPopTokens.StrokeWidth,
    shadowOffset: Dp = BerryPopTokens.ShadowOffset,
    outlineColor: Color = BerryPopTokens.Ink
): Modifier = stickerOutline(
    shape = shape,
    fill = fill,
    strokeWidth = borderWidth,
    shadowOffset = shadowOffset,
    outlineColor = outlineColor,
    shadowColor = outlineColor
)

// =====================================================================
// 3. LATAR: gradasi vertikal lavender (#A9A4F5) -> pink (#F4A3C0)
//    Pola titik opsional (hanya di tema Stiker & Vinyl) dengan opasitas maks 8%.
// =====================================================================
@Composable
fun KawaiiBackground(
    modifier: Modifier = Modifier,
    showDots: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(BerryPopTokens.Lavender, BerryPopTokens.Pink)
                )
            )
            .then(
                if (showDots) {
                    Modifier.drawBehind {
                        val step = 28.dp.toPx()
                        val r = 1.6.dp.toPx()
                        var y = step / 2f
                        var row = 0
                        while (y < size.height) {
                            var x = if (row % 2 == 0) step / 2f else step
                            while (x < size.width) {
                                drawCircle(
                                    Color.White.copy(alpha = BerryPopTokens.DotsMaxAlpha),
                                    r,
                                    Offset(x, y)
                                )
                                x += step
                            }
                            y += step
                            row++
                        }
                    }
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

// =====================================================================
// 4. EQUALIZER: batang gelombang
// =====================================================================
@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 22
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "eqPhase"
    )
    Canvas(modifier) {
        val slot = size.width / barCount
        val w = slot * 0.7f
        for (i in 0 until barCount) {
            val wave = (sin(phase * 2.0 * PI + i * 0.7).toFloat() + 1f) / 2f
            val h = size.height * if (isPlaying) 0.2f + 0.8f * wave else 0.15f
            drawRoundRect(
                color = (if (i % 2 == 0) BerryPopTokens.Accent else BerryPopTokens.AccentDim),
                topLeft = Offset(i * slot + slot * 0.15f, size.height - h),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f)
            )
        }
    }
}

// =====================================================================
// 5. COVER VERSI STIKER (default): radius 24dp, outline 2.5dp, bayangan solid 4dp,
//    plus slot opsional di sudut untuk stiker chibi.
// =====================================================================
@Composable
fun CartoonCoverCard(
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    cover: @Composable () -> Unit,
    stickerOverlay: (@Composable BoxScope.() -> Unit)? = null
) {
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .stickerOutline(
                    shape = RoundedCornerShape(BerryPopTokens.RadiusCover),
                    fill = BerryPopTokens.Paper,
                    strokeWidth = BerryPopTokens.StrokeWidth,
                    shadowOffset = BerryPopTokens.ShadowOffset,
                    outlineColor = BerryPopTokens.Ink,
                    shadowColor = BerryPopTokens.Ink
                )
        ) {
            cover()
        }
        if (stickerOverlay != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 10.dp, y = (-12).dp),
                content = stickerOverlay
            )
        }
    }
}

// =====================================================================
// 6. COVER VERSI VINYL: piringan warna ink (#2B2559), alur 15%, kilau kiri atas,
//    label cover bulat, lubang spindle paper (#FFF7FA), outline + bayangan solid.
// =====================================================================
@Composable
fun CartoonVinyl(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    cover: @Composable () -> Unit,
    rotationDegrees: Float? = null,
    rotationDegreesProvider: (() -> Float)? = null,
    strokeWidth: Dp = BerryPopTokens.StrokeWidth,
    shadowOffset: Dp = BerryPopTokens.ShadowOffset,
    showShadow: Boolean = true
) {
    var internalAngle by remember { mutableFloatStateOf(0f) }
    val usesInternalAngle = rotationDegrees == null && rotationDegreesProvider == null
    LaunchedEffect(isPlaying, usesInternalAngle) {
        if (usesInternalAngle && isPlaying) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                internalAngle = (internalAngle + (now - last) / 1_000_000_000f * 60f) % 360f
                last = now
            }
        }
    }
    val resolveAngle: () -> Float = {
        rotationDegreesProvider?.invoke() ?: rotationDegrees ?: internalAngle
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .then(
                if (showShadow && shadowOffset > 0.dp) {
                    Modifier.drawBehind {
                        val o = shadowOffset.toPx()
                        translate(o, o) {
                            drawCircle(
                                color = BerryPopTokens.Ink,
                                radius = size.minDimension / 2f
                            )
                        }
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        val discDp = maxWidth
        val outerBorderDp = strokeWidth.coerceIn(1.2.dp, (discDp * 0.03f).coerceAtLeast(1.2.dp))
        val labelBorderDp = (discDp * 0.012f).coerceIn(1.2.dp, 2.5.dp)
        val holeBorderDp = (discDp * 0.008f).coerceIn(1.dp, 2.dp)

        // Piringan warna `ink` + alur melingkar tipis 15% (ikut berputar)
        Canvas(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .graphicsLayer { rotationZ = resolveAngle() }
        ) {
            val r = size.minDimension / 2f
            val grooveStroke = (r * 0.010f).coerceIn(0.6.dp.toPx(), 1.4.dp.toPx())
            drawCircle(BerryPopTokens.Ink, r)
            listOf(0.90f, 0.80f, 0.70f, 0.60f).forEach { factor ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.15f),
                    radius = r * factor,
                    style = Stroke(grooveStroke)
                )
            }
        }

        // Kilau melengkung kecil di kiri atas (diam) + outline luar
        Canvas(Modifier.fillMaxSize()) {
            val rShine = size.minDimension / 2f * 0.82f
            val shineStroke = (rShine * 0.042f).coerceIn(1.8.dp.toPx(), 5.5.dp.toPx())
            drawArc(
                color = Color.White.copy(alpha = 0.28f),
                startAngle = 202f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = Offset(center.x - rShine, center.y - rShine),
                size = Size(rShine * 2, rShine * 2),
                style = Stroke(shineStroke, cap = StrokeCap.Round)
            )
            val rimPx = outerBorderDp.toPx()
            drawCircle(
                color = BerryPopTokens.Ink,
                radius = (size.minDimension / 2f - rimPx / 2f).coerceAtLeast(1f),
                style = Stroke(rimPx)
            )
        }

        // Label tengah = cover lagu dipotong lingkaran (ikut berputar)
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxSize(0.46f)
                .graphicsLayer { rotationZ = resolveAngle() }
                .clip(CircleShape)
                .background(BerryPopTokens.Paper)
                .border(labelBorderDp, BerryPopTokens.Ink, CircleShape)
        ) { cover() }

        // Lubang spindle bulat `paper` (#FFF7FA) di tengah
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxSize(0.11f)
                .background(BerryPopTokens.Paper, CircleShape)
                .border(holeBorderDp, BerryPopTokens.Ink, CircleShape)
        )
    }
}

// =====================================================================
// 7. STIKER: PNG transparan (tepi putih), bergoyang pelan
// =====================================================================
@Composable
fun Sticker(
    @DrawableRes res: Int,
    modifier: Modifier = Modifier,
    baseRotation: Float = -8f,
    wobble: Float = 4f
) {
    val transition = rememberInfiniteTransition(label = "sticker")
    val r by transition.animateFloat(
        initialValue = -wobble,
        targetValue = wobble,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "stickerRot"
    )
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = modifier.graphicsLayer { rotationZ = baseRotation + r }
    )
}

// =====================================================================
// 8. KOMPONEN KONTROL STIKER BERRY POP
// =====================================================================
@Composable
fun CartoonIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    fill: Color = BerryPopTokens.Blush,
    tint: Color = BerryPopTokens.Ink,
    shadowGap: Dp = 0.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier
            .size(size)
            .stickerOutline(
                shape = CircleShape,
                fill = fill,
                strokeWidth = BerryPopTokens.StrokeWidth,
                shadowOffset = BerryPopTokens.ShadowOffset,
                outlineColor = BerryPopTokens.Ink,
                shadowColor = BerryPopTokens.Ink,
                shadowGap = shadowGap,
                isPressed = isPressed
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun CartoonProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(16.dp)
            .stickerOutline(
                shape = CircleShape,
                fill = BerryPopTokens.Paper,
                strokeWidth = BerryPopTokens.StrokeWidth,
                shadowOffset = 3.dp
            )
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .background(BerryPopTokens.Accent)
        )
    }
}

// =====================================================================
// 9. LAYAR NOW PLAYING PREVIEW STANDALONE
// =====================================================================
@Composable
fun KawaiiNowPlaying(
    title: String,
    artist: String,
    positionText: String,
    durationText: String,
    progress: Float,
    isPlaying: Boolean,
    useVinyl: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    playIcon: ImageVector,
    pauseIcon: ImageVector,
    nextIcon: ImageVector,
    prevIcon: ImageVector,
    modifier: Modifier = Modifier,
    @DrawableRes stickerRes: Int? = null,
    cover: @Composable () -> Unit
) {
    KawaiiBackground(modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 4.dp, bottom = 4.dp)) {
                if (useVinyl) {
                    CartoonVinyl(isPlaying, Modifier.fillMaxSize(0.84f).align(Alignment.Center), cover)
                } else {
                    CartoonCoverCard(isPlaying, Modifier.fillMaxSize(), cover = cover)
                }
                if (stickerRes != null) {
                    Sticker(
                        res = stickerRes,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-16).dp)
                            .size(72.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = title,
                color = BerryPopTokens.Ink,
                fontFamily = BerryPopTitleFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = artist,
                color = BerryPopTokens.InkSoft,
                fontFamily = BerryPopBodyFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))
            CartoonProgressBar(progress, Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp))
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    positionText,
                    color = BerryPopTokens.Ink,
                    fontFamily = BerryPopBodyFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.weight(1f))
                Text(
                    durationText,
                    color = BerryPopTokens.Ink,
                    fontFamily = BerryPopBodyFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonIconButton(prevIcon, "Sebelumnya", onPrev, fill = BerryPopTokens.Blush)
                CartoonIconButton(
                    icon = if (isPlaying) pauseIcon else playIcon,
                    contentDescription = if (isPlaying) "Jeda" else "Putar",
                    onClick = onPlayPause,
                    size = 72.dp,
                    fill = BerryPopTokens.Ink,
                    tint = BerryPopTokens.Paper,
                    shadowGap = BerryPopTokens.PlayShadowGap
                )
                CartoonIconButton(nextIcon, "Berikutnya", onNext, fill = BerryPopTokens.Blush)
            }
        }
    }
}

/** Latar saja (tanpa konten), untuk slot `fullBackground` di ExpandablePlayer. */
@Composable
fun KawaiiBackdrop(modifier: Modifier = Modifier) = KawaiiBackground(modifier) {}
