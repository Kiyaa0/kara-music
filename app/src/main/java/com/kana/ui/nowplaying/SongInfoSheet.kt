package com.kana.ui.nowplaying

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.audio.DacChipDetector
import com.kana.audio.OutputState
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.playback.PlayerUiState
import com.kana.ui.components.CoverArt
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline
import com.kana.util.TimeFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class DetailedAudioInfo(
    val format: String = "Unknown",
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null,
    val bitDepth: String? = null,
    val channels: String = "Stereo (2ch)",
    val fileSizeFormatted: String? = null,
    val mimeType: String? = null,
    val isLossless: Boolean = false
)

internal suspend fun extractAudioSpecs(context: Context, uri: Uri?): DetailedAudioInfo {
    if (uri == null) return DetailedAudioInfo()
    return withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val bitrateRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            val sampleRateRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
            } else null
            val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)

            val bitrate = bitrateRaw?.toIntOrNull()?.let { it / 1000 }
            val sampleRate = sampleRateRaw?.toIntOrNull()

            val size = try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use {
                    it.statSize
                } ?: 0L
            } catch (_: Exception) {
                0L
            }

            val sizeFormatted = if (size > 0) {
                val mb = size.toDouble() / (1024 * 1024)
                String.format(Locale.getDefault(), "%.2f MB", mb)
            } else null

            val format = when {
                mimeType?.contains("flac", ignoreCase = true) == true -> "FLAC"
                mimeType?.contains("wav", ignoreCase = true) == true -> "WAV"
                mimeType?.contains("alac", ignoreCase = true) == true -> "ALAC"
                mimeType?.contains("aac", ignoreCase = true) == true || mimeType?.contains("m4a", ignoreCase = true) == true -> "AAC"
                mimeType?.contains("mpeg", ignoreCase = true) == true || mimeType?.contains("mp3", ignoreCase = true) == true -> "MP3"
                mimeType?.contains("ogg", ignoreCase = true) == true || mimeType?.contains("opus", ignoreCase = true) == true -> "OGG / Opus"
                else -> mimeType?.substringAfter('/')?.uppercase() ?: "AUDIO"
            }

            val isLossless = format in listOf("FLAC", "WAV", "ALAC") ||
                ((sampleRate != null && sampleRate >= 48000) && (bitrate != null && bitrate > 600))

            val bitDepth = when {
                sampleRate != null && sampleRate >= 88200 -> "24-bit Hi-Res"
                sampleRate != null && sampleRate >= 48000 && isLossless -> "24-bit Lossless"
                isLossless -> "16-bit Lossless"
                bitrate != null && bitrate >= 320 -> "320 kbps High Quality"
                else -> null
            }

            DetailedAudioInfo(
                format = format,
                bitrateKbps = bitrate,
                sampleRateHz = sampleRate,
                bitDepth = bitDepth,
                channels = "Stereo (2ch)",
                fileSizeFormatted = sizeFormatted,
                mimeType = mimeType,
                isLossless = isLossless
            )
        } catch (_: Exception) {
            DetailedAudioInfo()
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SongInfoSheet(
    song: Song?,
    playerState: PlayerUiState,
    thumbnailLoader: ThumbnailLoader?,
    playCount: Int = 0,
    outputState: OutputState? = null,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var audioSpecs by remember { mutableStateOf(DetailedAudioInfo()) }

    LaunchedEffect(playerState.mediaUri) {
        audioSpecs = extractAudioSpecs(context, playerState.mediaUri)
    }

    val title = song?.title ?: playerState.currentItemTitle ?: "Unknown Title"
    val artist = song?.artist ?: playerState.currentItemArtist ?: "Unknown Artist"
    val album = song?.album ?: "Unknown Album"
    val genre = song?.genre ?: "All Genres"
    val folder = song?.folder ?: "Music"
    val durationMs = if ((song?.durationMs ?: 0L) > 0L) song!!.durationMs else playerState.durationMs
    val isKawaii = KanaTheme.isKawaiiPop

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 36.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (isKawaii) BerryPopTokens.Blush else KanaTheme.colors.accent.copy(alpha = 0.15f))
                                .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_info),
                                contentDescription = null,
                                tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Song Details & Audio Info",
                            style = KanaTheme.typography.titleScreen.copy(fontSize = 20.sp),
                            color = KanaTheme.colors.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = if (isKawaii) {
                            Modifier
                                .size(36.dp)
                                .padding(bottom = 2.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = CircleShape,
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 2.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        } else Modifier
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Close",
                            tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Song Hero Card
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isKawaii) {
                                Modifier
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .stickerOutline(
                                        shape = RoundedCornerShape(18.dp),
                                        fill = BerryPopTokens.Blush,
                                        strokeWidth = 2.dp,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KanaTheme.colors.surfaceElevated)
                            }
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        artworkUri = playerState.mediaUri,
                        thumbnailLoader = thumbnailLoader,
                        cornerRadius = 12.dp,
                        shadowElevation = if (isKawaii) 0.dp else 8.dp,
                        sizeDp = 84,
                        modifier = Modifier
                            .size(84.dp)
                            .then(if (isKawaii) Modifier.border(2.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp)) else Modifier)
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 17.sp),
                            color = KanaTheme.colors.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = artist,
                            style = KanaTheme.typography.body.copy(fontSize = 14.sp),
                            color = KanaTheme.colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = album,
                            style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                            color = KanaTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Quality Chip
                        val badgeText = if (audioSpecs.isLossless) {
                            "Lossless · ${audioSpecs.format}"
                        } else {
                            audioSpecs.format
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isKawaii -> BerryPopTokens.Paper
                                        audioSpecs.isLossless -> KanaTheme.colors.accent.copy(alpha = 0.20f)
                                        else -> KanaTheme.colors.onBackground.copy(alpha = 0.10f)
                                    }
                                )
                                .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, RoundedCornerShape(6.dp)) else Modifier)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = KanaTheme.typography.caption.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = when {
                                    isKawaii -> BerryPopTokens.Ink
                                    audioSpecs.isLossless -> KanaTheme.colors.accent
                                    else -> KanaTheme.colors.onBackground
                                }
                            )
                        }
                    }
                }
            }

            // Audio Specs Section Title
            item {
                Text(
                    text = "Audio Specifications",
                    style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 15.sp),
                    color = KanaTheme.colors.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Audio Specs Grid (Chips / Cards)
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sampleRateText = audioSpecs.sampleRateHz?.let {
                        String.format(Locale.getDefault(), "%.1f kHz", it / 1000.0)
                    } ?: "44.1 kHz"

                    val bitrateText = audioSpecs.bitrateKbps?.let {
                        "$it kbps"
                    } ?: "VBR / Standard"

                    SpecCard(
                        title = "Codec / Format",
                        value = audioSpecs.format,
                        modifier = Modifier.weight(1f, fill = true)
                    )
                    SpecCard(
                        title = "Sample Rate",
                        value = sampleRateText,
                        modifier = Modifier.weight(1f, fill = true)
                    )
                }
            }

            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val bitrateText = audioSpecs.bitrateKbps?.let {
                        "$it kbps"
                    } ?: "Auto"

                    SpecCard(
                        title = "Bitrate",
                        value = bitrateText,
                        modifier = Modifier.weight(1f, fill = true)
                    )
                    SpecCard(
                        title = "Channels",
                        value = audioSpecs.channels,
                        modifier = Modifier.weight(1f, fill = true)
                    )
                }
            }

            if (audioSpecs.fileSizeFormatted != null || audioSpecs.bitDepth != null) {
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecCard(
                            title = "File Size",
                            value = audioSpecs.fileSizeFormatted ?: "Unknown",
                            modifier = Modifier.weight(1f, fill = true)
                        )
                        SpecCard(
                            title = "Bit Depth",
                            value = audioSpecs.bitDepth ?: "16-bit Standard",
                            modifier = Modifier.weight(1f, fill = true)
                        )
                    }
                }
            }

            // Track Details Section Title
            item {
                Text(
                    text = "Track Information",
                    style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 15.sp),
                    color = KanaTheme.colors.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Metadata Rows
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isKawaii) {
                                Modifier
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .stickerOutline(
                                        shape = RoundedCornerShape(16.dp),
                                        fill = BerryPopTokens.Paper,
                                        strokeWidth = 2.dp,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(KanaTheme.colors.surfaceElevated)
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    MetaRow(label = "Duration", value = TimeFormat.formatMs(durationMs))
                    MetaRow(label = "Genre", value = genre)
                    MetaRow(label = "Folder", value = folder)
                    MetaRow(label = "Play Count", value = if (playCount > 0) "$playCount plays" else "Played recently")
                    if (playerState.mediaUri != null) {
                        MetaRow(
                            label = "Source URI",
                            value = playerState.mediaUri.toString().substringAfterLast('/'),
                            isLast = true
                        )
                    }
                }
            }

            // Hardware Output & DAC Section (Only shown when USB DAC is connected)
            if (outputState != null && outputState !is OutputState.NoDac) {
                item {
                    Text(
                        text = "Hardware Output & DAC",
                        style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 15.sp),
                        color = KanaTheme.colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                item {
                    val dacInfo = when (outputState) {
                        is OutputState.BitPerfectActive -> outputState.dacInfo
                        is OutputState.DacStandard -> outputState.dacInfo
                        else -> null
                    }
                    val internalDac = remember { DacChipDetector.detectInternalDac() }
                    val chip = dacInfo?.dacChip ?: internalDac

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isKawaii) {
                                    Modifier
                                        .padding(bottom = 3.dp, end = 2.dp)
                                        .stickerOutline(
                                            shape = RoundedCornerShape(16.dp),
                                            fill = BerryPopTokens.Paper,
                                            strokeWidth = 2.dp,
                                            shadowOffset = 3.dp,
                                            outlineColor = BerryPopTokens.Ink,
                                            shadowColor = BerryPopTokens.Ink
                                        )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(KanaTheme.colors.surfaceElevated)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = chip.chipName,
                                style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                                color = KanaTheme.colors.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isKawaii) BerryPopTokens.Blush else KanaTheme.colors.accent.copy(alpha = 0.15f))
                                    .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, RoundedCornerShape(6.dp)) else Modifier)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = chip.dacType.label,
                                    style = KanaTheme.typography.caption.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp
                                    ),
                                    color = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = listOfNotNull(chip.brand, chip.architecture).joinToString(" · "),
                            style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                            color = KanaTheme.colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        MetaRow(label = "Max Resolution", value = "${chip.maxBitDepth} / ${chip.maxSamplingRate}")
                        chip.snr?.let { MetaRow(label = "SNR / Dynamic Range", value = it) }
                        chip.thdPlusN?.let { MetaRow(label = "THD+N", value = it) }
                        chip.outputPower?.let { MetaRow(label = "Output Power", value = it) }
                        chip.dsdSupport?.let { MetaRow(label = "DSD Support", value = it, isLast = true) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val isKawaii = KanaTheme.isKawaiiPop
    Column(
        modifier = modifier
            .then(
                if (isKawaii) {
                    Modifier
                        .padding(bottom = 2.dp, end = 2.dp)
                        .stickerOutline(
                            shape = RoundedCornerShape(14.dp),
                            fill = BerryPopTokens.Paper,
                            strokeWidth = 1.8.dp,
                            shadowOffset = 2.dp,
                            outlineColor = BerryPopTokens.Ink,
                            shadowColor = BerryPopTokens.Ink
                        )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(KanaTheme.colors.surfaceElevated)
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
            color = KanaTheme.colors.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = KanaTheme.typography.body.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = KanaTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetaRow(
    label: String,
    value: String,
    isLast: Boolean = false
) {
    val isKawaii = KanaTheme.isKawaiiPop
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = KanaTheme.typography.body.copy(fontSize = 14.sp),
                color = KanaTheme.colors.onSurfaceVariant
            )
            Text(
                text = value,
                style = KanaTheme.typography.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = KanaTheme.colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp)
            )
        }
        if (!isLast) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isKawaii) 1.dp else 0.5.dp)
                    .background(
                        if (isKawaii) BerryPopTokens.Ink.copy(alpha = 0.14f)
                        else KanaTheme.colors.outline.copy(alpha = 0.5f)
                    )
            )
        }
    }
}
