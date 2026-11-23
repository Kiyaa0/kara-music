package com.kana.ui.lyrics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kana.R
import com.kana.lyrics.LyricLine
import com.kana.ui.theme.KanaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class LyricsCardStyle(val label: String, val bgColors: List<Color>, val isLight: Boolean) {
    AURORA("Aurora Glow", listOf(Color(0xFF1E1035), Color(0xFF120A24), Color(0xFF0A1128)), false),
    MIDNIGHT("Deep Sapphire", listOf(Color(0xFF0B0E17), Color(0xFF131826), Color(0xFF0F1420)), false),
    AMOLED("Pure Black", listOf(Color(0xFF000000), Color(0xFF0A0A0A)), false),
    SEPIA("Vintage Paper", listOf(Color(0xFFFBF7F0), Color(0xFFF2ECE1)), true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareLyricsCardModalSheet(
    lines: List<LyricLine>,
    activeLineIndex: Int,
    songTitle: String?,
    songArtist: String?,
    coverBitmap: Bitmap?,
    accentColor: Color = KanaTheme.colors.accent,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCardStyle by remember { mutableStateOf(LyricsCardStyle.AURORA) }
    var selectedLineIndices by remember {
        val initial = if (activeLineIndex in lines.indices) setOf(activeLineIndex) else emptySet()
        mutableStateOf(initial)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = KanaTheme.colors.surface,
        contentColor = KanaTheme.colors.onBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Bagikan Kartu Lirik",
                        style = KanaTheme.typography.titleItem.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    )
                    Text(
                        text = "${selectedLineIndices.size}/4 baris lirik dipilih",
                        style = KanaTheme.typography.caption.copy(
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Tutup",
                        tint = KanaTheme.colors.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Gaya Kartu Selector
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LyricsCardStyle.entries) { style ->
                    val isSelected = style == selectedCardStyle
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) accentColor.copy(alpha = 0.2f)
                                else KanaTheme.colors.surfaceElevated
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accentColor else KanaTheme.colors.outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedCardStyle = style }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = style.label,
                            style = KanaTheme.typography.caption.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentColor else KanaTheme.colors.onBackground
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pratinjau Kartu Lirik
            val selectedLinesText = remember(selectedLineIndices, lines) {
                selectedLineIndices.sorted().mapNotNull { lines.getOrNull(it)?.text }
            }

            LyricsCardPreview(
                style = selectedCardStyle,
                selectedLines = selectedLinesText,
                songTitle = songTitle ?: "Tanpa Judul",
                songArtist = songArtist ?: "Artis Tidak Dikenal",
                coverBitmap = coverBitmap,
                accentColor = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Daftar Baris Lirik untuk Dipilih
            Text(
                text = "PILIH BARIS LIRIK (MAKS. 4)",
                style = KanaTheme.typography.caption.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .border(1.dp, KanaTheme.colors.outline, RoundedCornerShape(14.dp))
            ) {
                itemsIndexed(lines) { index, line ->
                    val isSelected = selectedLineIndices.contains(index)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isSelected) {
                                    selectedLineIndices = selectedLineIndices - index
                                } else if (selectedLineIndices.size < 4) {
                                    selectedLineIndices = selectedLineIndices + index
                                } else {
                                    Toast.makeText(context, "Maksimal 4 baris lirik", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .background(if (isSelected) accentColor.copy(alpha = 0.15f) else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) accentColor else Color.Transparent)
                                .border(1.5.dp, if (isSelected) accentColor else KanaTheme.colors.outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = line.text,
                            style = KanaTheme.typography.body.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) accentColor else KanaTheme.colors.onBackground,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action Buttons (Salin Teks & Bagikan Gambar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val textToCopy = if (selectedLinesText.isNotEmpty()) {
                            selectedLinesText.joinToString("\n") + "\n\n— \"$songTitle\" oleh $songArtist (Kana Music)"
                        } else {
                            ""
                        }
                        if (textToCopy.isNotBlank()) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Lirik Lagu", textToCopy))
                            Toast.makeText(context, "Lirik berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, KanaTheme.colors.outline)
                ) {
                    Text(
                        text = "Salin Teks",
                        color = KanaTheme.colors.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        if (selectedLinesText.isEmpty()) {
                            Toast.makeText(context, "Pilih setidaknya 1 baris lirik", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        scope.launch {
                            val bitmap = withContext(Dispatchers.Default) {
                                generateLyricsCardBitmap(
                                    context = context,
                                    style = selectedCardStyle,
                                    lines = selectedLinesText,
                                    songTitle = songTitle ?: "Tanpa Judul",
                                    songArtist = songArtist ?: "Artis Tidak Dikenal",
                                    coverBitmap = coverBitmap,
                                    accentColor = accentColor
                                )
                            }
                            shareBitmap(context, bitmap, songTitle ?: "Lirik Lagu")
                        }
                    },
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bagikan Gambar",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun LyricsCardPreview(
    style: LyricsCardStyle,
    selectedLines: List<String>,
    songTitle: String,
    songArtist: String,
    coverBitmap: Bitmap?,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val isLight = style.isLight

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(style.bgColors))
            .border(
                1.dp,
                if (isLight) Color(0x1F000000) else Color(0x2EFFFFFF),
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Card Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_music_note),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Kana Music • Lossless",
                    style = KanaTheme.typography.caption.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLight) Color(0xFF6E5E52) else accentColor
                    )
                )
            }

            // Lyrics Text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (selectedLines.isNotEmpty()) {
                    selectedLines.forEach { line ->
                        Text(
                            text = "“$line”",
                            style = KanaTheme.typography.titleItem.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLight) Color(0xFF2C241E) else Color.White
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "Pilih baris lirik di bawah untuk membuat kartu kutipan...",
                        style = KanaTheme.typography.body.copy(
                            color = if (isLight) Color(0x992C241E) else Color(0x99FFFFFF),
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    )
                }
            }

            // Footer Track Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (coverBitmap != null) {
                    Image(
                        bitmap = coverBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_album),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = songTitle,
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isLight) Color(0xFF1A1C24) else Color.White
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = songArtist,
                        style = KanaTheme.typography.caption.copy(
                            fontSize = 11.sp,
                            color = if (isLight) Color(0xFF78695E) else Color(0x99FFFFFF)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun generateLyricsCardBitmap(
    context: Context,
    style: LyricsCardStyle,
    lines: List<String>,
    songTitle: String,
    songArtist: String,
    coverBitmap: Bitmap?,
    accentColor: Color
): Bitmap {
    val width = 1080
    val height = 1440
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val isLight = style.isLight

    // 1. Draw Background Gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            style.bgColors.first().hashCode(),
            style.bgColors.last().hashCode(),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // 2. Draw Elegant Inner Glass Card
    val cardPadding = 72f
    val cardRect = RectF(cardPadding, cardPadding, width - cardPadding, height - cardPadding)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLight) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#1AFFFFFF")
        this.style = Paint.Style.FILL
    }
    canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLight) android.graphics.Color.parseColor("#22000000") else android.graphics.Color.parseColor("#33FFFFFF")
        this.style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawRoundRect(cardRect, 48f, 48f, strokePaint)

    // 3. Draw Brand Badge
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLight) android.graphics.Color.parseColor("#78695E") else accentColor.hashCode()
        textSize = 38f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("KANA MUSIC • LOSSLESS AUDIO", cardPadding + 64f, cardPadding + 110f, badgePaint)

    // 4. Draw Lyric Lines
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLight) android.graphics.Color.parseColor("#1A1C24") else android.graphics.Color.WHITE
        textSize = 58f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
    }

    var textY = cardPadding + 320f
    val maxTextWidth = width - (cardPadding * 2f) - 128f

    lines.take(4).forEach { line ->
        val quoteText = "“$line”"
        val bounds = Rect()
        textPaint.getTextBounds(quoteText, 0, quoteText.length, bounds)

        // Simple text wrap if needed
        if (bounds.width() > maxTextWidth) {
            val words = quoteText.split(" ")
            var linePart = ""
            for (w in words) {
                val candidate = if (linePart.isEmpty()) w else "$linePart $w"
                val b = Rect()
                textPaint.getTextBounds(candidate, 0, candidate.length, b)
                if (b.width() > maxTextWidth) {
                    canvas.drawText(linePart, cardPadding + 64f, textY, textPaint)
                    textY += 88f
                    linePart = w
                } else {
                    linePart = candidate
                }
            }
            if (linePart.isNotEmpty()) {
                canvas.drawText(linePart, cardPadding + 64f, textY, textPaint)
                textY += 120f
            }
        } else {
            canvas.drawText(quoteText, cardPadding + 64f, textY, textPaint)
            textY += 120f
        }
    }

    // 5. Draw Footer (Cover Art + Title + Artist)
    val footerBottomY = height - cardPadding - 80f
    val thumbSize = 130f
    val thumbRect = RectF(cardPadding + 64f, footerBottomY - thumbSize, cardPadding + 64f + thumbSize, footerBottomY)

    if (coverBitmap != null) {
        val scaledBitmap = Bitmap.createScaledBitmap(coverBitmap, thumbSize.toInt(), thumbSize.toInt(), true)
        val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(scaledBitmap, thumbRect.left, thumbRect.top, thumbPaint)
        if (scaledBitmap != coverBitmap) {
            scaledBitmap.recycle()
        }
    } else {
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor.hashCode()
        }
        canvas.drawRoundRect(thumbRect, 24f, 24f, placeholderPaint)
    }

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLight) android.graphics.Color.parseColor("#1A1C24") else android.graphics.Color.WHITE
        textSize = 46f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLight) android.graphics.Color.parseColor("#78695E") else android.graphics.Color.parseColor("#99FFFFFF")
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    canvas.drawText(songTitle, thumbRect.right + 36f, footerBottomY - 72f, titlePaint)
    canvas.drawText(songArtist, thumbRect.right + 36f, footerBottomY - 18f, artistPaint)

    return bitmap
}

private fun shareBitmap(context: Context, bitmap: Bitmap, title: String) {
    try {
        val cachePath = File(context.cacheDir, "shared_images")
        if (!cachePath.exists()) {
            cachePath.mkdirs()
        } else {
            // Bersihkan file kartu lirik sementara sebelumnya agar cache tidak menumpuk
            cachePath.listFiles { f -> f.name.startsWith("lyrics_card_") }?.forEach { oldFile ->
                try { oldFile.delete() } catch (_: Exception) {}
            }
        }
        val file = File(cachePath, "lyrics_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }

        val contentUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, "Kutipan lirik dari \"$title\" via Kana Music")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Bagikan Kartu Lirik").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal membagikan gambar: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
