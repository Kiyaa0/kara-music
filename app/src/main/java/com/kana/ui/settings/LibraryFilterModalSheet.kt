package com.kana.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.ui.theme.KanaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryFilterModalSheet(
    minDurationSeconds: Int,
    isFolderBlacklistEnabled: Boolean,
    blacklistedFolders: Set<String>,
    availableFolders: Map<String, Int> = emptyMap(),
    onMinDurationChange: (Int) -> Unit,
    onFolderBlacklistToggle: (Boolean) -> Unit,
    onToggleFolder: (String) -> Unit,
    onAddCustomFolder: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: Exception) {}

            val folderName = extractFolderNameFromTreeUri(uri)
            if (folderName.isNotBlank()) {
                onAddCustomFolder(folderName)
                if (!blacklistedFolders.contains(folderName)) {
                    onToggleFolder(folderName)
                }
                Toast.makeText(context, "Folder \"$folderName\" ditambahkan ke blacklist", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val defaultOptions = remember {
        listOf(
            "WhatsApp Audio",
            "WhatsApp Voice Notes",
            "Recordings",
            "Voice Recorder",
            "Ringtones",
            "Notifications",
            "Alarms"
        )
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
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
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
                        text = "Filter Pustaka Musik",
                        style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold,
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = "Saring file audio yang tidak diinginkan",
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

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. FILTER DURASI MINIMAL
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(KanaTheme.colors.surfaceElevated)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Durasi Minimum Lagu",
                            style = KanaTheme.typography.titleItem.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.Bold,
                            color = KanaTheme.colors.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Abaikan audio pendek seperti voice notes, klip rekaman, atau nada dering.",
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DurationOptionChip(
                                label = "Semua (0s)",
                                isSelected = minDurationSeconds == 0,
                                onClick = { onMinDurationChange(0) },
                                modifier = Modifier.weight(1f)
                            )
                            DurationOptionChip(
                                label = "> 30 Detik",
                                isSelected = minDurationSeconds == 30,
                                onClick = { onMinDurationChange(30) },
                                modifier = Modifier.weight(1f)
                            )
                            DurationOptionChip(
                                label = "> 60 Detik",
                                isSelected = minDurationSeconds == 60,
                                onClick = { onMinDurationChange(60) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 2. BLACKLIST FOLDER
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(KanaTheme.colors.surfaceElevated)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Abaikan Folder (Blacklist)",
                                    style = KanaTheme.typography.titleItem.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = KanaTheme.colors.onBackground
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Sembunyikan folder audio rekaman, WhatsApp, dll.",
                                    style = KanaTheme.typography.caption,
                                    color = KanaTheme.colors.onSurfaceVariant
                                )
                            }

                            Switch(
                                checked = isFolderBlacklistEnabled,
                                onCheckedChange = onFolderBlacklistToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = KanaTheme.colors.accent,
                                    uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                                    uncheckedTrackColor = KanaTheme.colors.surface
                                )
                            )
                        }

                        if (isFolderBlacklistEnabled) {
                            Spacer(modifier = Modifier.height(16.dp))

                            // Tombol Buka Folder di HP (SAF Directory Picker)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KanaTheme.colors.accent.copy(alpha = 0.12f))
                                    .clickable { folderPickerLauncher.launch(null) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(KanaTheme.colors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_browse),
                                        contentDescription = "Buka Folder di HP",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Buka Folder di HP",
                                        style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = KanaTheme.colors.accent
                                    )
                                    Text(
                                        text = "Pilih folder dari penyimpanan perangkat",
                                        style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                                        color = KanaTheme.colors.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    tint = KanaTheme.colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Pilih Folder untuk Diabaikan:",
                                style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = KanaTheme.colors.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Centang folder yang ingin disembunyikan dari pustaka musik.",
                                style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                                color = KanaTheme.colors.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            val allFolderNames = remember(availableFolders, blacklistedFolders) {
                                val union = (availableFolders.keys + blacklistedFolders + defaultOptions).filter { it.isNotBlank() }.distinct()
                                union.sortedWith(
                                    compareByDescending<String> { blacklistedFolders.contains(it) }
                                        .thenByDescending { availableFolders.containsKey(it) }
                                        .thenBy { it.lowercase() }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                allFolderNames.forEach { folderName ->
                                    val isChecked = blacklistedFolders.contains(folderName)
                                    val songCount = availableFolders[folderName]

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isChecked) KanaTheme.colors.accent.copy(alpha = 0.08f)
                                                else KanaTheme.colors.surface
                                            )
                                            .clickable { onToggleFolder(folderName) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { onToggleFolder(folderName) },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = KanaTheme.colors.accent,
                                                uncheckedColor = KanaTheme.colors.onSurfaceVariant,
                                                checkmarkColor = Color.White
                                            ),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_folder),
                                            contentDescription = null,
                                            tint = if (isChecked) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = folderName,
                                                style = KanaTheme.typography.body.copy(fontSize = 13.5.sp),
                                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isChecked) KanaTheme.colors.onBackground else KanaTheme.colors.onSurfaceVariant
                                            )
                                            val info = when {
                                                isChecked && songCount != null -> "$songCount lagu • Diabaikan"
                                                isChecked -> "Diabaikan"
                                                songCount != null -> "$songCount lagu"
                                                else -> "0 lagu"
                                            }
                                            Text(
                                                text = info,
                                                style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                                                color = if (isChecked) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun extractFolderNameFromTreeUri(uri: Uri): String {
    try {
        if (DocumentsContract.isTreeUri(uri)) {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val rawPath = if (docId.contains(':')) docId.substringAfter(':') else docId
            val clean = rawPath.trimEnd('/').substringAfterLast('/')
            if (clean.isNotBlank()) return clean
            if (rawPath.isNotBlank()) return rawPath
        }
    } catch (_: Exception) {}

    val lastSeg = uri.lastPathSegment ?: ""
    val decoded = Uri.decode(lastSeg)
    val pathPart = if (decoded.contains(':')) decoded.substringAfter(':') else decoded
    val clean = pathPart.trimEnd('/').substringAfterLast('/')
    return if (clean.isNotBlank()) clean else decoded
}

@Composable
private fun DurationOptionChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) KanaTheme.colors.accent.copy(alpha = 0.20f)
                else KanaTheme.colors.surface
            )
            .border(
                width = if (isSelected) 1.5.dp else 0.5.dp,
                color = if (isSelected) KanaTheme.colors.accent else KanaTheme.colors.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) KanaTheme.colors.accent else KanaTheme.colors.onBackground
        )
    }
}
