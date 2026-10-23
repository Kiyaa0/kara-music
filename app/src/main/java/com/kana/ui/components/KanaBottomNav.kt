package com.kana.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.ui.theme.KanaTheme

enum class MainNavTab(val titleRes: Int, val iconRes: Int) {
    LIBRARY(R.string.library, R.drawable.ic_library),
    ALBUMS(R.string.albums, R.drawable.ic_album),
    SONGS(R.string.songs, R.drawable.ic_music_note),
    SEARCH(R.string.search, R.drawable.ic_search)
}

@Composable
fun KanaBottomNav(
    selectedTab: MainNavTab,
    onTabSelected: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KanaTheme.colors.surface.copy(alpha = 0.96f))
            .navigationBarsPadding()
    ) {
        // Thin top divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(KanaTheme.colors.outline)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val tint = if (isSelected) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(tab) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = tab.iconRes),
                        contentDescription = stringResource(id = tab.titleRes),
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(id = tab.titleRes),
                        style = KanaTheme.typography.caption,
                        color = tint
                    )
                }
            }
        }
    }
}
