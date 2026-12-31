package com.nuvio.app.features.player.xr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtonStyle
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogOption
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.xr.XrCinemaDialogHost
import com.nuvio.app.core.xr.XrPinchGestureDetector
import com.nuvio.app.core.xr.XrScreenSizePreset
import com.nuvio.app.core.xr.XrSidePickerState
import com.nuvio.app.core.xr.XrStereoMode
import com.nuvio.app.core.xr.XrTheaterEnvironmentMode
import com.nuvio.app.features.player.GestureFeedbackState
import com.nuvio.app.features.player.PlayerChapter
import com.nuvio.app.features.player.PlayerPlaybackSnapshot
import com.nuvio.app.features.player.skip.NextEpisodeInfo
import com.nuvio.app.features.player.skip.SkipInterval
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_done
import nuvio.composeapp.generated.resources.xr_cinema_settings_title
import nuvio.composeapp.generated.resources.xr_default_stereo_title
import nuvio.composeapp.generated.resources.xr_detected_format
import nuvio.composeapp.generated.resources.xr_libmpv_3d_hint
import nuvio.composeapp.generated.resources.xr_screen_size_cinema
import nuvio.composeapp.generated.resources.xr_screen_size_compact
import nuvio.composeapp.generated.resources.xr_screen_size_imax
import nuvio.composeapp.generated.resources.xr_screen_size_standard
import nuvio.composeapp.generated.resources.xr_screen_size_title
import nuvio.composeapp.generated.resources.xr_spatial_audio_desc
import nuvio.composeapp.generated.resources.xr_spatial_audio_title
import nuvio.composeapp.generated.resources.xr_stereo_mode_auto
import nuvio.composeapp.generated.resources.xr_stereo_mode_auto_desc
import nuvio.composeapp.generated.resources.xr_stereo_mode_fsbs
import nuvio.composeapp.generated.resources.xr_stereo_mode_fsbs_desc
import nuvio.composeapp.generated.resources.xr_stereo_mode_ftb
import nuvio.composeapp.generated.resources.xr_stereo_mode_ftb_desc
import nuvio.composeapp.generated.resources.xr_stereo_mode_hsbs
import nuvio.composeapp.generated.resources.xr_stereo_mode_hsbs_desc
import nuvio.composeapp.generated.resources.xr_stereo_mode_htb
import nuvio.composeapp.generated.resources.xr_stereo_mode_htb_desc
import nuvio.composeapp.generated.resources.xr_stereo_mode_mono
import nuvio.composeapp.generated.resources.xr_stereo_mode_mono_desc
import nuvio.composeapp.generated.resources.xr_stereo_mode_mvhevc
import nuvio.composeapp.generated.resources.xr_stereo_mode_mvhevc_desc
import nuvio.composeapp.generated.resources.xr_switch_to_exoplayer
import nuvio.composeapp.generated.resources.xr_theater_mode_dark
import nuvio.composeapp.generated.resources.xr_theater_mode_dark_desc
import nuvio.composeapp.generated.resources.xr_theater_mode_dimmed
import nuvio.composeapp.generated.resources.xr_theater_mode_dimmed_desc
import nuvio.composeapp.generated.resources.xr_theater_mode_passthrough
import nuvio.composeapp.generated.resources.xr_theater_mode_passthrough_desc
import nuvio.composeapp.generated.resources.xr_theater_mode_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

internal data class XrCinemaUiState(
    val title: String,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val episodeTitle: String?,
    val playbackSnapshot: PlayerPlaybackSnapshot,
    val displayedPositionMs: Long,
    val showRemainingTime: Boolean,
    val controlsVisible: Boolean,
    val playerControlsLocked: Boolean,
    val lockedOverlayVisible: Boolean,
    val gestureFeedback: GestureFeedbackState?,
    /** The speed a pinch-and-hold plays at, or null when that is turned off. */
    val holdSpeed: Float?,
    val initialLoadCompleted: Boolean,
    val showOpeningOverlay: Boolean,
    val openingLoadingMessage: String?,
    val p2pInitialLoadingProgress: Float?,
    val showP2pRebufferStats: Boolean,
    val p2pRebufferMessage: String?,
    val isSeries: Boolean,
    val chapters: List<PlayerChapter>,
    val activeSkipInterval: SkipInterval?,
    val skipsToPostCredits: Boolean,
    val skipIntervalDismissed: Boolean,
    val nextEpisodeInfo: NextEpisodeInfo?,
    val showNextEpisodeCard: Boolean,
    val nextEpisodeAutoPlaySearching: Boolean,
    val nextEpisodeAutoPlaySourceName: String?,
    val nextEpisodeAutoPlayCountdown: Int?,
    val stillWatchingCountdown: Int?,
    val blurUnwatchedEpisodes: Boolean,
    val errorMessage: String?,
    val selectedStereoMode: XrStereoMode,
    val detectedStereoMode: XrStereoMode,
    val effectiveStereoMode: XrStereoMode,
    val theaterEnvironmentMode: XrTheaterEnvironmentMode,
    val passthroughDimOpacity: Float,
    val screenSizePreset: XrScreenSizePreset,
    val spatialAudioEnabled: Boolean,
    val partyAvailable: Boolean,
    val partyActive: Boolean,
    val canSwitchEngine: Boolean,
    val canSubmitIntro: Boolean,
    val canShowSources: Boolean,
    val canShowEpisodes: Boolean,
    val canPlayNextEpisode: Boolean,
    val isProtectedDrm: Boolean,
    val isLibmpvActive: Boolean,
    val showXrSettingsDialog: Boolean,
)

internal data class XrCinemaActions(
    val onInteraction: () -> Unit,
    val onBack: () -> Unit,
    val onTogglePlayback: () -> Unit,
    val onSeekBack: () -> Unit,
    val onSeekForward: () -> Unit,
    val onScrubChange: (Long) -> Unit,
    val onScrubFinished: (Long) -> Unit,
    val onRuntimeClick: () -> Unit,
    val onSubtitleClick: () -> Unit,
    val onSubtitleLongClick: () -> Unit,
    val onAudioClick: () -> Unit,
    val onSourcesClick: () -> Unit,
    val onEpisodesClick: () -> Unit,
    val onChaptersClick: () -> Unit,
    val onSelectSpeed: (Float) -> Unit,
    val onStreamInfoClick: () -> Unit,
    val onSubmitIntroClick: () -> Unit,
    val onNextEpisodeClick: () -> Unit,
    val onSkipInterval: (SkipInterval) -> Unit,
    val onDismissSkipInterval: () -> Unit,
    val onPlayNextEpisode: () -> Unit,
    val onDismissNextEpisode: () -> Unit,
    val onContinueStillWatching: () -> Unit,
    val onExitStillWatching: () -> Unit,
    val onPartyClick: () -> Unit,
    val onSwitchEngineClick: () -> Unit,
    val onSwitchToExoPlayer: () -> Unit,
    val onLockToggle: () -> Unit,
    val onOpenXrSettings: () -> Unit,
    val onDismissXrSettings: () -> Unit,
    val onSelectStereoMode: (XrStereoMode) -> Unit,
    val onSelectTheaterMode: (XrTheaterEnvironmentMode) -> Unit,
    val onPassthroughOpacityChange: (Float) -> Unit,
    val onSelectScreenSize: (XrScreenSizePreset) -> Unit,
    val onToggleSpatialAudio: () -> Unit,
    val onRequestHomeSpace: () -> Unit,
    val onDismissError: () -> Unit,
)

@Composable
internal expect fun XrCinemaPlayerHost(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    xrBridge: XrPlaybackBridge,
    pinchDetector: XrPinchGestureDetector,
    sidePickerState: XrSidePickerState,
    dialogHost: XrCinemaDialogHost,
)

@Composable
internal fun XrCinemaSettingsDialog(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
) {
    val tokens = MaterialTheme.nuvio
    DialogSurface(
        onDismissRequest = actions.onDismissXrSettings,
        title = stringResource(Res.string.xr_cinema_settings_title),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.xr_detected_format, state.detectedStereoMode.shortBadge),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.colors.accent,
                fontWeight = FontWeight.SemiBold,
            )

            if (state.isLibmpvActive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.colors.warning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tokens.colors.warning.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.xr_libmpv_3d_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.colors.textPrimary,
                        )
                        DialogButton(
                            text = stringResource(Res.string.xr_switch_to_exoplayer),
                            style = DialogButtonStyle.Primary,
                            onClick = {
                                actions.onDismissXrSettings()
                                actions.onSwitchToExoPlayer()
                            },
                        )
                    }
                }
            }

            Text(
                text = stringResource(Res.string.xr_default_stereo_title),
                style = MaterialTheme.typography.titleSmall,
                color = tokens.colors.textPrimary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                XrStereoMode.entries.forEach { mode ->
                    DialogOption(
                        text = stringResource(mode.cinemaLabelRes()),
                        description = stringResource(mode.cinemaDescRes()),
                        selected = state.selectedStereoMode == mode,
                        onClick = { actions.onSelectStereoMode(mode) },
                    )
                }
            }

            Text(
                text = stringResource(Res.string.xr_theater_mode_title),
                style = MaterialTheme.typography.titleSmall,
                color = tokens.colors.textPrimary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                XrTheaterEnvironmentMode.entries.forEach { mode ->
                    DialogOption(
                        text = stringResource(mode.cinemaLabelRes()),
                        description = stringResource(mode.cinemaDescRes()),
                        selected = state.theaterEnvironmentMode == mode,
                        onClick = { actions.onSelectTheaterMode(mode) },
                    )
                }
            }

            if (state.theaterEnvironmentMode == XrTheaterEnvironmentMode.Dimmed) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.xr_theater_mode_dimmed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary,
                        )
                        Text(
                            text = "${(state.passthroughDimOpacity * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.colors.textPrimary,
                        )
                    }
                    Slider(
                        value = state.passthroughDimOpacity.coerceIn(0f, 0.85f),
                        onValueChange = actions.onPassthroughOpacityChange,
                        valueRange = 0f..0.85f,
                    )
                }
            }

            Text(
                text = stringResource(Res.string.xr_screen_size_title),
                style = MaterialTheme.typography.titleSmall,
                color = tokens.colors.textPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                XrScreenSizePreset.entries.forEach { preset ->
                    val selected = state.screenSizePreset == preset
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) tokens.colors.accent else tokens.colors.textPrimary.copy(alpha = tokens.opacity.subtle),
                        contentColor = if (selected) tokens.colors.onAccent else tokens.colors.textPrimary,
                        onClick = { actions.onSelectScreenSize(preset) },
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = stringResource(preset.cinemaLabelRes()),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(
                        color = tokens.colors.textPrimary.copy(alpha = tokens.opacity.subtle),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.xr_spatial_audio_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.colors.textPrimary,
                    )
                    Text(
                        text = stringResource(Res.string.xr_spatial_audio_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.colors.textMuted,
                    )
                }
                Switch(
                    checked = state.spatialAudioEnabled,
                    onCheckedChange = { actions.onToggleSpatialAudio() },
                )
            }
        }

        DialogButtons {
            DialogButton(
                text = stringResource(Res.string.action_done),
                style = DialogButtonStyle.Primary,
                onClick = actions.onDismissXrSettings,
            )
        }
    }
}

private fun XrStereoMode.cinemaLabelRes() = when (this) {
    XrStereoMode.Auto -> Res.string.xr_stereo_mode_auto
    XrStereoMode.Mono -> Res.string.xr_stereo_mode_mono
    XrStereoMode.HalfSideBySide -> Res.string.xr_stereo_mode_hsbs
    XrStereoMode.FullSideBySide -> Res.string.xr_stereo_mode_fsbs
    XrStereoMode.HalfTopBottom -> Res.string.xr_stereo_mode_htb
    XrStereoMode.FullTopBottom -> Res.string.xr_stereo_mode_ftb
    XrStereoMode.MvHevc -> Res.string.xr_stereo_mode_mvhevc
}

private fun XrStereoMode.cinemaDescRes() = when (this) {
    XrStereoMode.Auto -> Res.string.xr_stereo_mode_auto_desc
    XrStereoMode.Mono -> Res.string.xr_stereo_mode_mono_desc
    XrStereoMode.HalfSideBySide -> Res.string.xr_stereo_mode_hsbs_desc
    XrStereoMode.FullSideBySide -> Res.string.xr_stereo_mode_fsbs_desc
    XrStereoMode.HalfTopBottom -> Res.string.xr_stereo_mode_htb_desc
    XrStereoMode.FullTopBottom -> Res.string.xr_stereo_mode_ftb_desc
    XrStereoMode.MvHevc -> Res.string.xr_stereo_mode_mvhevc_desc
}

internal fun XrTheaterEnvironmentMode.cinemaLabelRes() = when (this) {
    XrTheaterEnvironmentMode.Passthrough -> Res.string.xr_theater_mode_passthrough
    XrTheaterEnvironmentMode.Dimmed -> Res.string.xr_theater_mode_dimmed
    XrTheaterEnvironmentMode.CinemaDark -> Res.string.xr_theater_mode_dark
}

private fun XrTheaterEnvironmentMode.cinemaDescRes() = when (this) {
    XrTheaterEnvironmentMode.Passthrough -> Res.string.xr_theater_mode_passthrough_desc
    XrTheaterEnvironmentMode.Dimmed -> Res.string.xr_theater_mode_dimmed_desc
    XrTheaterEnvironmentMode.CinemaDark -> Res.string.xr_theater_mode_dark_desc
}

internal fun XrScreenSizePreset.cinemaLabelRes() = when (this) {
    XrScreenSizePreset.Compact -> Res.string.xr_screen_size_compact
    XrScreenSizePreset.Standard -> Res.string.xr_screen_size_standard
    XrScreenSizePreset.Cinema -> Res.string.xr_screen_size_cinema
    XrScreenSizePreset.Imax -> Res.string.xr_screen_size_imax
}
