package com.kana.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.ui.theme.KanaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaTheme.spacing.screenHorizontalSheet)
                .padding(bottom = KanaTheme.spacing.s32)
        ) {
            Text(
                text = "Profile",
                style = KanaTheme.typography.titleScreen,
                color = KanaTheme.colors.onBackground
            )

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

            // User Info Header Card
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
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_person),
                        contentDescription = "Profile Avatar",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = "Rizki",
                        style = KanaTheme.typography.titleItem,
                        color = KanaTheme.colors.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Kana Bit-Perfect Listener",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s16))

            // Placeholder for User to add details later
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KanaTheme.colors.surfaceElevated.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Profile settings and user details can be added here.",
                    style = KanaTheme.typography.body,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }
    }
}
