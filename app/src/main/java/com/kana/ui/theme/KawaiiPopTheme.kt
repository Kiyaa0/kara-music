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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawscope.DrawScope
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
// 1. PALET WARNA ANIME POP CARTOON
// =====================================================================
object KawaiiColors {
    val Navy = Color(0xFF1B1B3A)
    val Pink = Color(0xFFFF4F8B)
    val PinkSoft = Color(0xFFFFD3E0)
    val Blue = Color(0xFF6C8CFF)
    val Red = Color(0xFFE8334A)
    val Cream = Color(0xFFFFF4F8)
    val GradTop = Color(0xFF9AA0FF)
    val GradBottom = Color(0xFFFF9DB5)
}

/** Gambar outline manual kompatibel dengan Compose DrawScope */
fun DrawScope.drawCartoonOutline(outline: Outline, color: Color, style: androidx.compose.ui.graphics.drawscope.DrawStyle = androidx.compose.ui.graphics.drawscope.Fill) {
    when (outline) {
        is Outline.Rectangle -> drawRect(color, Offset(outline.rect.left, outline.rect.top), outline.rect.size, style = style)
        is Outline.Rounded -> drawRoundRect(
            color = color,
            topLeft = Offset(outline.roundRect.left, outline.roundRect.top),
            size = Size(outline.roundRect.width, outline.roundRect.height),
            cornerRadius = CornerRadius(outline.roundRect.bottomLeftCornerRadius.x, outline.roundRect.bottomLeftCornerRadius.y),
            style = style
        )
        is Outline.Generic -> drawPath(outline.path, color, style = style)
    }
}

// =====================================================================
// 2. MODIFIER KARTUN: fill datar + outline tebal + bayangan solid (tanpa blur)
//    Beri ruang di parent (padding end/bottom sebesar shadowOffset) agar bayangan tidak terpotong.
// =====================================================================
fun Modifier.cartoon(
    shape: Shape = RoundedCornerShape(24.dp),
    fill: Color = KawaiiColors.Cream,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 6.dp,
    outlineColor: Color = KawaiiColors.Navy
): Modifier = this
    .drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val o = shadowOffset.toPx()
        translate(o, o) { drawCartoonOutline(outline, outlineColor) }
    }
    .clip(shape)
    .background(fill)
    .border(borderWidth, outlineColor, shape)

// =====================================================================
// 3. LATAR: gradasi anime pastel ungu ke pink + pola polkadot putih
// =====================================================================
@Composable
fun KawaiiBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KawaiiColors.GradTop, KawaiiColors.GradBottom)))
            .drawBehind {
                val step = 28.dp.toPx()
                val r = 1.6.dp.toPx()
                var y = step / 2f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) step / 2f else step
                    while (x < size.width) {
                        drawCircle(Color.White.copy(alpha = 0.25f), r, Offset(x, y))
                        x += step
                    }
                    y += step
                    row++
                }
            },
        content = content
    )
}

// =====================================================================
// 4. EQUALIZER: batang kartun pink dan biru bergoyang saat musik diputar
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
                color = (if (i % 2 == 0) KawaiiColors.Pink else KawaiiColors.Blue).copy(alpha = 0.7f),
                topLeft = Offset(i * slot + slot * 0.15f, size.height - h),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f)
            )
        }
    }
}

// =====================================================================
// 5. COVER VERSI KARTU: gambar di atas, strip equalizer di bawah
// =====================================================================
@Composable
fun CartoonCoverCard(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    cover: @Composable () -> Unit
) {
    BoxWithConstraints(modifier) {
        val shadow = (maxWidth * 0.02f).coerceIn(2.dp, 6.dp)
        val stripH = maxHeight * 0.18f
        Column(
            Modifier
                .fillMaxSize()
                .cartoon(RoundedCornerShape(percent = 10), KawaiiColors.Cream, shadowOffset = shadow)
        ) {
            Box(Modifier.weight(1f).fillMaxWidth()) { cover() }
            Box(Modifier.fillMaxWidth().height(2.dp).background(KawaiiColors.Navy))
            EqualizerBars(
                isPlaying = isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stripH)
                    .background(KawaiiColors.PinkSoft)
                    .padding(horizontal = stripH * 0.15f, vertical = stripH * 0.12f)
            )
        }
    }
}

// =====================================================================
// 6. COVER VERSI VINYL: piringan kartun berputar, label = cover lagu
// =====================================================================
@Composable
fun CartoonVinyl(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    cover: @Composable () -> Unit
) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var last = androidx.compose.runtime.withFrameNanos { it }
            while (true) {
                val now = androidx.compose.runtime.withFrameNanos { it }
                angle = (angle + (now - last) / 1_000_000_000f * 60f) % 360f // 60 derajat per detik
                last = now
            }
        }
    }

    Box(modifier.aspectRatio(1f)) {
        // Piringan + alur (ikut berputar)
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = angle }) {
            val r = size.minDimension / 2f
            val stroke = 3.dp.toPx()
            drawCircle(KawaiiColors.Navy, r)
            drawCircle(Color(0xFF2B2B5C), r - stroke)
            listOf(0.92f, 0.82f, 0.72f, 0.62f).forEach {
                drawCircle(Color.White.copy(alpha = 0.12f), r * it, style = Stroke(1.5.dp.toPx()))
            }
        }
        // Kilap (diam, tidak ikut berputar)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f * 0.85f
            drawArc(
                color = Color.White.copy(alpha = 0.3f),
                startAngle = 200f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2, r * 2),
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        // Label = cover (ikut berputar)
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxSize(0.42f)
                .graphicsLayer { rotationZ = angle }
                .clip(CircleShape)
                .border(3.dp, KawaiiColors.Navy, CircleShape)
        ) { cover() }
        // Lubang tengah
        Box(
            Modifier
                .align(Alignment.Center)
                .size(14.dp)
                .background(KawaiiColors.Cream, CircleShape)
                .border(2.dp, KawaiiColors.Navy, CircleShape)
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
// 8. KOMPONEN KONTROL KARTUN
// =====================================================================
@Composable
fun CartoonIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    fill: Color = KawaiiColors.Pink
) {
    Box(
        modifier
            .size(size)
            .cartoon(CircleShape, fill, shadowOffset = 4.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = KawaiiColors.Navy, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun CartoonProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.height(16.dp).cartoon(CircleShape, Color.White, 3.dp, 3.dp)) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .background(KawaiiColors.Pink)
        )
    }
}

// =====================================================================
// 9. LAYAR NOW PLAYING ANIME POP CARTOON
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

            // Cover (beri ruang 6dp untuk bayangan solid)
            Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 6.dp, bottom = 6.dp)) {
                if (useVinyl) {
                    CartoonVinyl(isPlaying, Modifier.fillMaxSize(), cover)
                } else {
                    CartoonCoverCard(isPlaying, Modifier.fillMaxSize(), cover)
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
                color = KawaiiColors.Navy,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                style = androidx.compose.ui.text.TextStyle(shadow = KawaiiPlayerGlowLargeShadow),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = artist,
                color = KawaiiColors.Navy.copy(alpha = 0.7f),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                style = androidx.compose.ui.text.TextStyle(shadow = KawaiiPlayerGlowShadow),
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
                    color = KawaiiColors.Navy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.ui.text.TextStyle(shadow = KawaiiPlayerGlowShadow)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    durationText,
                    color = KawaiiColors.Navy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.ui.text.TextStyle(shadow = KawaiiPlayerGlowShadow)
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonIconButton(prevIcon, "Sebelumnya", onPrev, fill = KawaiiColors.Cream)
                CartoonIconButton(
                    icon = if (isPlaying) pauseIcon else playIcon,
                    contentDescription = if (isPlaying) "Jeda" else "Putar",
                    onClick = onPlayPause,
                    size = 76.dp
                )
                CartoonIconButton(nextIcon, "Berikutnya", onNext, fill = KawaiiColors.Cream)
            }
        }
    }
}

/** Latar saja (tanpa konten), untuk slot `fullBackground` di ExpandablePlayer. */
@Composable
fun KawaiiBackdrop(modifier: Modifier = Modifier) = KawaiiBackground(modifier) {}
