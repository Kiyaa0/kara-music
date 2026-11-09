package com.kana.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.ui.theme.CartoonCoverCard
import com.kana.ui.theme.CartoonIconButton
import com.kana.ui.theme.CartoonProgressBar
import com.kana.ui.theme.CartoonVinyl
import com.kana.ui.theme.KawaiiBackdrop
import com.kana.ui.theme.KawaiiColors

/**
 * Tema Kawaii Pop Anime Cartoonish untuk ExpandablePlayer (mini player <-> layar penuh).
 *
 * Mini : kartu krem, outline navy tebal, bayangan solid, border pink = progress lagu,
 *        cover kecil (kartu atau vinyl) + judul/artis + tombol play dan next kartun.
 * Penuh: latar gradasi anime pastel ungu-pink bertitik, cover besar, kontrol kartun.
 * Transisinya tetap satu `progress` yang sama (cover, judul, artis, bentuk, border).
 */
@Composable
fun KawaiiExpandablePlayer(
    state: PlayerSheetState,
    title: String,
    artist: String,
    positionText: String,
    durationText: String,
    songProgress: Float,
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
    miniBottomOffset: Dp = 80.dp,
    cover: @Composable () -> Unit // gambar cover lagu (dipakai kartu atau label vinyl)
) {
    ExpandablePlayer(
        state = state,
        title = title,
        artist = artist,
        songProgress = songProgress,
        accent = KawaiiColors.Pink,
        miniColor = KawaiiColors.Cream,
        fullColor = KawaiiColors.GradBottom,
        modifier = modifier,
        miniBottomOffset = miniBottomOffset,
        titleColor = KawaiiColors.Navy,
        artistColor = KawaiiColors.Navy.copy(alpha = 0.7f),
        outlineColor = KawaiiColors.Navy,
        outlineWidth = 3.dp,
        shadowOffset = 6.dp,
        fullBackground = { KawaiiBackdrop() },
        cover = { m ->
            if (useVinyl) CartoonVinyl(isPlaying, m, cover)
            else CartoonCoverCard(isPlaying, m, cover)
        },
        miniControls = {
            CartoonIconButton(
                icon = if (isPlaying) pauseIcon else playIcon,
                contentDescription = if (isPlaying) "Jeda" else "Putar",
                onClick = onPlayPause,
                size = 44.dp
            )
            Spacer(Modifier.width(10.dp))
            CartoonIconButton(
                icon = nextIcon,
                contentDescription = "Berikutnya",
                onClick = onNext,
                size = 38.dp,
                fill = KawaiiColors.Cream
            )
        },
        fullContent = {
            CartoonProgressBar(
                songProgress,
                Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    positionText,
                    color = KawaiiColors.Navy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.ui.text.TextStyle(shadow = com.kana.ui.theme.KawaiiPlayerGlowShadow)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    durationText,
                    color = KawaiiColors.Navy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.ui.text.TextStyle(shadow = com.kana.ui.theme.KawaiiPlayerGlowShadow)
                )
            }
            Spacer(Modifier.height(24.dp))
            Row(
                Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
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
    )
}
