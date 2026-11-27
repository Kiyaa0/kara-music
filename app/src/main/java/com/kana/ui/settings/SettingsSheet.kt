package com.kana.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.kana.audio.OutputState
import com.kana.audio.dsp.EqController
import com.kana.R
import com.kana.settings.AccentPreset
import com.kana.settings.AppLanguage
import com.kana.settings.AppearanceMode
import com.kana.settings.CornerStyle
import com.kana.settings.EqDspSettings
import com.kana.settings.MiniPlayerStyle
import com.kana.settings.NowPlayingCoverStyle
import com.kana.settings.ReplayGainMode
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline

enum class SettingsSubScreen {
    MAIN,
    APPEARANCE,
    AUDIO_PLAYBACK,
    EQUALIZER
}

/**
 * Full-page Settings screen displayed when the Settings tab is selected in the bottom navigation.
 */
@Composable
fun SettingsView(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    directOutputEnabled: Boolean = true,
    onToggleDirectOutput: (Boolean) -> Unit = {},
    minDurationSeconds: Int = 0,
    isFolderBlacklistEnabled: Boolean = true,
    onOpenFilterSheet: () -> Unit = {},
    onOpenTagEditor: () -> Unit = {},
    sleepTimerRemainingSeconds: Long? = null,
    sleepTimerTotalMinutes: Int? = null,
    onSetSleepTimer: (Int) -> Unit = {},
    onAddSleepTimerMinutes: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    fullCoverArtEnabled: Boolean = false,
    onToggleFullCoverArt: (Boolean) -> Unit = {},
    audioVisualizerEnabled: Boolean = true,
    onToggleAudioVisualizer: (Boolean) -> Unit = {},
    isGlassEnabled: Boolean = false,
    onToggleGlass: (Boolean) -> Unit = {},
    accentPreset: AccentPreset = AccentPreset.DYNAMIC,
    onAccentPresetSelected: (AccentPreset) -> Unit = {},
    miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.BANNER,
    onMiniPlayerStyleSelected: (MiniPlayerStyle) -> Unit = {},
    nowPlayingCoverStyle: NowPlayingCoverStyle = NowPlayingCoverStyle.CARD,
    onNowPlayingCoverStyleSelected: (NowPlayingCoverStyle) -> Unit = {},
    cornerStyle: CornerStyle = CornerStyle.ROUNDED_PILL,
    onCornerStyleSelected: (CornerStyle) -> Unit = {},
    currentSongAccent: Color = KanaTheme.colors.accent,
    crossfadeEnabled: Boolean = false,
    onToggleCrossfade: (Boolean) -> Unit = {},
    crossfadeDurationSeconds: Int = 4,
    onChangeCrossfadeDuration: (Int) -> Unit = {},
    gaplessEnabled: Boolean = true,
    onToggleGapless: (Boolean) -> Unit = {},
    replayGainEnabled: Boolean = false,
    onToggleReplayGain: (Boolean) -> Unit = {},
    replayGainMode: ReplayGainMode = ReplayGainMode.TRACK,
    onSelectReplayGainMode: (ReplayGainMode) -> Unit = {},
    replayGainPreAmpDb: Float = 0f,
    onChangeReplayGainPreAmpDb: (Float) -> Unit = {},
    replayGainPreventClipping: Boolean = true,
    onTogglePreventClipping: (Boolean) -> Unit = {},
    eqSettings: EqDspSettings = EqDspSettings(),
    onUpdateEqSettings: ((EqDspSettings) -> EqDspSettings) -> Unit = {},
    onResetEqSettings: () -> Unit = {},
    eqController: EqController? = null,
    outputState: OutputState? = null,
    onOpenOutputSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showTopInfoSheet by remember { mutableStateOf(false) }
    var currentSubScreen by remember { mutableStateOf(SettingsSubScreen.MAIN) }

    BackHandler(enabled = currentSubScreen != SettingsSubScreen.MAIN) {
        currentSubScreen = SettingsSubScreen.MAIN
    }

    AnimatedContent(
        targetState = currentSubScreen,
        label = "SettingsScreenTransition"
    ) { subScreen ->
        when (subScreen) {
            SettingsSubScreen.MAIN -> {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 16.dp,
                        bottom = KanaTheme.spacing.bottomListScrollPadding,
                        start = 16.dp,
                        end = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // Top header with title and info button (matching clean settings style)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings),
                                style = KanaTheme.typography.titleScreen.copy(
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = KanaTheme.colors.onBackground
                            )

                            val isLight = KanaTheme.colors.isLight
                            val isKawaii = KanaTheme.isKawaiiPop
                            IconButton(
                                onClick = { showTopInfoSheet = true },
                                modifier = Modifier
                                    .then(if (isKawaii) Modifier.padding(end = 2.dp, bottom = 2.dp) else Modifier)
                                    .size(38.dp)
                                    .then(
                                        when {
                                            isKawaii -> Modifier.stickerOutline(
                                                shape = CircleShape,
                                                fill = BerryPopTokens.Paper,
                                                strokeWidth = 2.dp,
                                                shadowOffset = 2.dp,
                                                outlineColor = BerryPopTokens.Ink,
                                                shadowColor = BerryPopTokens.Ink
                                            )
                                            isGlassEnabled -> Modifier
                                                .border(
                                                    BorderStroke(
                                                        1.dp,
                                                        Color.White.copy(alpha = if (isLight) 0.85f else 0.25f)
                                                    ),
                                                    CircleShape
                                                )
                                                .clip(CircleShape)
                                                .background(
                                                    if (isLight) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)
                                                )
                                            else -> Modifier
                                                .clip(CircleShape)
                                                .background(KanaTheme.colors.surfaceElevated)
                                        }
                                    )
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_info),
                                    contentDescription = "Settings Info",
                                    tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    item {
                        CompositionLocalProvider(LocalIsGlassSettings provides isGlassEnabled) {
                            SettingsContent(
                                currentMode = currentMode,
                                onModeSelected = onModeSelected,
                                currentLanguage = currentLanguage,
                                onLanguageSelected = onLanguageSelected,
                                directOutputEnabled = directOutputEnabled,
                                onToggleDirectOutput = onToggleDirectOutput,
                                minDurationSeconds = minDurationSeconds,
                                isFolderBlacklistEnabled = isFolderBlacklistEnabled,
                                onOpenFilterSheet = onOpenFilterSheet,
                                onOpenTagEditor = onOpenTagEditor,
                                sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                                sleepTimerTotalMinutes = sleepTimerTotalMinutes,
                                onSetSleepTimer = onSetSleepTimer,
                                onAddSleepTimerMinutes = onAddSleepTimerMinutes,
                                onCancelSleepTimer = onCancelSleepTimer,
                                fullCoverArtEnabled = fullCoverArtEnabled,
                                onToggleFullCoverArt = onToggleFullCoverArt,
                                audioVisualizerEnabled = audioVisualizerEnabled,
                                onToggleAudioVisualizer = onToggleAudioVisualizer,
                                isGlassEnabled = isGlassEnabled,
                                onToggleGlass = onToggleGlass,
                                onOpenAppearanceMenu = { currentSubScreen = SettingsSubScreen.APPEARANCE },
                                onOpenAudioPlaybackMenu = { currentSubScreen = SettingsSubScreen.AUDIO_PLAYBACK },
                                onOpenEqualizerMenu = { currentSubScreen = SettingsSubScreen.EQUALIZER },
                                eqSettings = eqSettings,
                                outputState = outputState,
                                onOpenOutputSheet = onOpenOutputSheet
                            )
                        }
                    }
                }
            }

            SettingsSubScreen.APPEARANCE -> {
                AppearanceMenuView(
                    currentMode = currentMode,
                    onModeSelected = onModeSelected,
                    isGlassEnabled = isGlassEnabled,
                    onToggleGlass = onToggleGlass,
                    accentPreset = accentPreset,
                    onAccentPresetSelected = onAccentPresetSelected,
                    miniPlayerStyle = miniPlayerStyle,
                    onMiniPlayerStyleSelected = onMiniPlayerStyleSelected,
                    nowPlayingCoverStyle = nowPlayingCoverStyle,
                    onNowPlayingCoverStyleSelected = onNowPlayingCoverStyleSelected,
                    cornerStyle = cornerStyle,
                    onCornerStyleSelected = onCornerStyleSelected,
                    fullCoverArtEnabled = fullCoverArtEnabled,
                    onToggleFullCoverArt = onToggleFullCoverArt,
                    audioVisualizerEnabled = audioVisualizerEnabled,
                    onToggleAudioVisualizer = onToggleAudioVisualizer,
                    currentSongAccent = currentSongAccent,
                    onBackClick = { currentSubScreen = SettingsSubScreen.MAIN },
                    modifier = modifier
                )
            }
            SettingsSubScreen.AUDIO_PLAYBACK -> {
                AudioPlaybackMenuView(
                    crossfadeEnabled = crossfadeEnabled,
                    onToggleCrossfade = onToggleCrossfade,
                    crossfadeDurationSeconds = crossfadeDurationSeconds,
                    onChangeCrossfadeDuration = onChangeCrossfadeDuration,
                    gaplessEnabled = gaplessEnabled,
                    onToggleGapless = onToggleGapless,
                    replayGainEnabled = replayGainEnabled,
                    onToggleReplayGain = onToggleReplayGain,
                    replayGainMode = replayGainMode,
                    onSelectReplayGainMode = onSelectReplayGainMode,
                    replayGainPreAmpDb = replayGainPreAmpDb,
                    onChangeReplayGainPreAmpDb = onChangeReplayGainPreAmpDb,
                    replayGainPreventClipping = replayGainPreventClipping,
                    onTogglePreventClipping = onTogglePreventClipping,
                    onBackClick = { currentSubScreen = SettingsSubScreen.MAIN },
                    isGlassEnabled = isGlassEnabled,
                    modifier = modifier
                )
            }
            SettingsSubScreen.EQUALIZER -> {
                EqualizerMenuView(
                    eqSettings = eqSettings,
                    onUpdateEqSettings = onUpdateEqSettings,
                    onResetEqSettings = onResetEqSettings,
                    onBackClick = { currentSubScreen = SettingsSubScreen.MAIN },
                    eqController = eqController,
                    isGlassEnabled = isGlassEnabled,
                    modifier = modifier
                )
            }
        }
    }

    if (showTopInfoSheet) {
        AboutModalSheet(onDismissRequest = { showTopInfoSheet = false })
    }
}

/**
 * Bottom Sheet modal wrapper for Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    directOutputEnabled: Boolean = true,
    onToggleDirectOutput: (Boolean) -> Unit = {},
    minDurationSeconds: Int = 0,
    isFolderBlacklistEnabled: Boolean = true,
    onOpenFilterSheet: () -> Unit = {},
    onOpenTagEditor: () -> Unit = {},
    sleepTimerRemainingSeconds: Long? = null,
    sleepTimerTotalMinutes: Int? = null,
    onSetSleepTimer: (Int) -> Unit = {},
    onAddSleepTimerMinutes: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    fullCoverArtEnabled: Boolean = false,
    onToggleFullCoverArt: (Boolean) -> Unit = {},
    audioVisualizerEnabled: Boolean = true,
    onToggleAudioVisualizer: (Boolean) -> Unit = {},
    isGlassEnabled: Boolean = false,
    onToggleGlass: (Boolean) -> Unit = {},
    accentPreset: AccentPreset = AccentPreset.DYNAMIC,
    onAccentPresetSelected: (AccentPreset) -> Unit = {},
    miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.BANNER,
    onMiniPlayerStyleSelected: (MiniPlayerStyle) -> Unit = {},
    nowPlayingCoverStyle: NowPlayingCoverStyle = NowPlayingCoverStyle.CARD,
    onNowPlayingCoverStyleSelected: (NowPlayingCoverStyle) -> Unit = {},
    cornerStyle: CornerStyle = CornerStyle.ROUNDED_PILL,
    onCornerStyleSelected: (CornerStyle) -> Unit = {},
    currentSongAccent: Color = KanaTheme.colors.accent,
    crossfadeEnabled: Boolean = false,
    onToggleCrossfade: (Boolean) -> Unit = {},
    crossfadeDurationSeconds: Int = 4,
    onChangeCrossfadeDuration: (Int) -> Unit = {},
    gaplessEnabled: Boolean = true,
    onToggleGapless: (Boolean) -> Unit = {},
    replayGainEnabled: Boolean = false,
    onToggleReplayGain: (Boolean) -> Unit = {},
    replayGainMode: ReplayGainMode = ReplayGainMode.TRACK,
    onSelectReplayGainMode: (ReplayGainMode) -> Unit = {},
    replayGainPreAmpDb: Float = 0f,
    onChangeReplayGainPreAmpDb: (Float) -> Unit = {},
    replayGainPreventClipping: Boolean = true,
    onTogglePreventClipping: (Boolean) -> Unit = {},
    eqSettings: EqDspSettings = EqDspSettings(),
    onUpdateEqSettings: ((EqDspSettings) -> EqDspSettings) -> Unit = {},
    onResetEqSettings: () -> Unit = {},
    eqController: EqController? = null,
    outputState: OutputState? = null,
    onOpenOutputSheet: (() -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentSubScreen by remember { mutableStateOf(SettingsSubScreen.MAIN) }

    BackHandler(enabled = currentSubScreen != SettingsSubScreen.MAIN) {
        currentSubScreen = SettingsSubScreen.MAIN
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = if (KanaTheme.isKawaiiPop) BerryPopTokens.Paper else KanaTheme.colors.background,
        contentColor = KanaTheme.colors.onBackground
    ) {
        AnimatedContent(
            targetState = currentSubScreen,
            label = "SettingsSheetScreenTransition"
        ) { subScreen ->
            when (subScreen) {
                SettingsSubScreen.MAIN -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 32.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings),
                            style = KanaTheme.typography.titleScreen,
                            color = KanaTheme.colors.onBackground,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        CompositionLocalProvider(LocalIsGlassSettings provides isGlassEnabled) {
                            SettingsContent(
                                currentMode = currentMode,
                                onModeSelected = onModeSelected,
                                currentLanguage = currentLanguage,
                                onLanguageSelected = onLanguageSelected,
                                directOutputEnabled = directOutputEnabled,
                                onToggleDirectOutput = onToggleDirectOutput,
                                minDurationSeconds = minDurationSeconds,
                                isFolderBlacklistEnabled = isFolderBlacklistEnabled,
                                onOpenFilterSheet = onOpenFilterSheet,
                                onOpenTagEditor = onOpenTagEditor,
                                sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                                sleepTimerTotalMinutes = sleepTimerTotalMinutes,
                                onSetSleepTimer = onSetSleepTimer,
                                onAddSleepTimerMinutes = onAddSleepTimerMinutes,
                                onCancelSleepTimer = onCancelSleepTimer,
                                fullCoverArtEnabled = fullCoverArtEnabled,
                                onToggleFullCoverArt = onToggleFullCoverArt,
                                audioVisualizerEnabled = audioVisualizerEnabled,
                                onToggleAudioVisualizer = onToggleAudioVisualizer,
                                isGlassEnabled = isGlassEnabled,
                                onToggleGlass = onToggleGlass,
                                onOpenAppearanceMenu = { currentSubScreen = SettingsSubScreen.APPEARANCE },
                                onOpenAudioPlaybackMenu = { currentSubScreen = SettingsSubScreen.AUDIO_PLAYBACK },
                                onOpenEqualizerMenu = { currentSubScreen = SettingsSubScreen.EQUALIZER },
                                eqSettings = eqSettings,
                                outputState = outputState,
                                onOpenOutputSheet = onOpenOutputSheet
                            )
                        }
                    }
                }
                SettingsSubScreen.APPEARANCE -> {
                    AppearanceMenuView(
                        currentMode = currentMode,
                        onModeSelected = onModeSelected,
                        isGlassEnabled = isGlassEnabled,
                        onToggleGlass = onToggleGlass,
                        accentPreset = accentPreset,
                        onAccentPresetSelected = onAccentPresetSelected,
                        miniPlayerStyle = miniPlayerStyle,
                        onMiniPlayerStyleSelected = onMiniPlayerStyleSelected,
                        nowPlayingCoverStyle = nowPlayingCoverStyle,
                        onNowPlayingCoverStyleSelected = onNowPlayingCoverStyleSelected,
                        cornerStyle = cornerStyle,
                        onCornerStyleSelected = onCornerStyleSelected,
                        fullCoverArtEnabled = fullCoverArtEnabled,
                        onToggleFullCoverArt = onToggleFullCoverArt,
                        audioVisualizerEnabled = audioVisualizerEnabled,
                        onToggleAudioVisualizer = onToggleAudioVisualizer,
                        currentSongAccent = currentSongAccent,
                        onBackClick = { currentSubScreen = SettingsSubScreen.MAIN },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp)
                    )
                }
                SettingsSubScreen.AUDIO_PLAYBACK -> {
                    AudioPlaybackMenuView(
                        crossfadeEnabled = crossfadeEnabled,
                        onToggleCrossfade = onToggleCrossfade,
                        crossfadeDurationSeconds = crossfadeDurationSeconds,
                        onChangeCrossfadeDuration = onChangeCrossfadeDuration,
                        gaplessEnabled = gaplessEnabled,
                        onToggleGapless = onToggleGapless,
                        replayGainEnabled = replayGainEnabled,
                        onToggleReplayGain = onToggleReplayGain,
                        replayGainMode = replayGainMode,
                        onSelectReplayGainMode = onSelectReplayGainMode,
                        replayGainPreAmpDb = replayGainPreAmpDb,
                        onChangeReplayGainPreAmpDb = onChangeReplayGainPreAmpDb,
                        replayGainPreventClipping = replayGainPreventClipping,
                        onTogglePreventClipping = onTogglePreventClipping,
                        onBackClick = { currentSubScreen = SettingsSubScreen.MAIN },
                        isGlassEnabled = isGlassEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp)
                    )
                }
                SettingsSubScreen.EQUALIZER -> {
                    EqualizerMenuView(
                        eqSettings = eqSettings,
                        onUpdateEqSettings = onUpdateEqSettings,
                        onResetEqSettings = onResetEqSettings,
                        onBackClick = { currentSubScreen = SettingsSubScreen.MAIN },
                        eqController = eqController,
                        isGlassEnabled = isGlassEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp)
                    )
                }
            }
        }
    }
}
