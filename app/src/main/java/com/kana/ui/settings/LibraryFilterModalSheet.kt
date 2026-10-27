package com.kana.ui.settings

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.settings.SettingsRepository
import com.kana.ui.theme.KanaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryFilterModalSheet(
    minDurationSeconds: Int,
    isFolderBlacklistEnabled: Boolean,
    blacklistedFolders: Set<String>,
    onMinDurationChange: (Int) -> Unit,
    onFolderBlacklistToggle: (Boolean) -> Unit,
    onToggleFolder: (String) -> Unit,
    onAddCustomFolder: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customFolderInput by remember { mutableStateOf("") }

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
                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Folder yang Diabaikan:",
                                style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = KanaTheme.colors.onBackground
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Combine default options and any custom added ones
                            val allFolderNames = (defaultOptions + blacklistedFolders).distinct()

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                allFolderNames.forEach { folderName ->
                                    val isChecked = blacklistedFolders.contains(folderName)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onToggleFolder(folderName) }
                                            .padding(vertical = 4.dp, horizontal = 6.dp),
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
                                        Text(
                                            text = folderName,
                                            style = KanaTheme.typography.body.copy(fontSize = 14.sp),
                                            color = if (isChecked) KanaTheme.colors.onBackground else KanaTheme.colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Add custom folder input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customFolderInput,
                                    onValueChange = { customFolderInput = it },
                                    placeholder = { Text("Nama folder lain...", fontSize = 13.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = KanaTheme.colors.accent,
                                        unfocusedBorderColor = KanaTheme.colors.outline,
                                        focusedTextColor = KanaTheme.colors.onBackground,
                                        unfocusedTextColor = KanaTheme.colors.onBackground
                                    )
                                )

                                Button(
                                    onClick = {
                                        if (customFolderInput.isNotBlank()) {
                                            onAddCustomFolder(customFolderInput.trim())
                                            customFolderInput = ""
                                        }
                                    },
                                    enabled = customFolderInput.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KanaTheme.colors.accent,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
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
