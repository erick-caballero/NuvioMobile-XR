package com.nuvio.app.features.player.xr

import androidx.compose.runtime.Composable
import com.nuvio.app.core.xr.XrCinemaDialogHost
import com.nuvio.app.core.xr.XrPinchGestureDetector
import com.nuvio.app.core.xr.XrScreenSizePreset
import com.nuvio.app.core.xr.XrSidePickerState
import com.nuvio.app.core.xr.XrStereoChoice
import com.nuvio.app.core.xr.XrStereoFormat
import com.nuvio.app.core.xr.XrTheaterEnvironmentMode
import com.nuvio.app.features.player.GestureFeedbackState
import com.nuvio.app.features.player.PlayerChapter
import com.nuvio.app.features.player.PlayerPlaybackSnapshot
import com.nuvio.app.features.player.skip.NextEpisodeInfo
import com.nuvio.app.features.player.skip.SkipInterval
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.xr_3d_auto
import nuvio.composeapp.generated.resources.xr_3d_off
import nuvio.composeapp.generated.resources.xr_3d_side_by_side
import nuvio.composeapp.generated.resources.xr_3d_top_bottom
import nuvio.composeapp.generated.resources.xr_screen_size_cinema
import nuvio.composeapp.generated.resources.xr_screen_size_compact
import nuvio.composeapp.generated.resources.xr_screen_size_imax
import nuvio.composeapp.generated.resources.xr_screen_size_standard
import nuvio.composeapp.generated.resources.xr_theater_mode_dark
import nuvio.composeapp.generated.resources.xr_theater_mode_dimmed
import nuvio.composeapp.generated.resources.xr_theater_mode_passthrough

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
    val stereoChoice: XrStereoChoice,
    val detectedStereo: XrStereoFormat,
    val stereoFormat: XrStereoFormat,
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
    val onSelectStereo: (XrStereoChoice) -> Unit,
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

internal fun XrTheaterEnvironmentMode.cinemaLabelRes() = when (this) {
    XrTheaterEnvironmentMode.Passthrough -> Res.string.xr_theater_mode_passthrough
    XrTheaterEnvironmentMode.Dimmed -> Res.string.xr_theater_mode_dimmed
    XrTheaterEnvironmentMode.CinemaDark -> Res.string.xr_theater_mode_dark
}

internal fun XrScreenSizePreset.cinemaLabelRes() = when (this) {
    XrScreenSizePreset.Compact -> Res.string.xr_screen_size_compact
    XrScreenSizePreset.Standard -> Res.string.xr_screen_size_standard
    XrScreenSizePreset.Cinema -> Res.string.xr_screen_size_cinema
    XrScreenSizePreset.Imax -> Res.string.xr_screen_size_imax
}

internal fun XrStereoChoice.cinemaLabelRes() = when (this) {
    XrStereoChoice.Auto -> Res.string.xr_3d_auto
    XrStereoChoice.Mono -> Res.string.xr_3d_off
    XrStereoChoice.SideBySide -> Res.string.xr_3d_side_by_side
    XrStereoChoice.TopBottom -> Res.string.xr_3d_top_bottom
}
