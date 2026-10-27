package com.kana.ui.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
import com.kana.ui.theme.KanaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagEditorModalSheet(
    initialSong: Song? = null,
    allSongs: List<Song> = emptyList(),
    thumbnailLoader: ThumbnailLoader?,
    onSaveMetadata: (Song, String, String, String, String, String, Uri?) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var currentSong by remember(initialSong) { mutableStateOf(initialSong) }
    var searchQuery by remember { mutableStateOf("") }

    var editTitle by remember(currentSong) { mutableStateOf(currentSong?.title ?: "") }
    var editArtist by remember(currentSong) { mutableStateOf(currentSong?.artist ?: "") }
    var editAlbum by remember(currentSong) { mutableStateOf(currentSong?.album ?: "") }
    var editYear by remember(currentSong) { mutableStateOf(currentSong?.year ?: "") }
    var editGenre by remember(currentSong) { mutableStateOf(currentSong?.genre ?: "") }

    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var pickedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedImageUri = uri
            scope.launch(Dispatchers.IO) {
                val bmp = decodeSampledBitmap(context, uri, maxDimension = 1024)
                withContext(Dispatchers.Main) {
                    pickedImageBitmap = bmp
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Editor Tag & Cover Art",
                        style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold,
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = if (currentSong != null) "Edit metadata dan sematkan cover" else "Pilih lagu yang ingin diedit",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.surfaceElevated)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Tutup",
                        tint = KanaTheme.colors.onBackground,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (currentSong == null) {
                // SONG SELECTOR LIST (when opened from Settings without pre-selected song)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari lagu berdasarkan judul/artis...", fontSize = 14.sp) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_search),
                            contentDescription = null,
                            tint = KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KanaTheme.colors.accent,
                        unfocusedBorderColor = KanaTheme.colors.outline,
                        focusedTextColor = KanaTheme.colors.onBackground,
                        unfocusedTextColor = KanaTheme.colors.onBackground
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                val filteredSongs = remember(searchQuery, allSongs) {
                    if (searchQuery.isBlank()) allSongs
                    else allSongs.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.artist.contains(searchQuery, ignoreCase = true)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredSongs) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    currentSong = s
                                    pickedImageUri = null
                                    pickedImageBitmap = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(
                                artworkUri = s.artworkUri ?: s.mediaUri,
                                thumbnailLoader = thumbnailLoader,
                                cornerRadius = 8.dp,
                                sizeDp = 44,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.title,
                                    style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
                                    color = KanaTheme.colors.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${s.artist} · ${s.album}",
                                    style = KanaTheme.typography.caption,
                                    color = KanaTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                // EDIT FORM
                val song = currentSong!!

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Cover Art Preview and Change Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(KanaTheme.colors.surfaceElevated)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(KanaTheme.colors.surface)
                                .border(1.dp, KanaTheme.colors.outline, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val pickedBmp = pickedImageBitmap
                            if (pickedBmp != null && !pickedBmp.isRecycled) {
                                Image(
                                    bitmap = pickedBmp.asImageBitmap(),
                                    contentDescription = "Cover Baru",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CoverArt(
                                    artworkUri = song.artworkUri ?: song.mediaUri,
                                    thumbnailLoader = thumbnailLoader,
                                    cornerRadius = 14.dp,
                                    sizeDp = 76,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pickedImageUri != null) "Cover Baru Dipilih" else "Cover Album",
                                style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (pickedImageUri != null) KanaTheme.colors.accent else KanaTheme.colors.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sematkan gambar JPG/PNG",
                                style = KanaTheme.typography.caption,
                                color = KanaTheme.colors.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { imagePickerLauncher.launch("image/*") },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KanaTheme.colors.accent,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Ganti Cover", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (initialSong == null) {
                            TextButton(onClick = { currentSong = null }) {
                                Text("Ganti Lagu", color = KanaTheme.colors.accent, fontSize = 12.sp)
                            }
                        }
                    }

                    // 2. Input Fields
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Title
                        TagInputField(
                            label = "Judul Lagu",
                            value = editTitle,
                            onValueChange = { editTitle = it }
                        )

                        // Artist
                        TagInputField(
                            label = "Artis",
                            value = editArtist,
                            onValueChange = { editArtist = it }
                        )

                        // Album
                        TagInputField(
                            label = "Album",
                            value = editAlbum,
                            onValueChange = { editAlbum = it }
                        )

                        // Year & Genre
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TagInputField(
                                label = "Tahun",
                                value = editYear,
                                onValueChange = { editYear = it },
                                modifier = Modifier.weight(1f)
                            )
                            TagInputField(
                                label = "Genre",
                                value = editGenre,
                                onValueChange = { editGenre = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 3. Save / Cancel Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismissRequest,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Batal", color = KanaTheme.colors.onBackground)
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    var savedArtworkUri: Uri? = null
                                    val toSaveBmp = pickedImageBitmap
                                    if (toSaveBmp != null && !toSaveBmp.isRecycled) {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
                                                val coverFile = File(coversDir, "cover_${song.id}_${System.currentTimeMillis()}.jpg")
                                                FileOutputStream(coverFile).use { out ->
                                                    toSaveBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                                                }
                                                val uri = Uri.fromFile(coverFile)
                                                savedArtworkUri = uri
                                                thumbnailLoader?.putBitmap(uri, toSaveBmp, sizeDp = 160)
                                                thumbnailLoader?.putBitmap(uri, toSaveBmp, sizeDp = 48)
                                                thumbnailLoader?.putBitmap(song.mediaUri, toSaveBmp, sizeDp = 160)
                                                thumbnailLoader?.putBitmap(song.mediaUri, toSaveBmp, sizeDp = 48)
                                            }
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }

                                    onSaveMetadata(
                                        song,
                                        editTitle.trim().ifEmpty { song.title },
                                        editArtist.trim().ifEmpty { song.artist },
                                        editAlbum.trim().ifEmpty { song.album },
                                        editYear.trim(),
                                        editGenre.trim().ifEmpty { song.genre },
                                        savedArtworkUri
                                    )

                                    Toast.makeText(context, "Metadata berhasil disimpan!", Toast.LENGTH_SHORT).show()
                                    onDismissRequest()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KanaTheme.colors.accent,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Simpan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = KanaTheme.colors.accent,
            unfocusedBorderColor = KanaTheme.colors.outline,
            focusedTextColor = KanaTheme.colors.onBackground,
            unfocusedTextColor = KanaTheme.colors.onBackground,
            focusedLabelColor = KanaTheme.colors.accent,
            unfocusedLabelColor = KanaTheme.colors.onSurfaceVariant
        )
    )
}

/**
 * Safely downsamples any chosen user image to avoid OutOfMemoryError and OpenGL texture size crashes.
 */
private fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int = 1024): Bitmap? {
    return try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.isEmpty()) return null

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

        var sampleSize = 1
        while (options.outWidth / sampleSize > maxDimension * 1.5 || options.outHeight / sampleSize > maxDimension * 1.5) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions) ?: return null

        if (decoded.width > maxDimension || decoded.height > maxDimension) {
            val scale = maxDimension.toFloat() / maxOf(decoded.width, decoded.height)
            val newWidth = (decoded.width * scale).toInt().coerceAtLeast(1)
            val newHeight = (decoded.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(decoded, newWidth, newHeight, true)
            if (scaled != decoded) {
                decoded.recycle()
            }
            scaled
        } else {
            decoded
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
