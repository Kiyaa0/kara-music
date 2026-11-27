package com.kana.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.settings.ReplayGainMode
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme
import kotlin.math.roundToInt

@Composable
fun AudioPlaybackMenuView(
    crossfadeEnabled: Boolean,
    onToggleCrossfade: (Boolean) -> Unit,
    crossfadeDurationSeconds: Int,
    onChangeCrossfadeDuration: (Int) -> Unit,
    gaplessEnabled: Boolean,
    onToggleGapless: (Boolean) -> Unit,
    replayGainEnabled: Boolean,
    onToggleReplayGain: (Boolean) -> Unit,
    replayGainMode: ReplayGainMode,
    onSelectReplayGainMode: (ReplayGainMode) -> Unit,
    replayGainPreAmpDb: Float,
    onChangeReplayGainPreAmpDb: (Float) -> Unit,
    replayGainPreventClipping: Boolean,
    onTogglePreventClipping: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    isGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = KanaTheme.spacing.bottomListScrollPadding,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isLight = KanaTheme.colors.isLight
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(40.dp)
                        .then(
                            if (isGlassEnabled) {
                                Modifier.border(
                                    Glassmorphism.specularBorder(isLight = isLight),
                                    CircleShape
                                )
                            } else Modifier
                        )
                        .clip(CircleShape)
                        .background(
                            if (isGlassEnabled) Color.White.copy(alpha = if (isLight) 0.65f else 0.15f)
                            else KanaTheme.colors.surfaceElevated
                        )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = "Back",
                        tint = KanaTheme.colors.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = "Transisi & Pemutaran",
                    style = KanaTheme.typography.titleScreen.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground
                )
            }
        }

        // ==========================================
        // 1. TRANSISI & GAPLESS PLAYBACK
        // ==========================================
        item {
            SettingsCategoryGroup(
                title = "TRANSISI LAGU",
                isGlass = isGlassEnabled
            ) {
                // Crossfade Toggle
                SettingMenuItem(
                    title = "Crossfade Audio",
                    iconRes = R.drawable.ic_sync,
                    badgeText = if (crossfadeEnabled) "${crossfadeDurationSeconds} detik" else null,
                    showChevron = false,
                    trailingContent = {
                        Switch(
                            checked = crossfadeEnabled,
                            onCheckedChange = onToggleCrossfade,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = KanaTheme.colors.accent,
                                uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                                uncheckedTrackColor = KanaTheme.colors.surface
                            )
                        )
                    }
                )

                // Slider Durasi Crossfade (hanya muncul saat aktif)
                AnimatedVisibility(
                    visible = crossfadeEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Durasi Transisi",
                                style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                                color = KanaTheme.colors.onBackground
                            )
                            Text(
                                text = "$crossfadeDurationSeconds detik",
                                style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                                color = KanaTheme.colors.accent
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Slider(
                            value = crossfadeDurationSeconds.toFloat(),
                            onValueChange = { onChangeCrossfadeDuration(it.roundToInt().coerceIn(1, 12)) },
                            valueRange = 1f..12f,
                            steps = 10,
                            colors = SliderDefaults.colors(
                                thumbColor = KanaTheme.colors.accent,
                                activeTrackColor = KanaTheme.colors.accent,
                                inactiveTrackColor = KanaTheme.colors.surfaceElevated
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                SettingDivider()

                // Gapless Playback Toggle
                SettingMenuItem(
                    title = "Gapless Playback (Tanpa Jeda)",
                    iconRes = R.drawable.ic_flash,
                    showChevron = false,
                    trailingContent = {
                        Switch(
                            checked = gaplessEnabled,
                            onCheckedChange = onToggleGapless,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = KanaTheme.colors.accent,
                                uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                                uncheckedTrackColor = KanaTheme.colors.surface
                            )
                        )
                    }
                )
            }
        }

        // ==========================================
        // 2. NORMALISASI VOLUME (REPLAYGAIN)
        // ==========================================
        item {
            SettingsCategoryGroup(
                title = "NORMALISASI VOLUME",
                isGlass = isGlassEnabled
            ) {
                // ReplayGain Toggle
                SettingMenuItem(
                    title = "ReplayGain (Volume Otomatis)",
                    iconRes = R.drawable.ic_volume_up,
                    badgeText = if (replayGainEnabled) (if (replayGainMode == ReplayGainMode.TRACK) "Lagu" else "Album") else null,
                    showChevron = false,
                    trailingContent = {
                        Switch(
                            checked = replayGainEnabled,
                            onCheckedChange = onToggleReplayGain,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = KanaTheme.colors.accent,
                                uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                                uncheckedTrackColor = KanaTheme.colors.surface
                            )
                        )
                    }
                )

                AnimatedVisibility(
                    visible = replayGainEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        SettingDivider()

                        // Pilihan Mode ReplayGain
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Mode Normalisasi",
                                style = KanaTheme.typography.caption.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp
                                ),
                                color = KanaTheme.colors.accent,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ReplayGainModeChip(
                                    title = "Per Lagu",
                                    selected = replayGainMode == ReplayGainMode.TRACK,
                                    isGlass = isGlassEnabled,
                                    onClick = { onSelectReplayGainMode(ReplayGainMode.TRACK) },
                                    modifier = Modifier.weight(1f)
                                )
                                ReplayGainModeChip(
                                    title = "Per Album",
                                    selected = replayGainMode == ReplayGainMode.ALBUM,
                                    isGlass = isGlassEnabled,
                                    onClick = { onSelectReplayGainMode(ReplayGainMode.ALBUM) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        SettingDivider()

                        // Slider Pre-Amp Gain (-6 dB s/d +6 dB)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            val formattedDb = if (replayGainPreAmpDb > 0f) "+%.1f dB".format(replayGainPreAmpDb) else "%.1f dB".format(replayGainPreAmpDb)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pre-Amplifier Gain",
                                    style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                                    color = KanaTheme.colors.onBackground
                                )
                                Text(
                                    text = formattedDb,
                                    style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                                    color = KanaTheme.colors.accent
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Slider(
                                value = replayGainPreAmpDb,
                                onValueChange = { onChangeReplayGainPreAmpDb((it * 2).roundToInt() / 2f) },
                                valueRange = -6.0f..6.0f,
                                steps = 23,
                                colors = SliderDefaults.colors(
                                    thumbColor = KanaTheme.colors.accent,
                                    activeTrackColor = KanaTheme.colors.accent,
                                    inactiveTrackColor = KanaTheme.colors.surfaceElevated
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        SettingDivider()

                        // Pencegahan Kliping (Peak Limiter)
                        SettingMenuItem(
                            title = "Pencegahan Distorsi (Peak Limiter)",
                            iconRes = R.drawable.ic_equalizer,
                            showChevron = false,
                            trailingContent = {
                                Switch(
                                    checked = replayGainPreventClipping,
                                    onCheckedChange = onTogglePreventClipping,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = KanaTheme.colors.accent,
                                        uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                                        uncheckedTrackColor = KanaTheme.colors.surface
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayGainModeChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    isGlass: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLight = KanaTheme.colors.isLight
    val bg = when {
        selected -> KanaTheme.colors.accent.copy(alpha = if (isGlass) 0.22f else 0.16f)
        isGlass -> Color.White.copy(alpha = if (isLight) 0.56f else 0.10f)
        else -> KanaTheme.colors.surfaceElevated
    }
    val textCol = if (selected) KanaTheme.colors.accent else KanaTheme.colors.onBackground

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(
                if (selected) {
                    Modifier.border(1.5.dp, KanaTheme.colors.accent, RoundedCornerShape(12.dp))
                } else if (isGlass) {
                    Modifier.border(Glassmorphism.specularBorder(isLight = isLight), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = KanaTheme.typography.body.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = textCol
        )
    }
}
