package com.nuvio.app.features.player.xr

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.spatial.Orbiter
import androidx.xr.compose.spatial.OrbiterPosition
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialExternalSurface
import androidx.xr.compose.subspace.SpatialExternalSurfaceProtection
import androidx.xr.compose.subspace.SpatialMainPanel
import androidx.xr.compose.subspace.StereoMode
import androidx.xr.compose.subspace.layout.InteractionPolicy
import androidx.xr.compose.subspace.layout.MovePolicy
import androidx.xr.compose.subspace.layout.ResizePolicy
import androidx.xr.compose.subspace.layout.SpatialInputEvent
import androidx.xr.compose.subspace.layout.SpatialRoundedCornerShape
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.width
import androidx.xr.compose.unit.DpVolumeOffset
import androidx.xr.compose.unit.DpVolumeSize
import androidx.xr.scenecore.InputEvent
import androidx.xr.scenecore.SurfaceEntity
import androidx.xr.scenecore.scene
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtonStyle
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.xr.CinemaPanelDimensions
import com.nuvio.app.core.xr.LocalXrCinemaModeActive
import com.nuvio.app.core.xr.XrCinemaDialogHost
import com.nuvio.app.core.xr.XrCinemaSizing
import com.nuvio.app.core.xr.XrCinemaSizing.scaledBy
import com.nuvio.app.core.xr.XrGlass
import com.nuvio.app.core.xr.XrGlassIconButton
import com.nuvio.app.core.xr.XrGlassPanel
import com.nuvio.app.core.xr.XrPinchGestureDetector
import com.nuvio.app.core.xr.XrPinchPoint
import com.nuvio.app.core.xr.XrResolvedStereoMode
import com.nuvio.app.core.xr.XrScaled
import com.nuvio.app.core.xr.XrSidePickerState
import com.nuvio.app.core.xr.XrStereoDetector
import com.nuvio.app.core.xr.xrPinchInput
import com.nuvio.app.features.player.skip.NextEpisodeCard
import com.nuvio.app.features.player.skip.SkipIntroButton
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.compose_player_close
import nuvio.composeapp.generated.resources.compose_player_playback_error
import org.jetbrains.compose.resources.stringResource

@Composable
internal actual fun XrCinemaPlayerHost(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    xrBridge: XrPlaybackBridge,
    pinchDetector: XrPinchGestureDetector,
    sidePickerState: XrSidePickerState,
    dialogHost: XrCinemaDialogHost,
) {
    val cinemaModeActive = LocalXrCinemaModeActive.current
    val session = LocalSession.current

    DisposableEffect(cinemaModeActive) {
        cinemaModeActive?.value = true
        onDispose {
            cinemaModeActive?.value = false
        }
    }

    DisposableEffect(xrBridge, dialogHost, state.isLibmpvActive) {
        xrBridge.isCinemaActive = !state.isLibmpvActive
        // libmpv plays inside the main panel, so dialogs can attach to that as usual.
        dialogHost.isAttached = !state.isLibmpvActive
        onDispose {
            dialogHost.isAttached = false
            xrBridge.isCinemaActive = false
            xrBridge.externalSurface = null
            xrBridge.spatialAudioAnchorEntity = null
        }
    }

    val density = LocalDensity.current
    val presetSize = XrCinemaSizing.computePanelDimensions(
        videoWidth = state.playbackSnapshot.videoWidth,
        videoHeight = state.playbackSnapshot.videoHeight,
        effectiveStereoMode = state.effectiveStereoMode,
        preset = state.screenSizePreset,
    )
    // The size the user drags the screen to is kept as a factor instead of leaving it to the system
    // policy. That one holds on to the dragged size, which would make the size presets stop working
    // and stretch the next episode when it has another shape.
    val userScale = rememberSaveable(state.screenSizePreset) { mutableFloatStateOf(1f) }
    val panel = presetSize.scaledBy(userScale.floatValue)
    val latestPresetWidth by rememberUpdatedState(presetSize.widthDp)
    val resizePolicy = remember(density, userScale) {
        ResizePolicy.custom { event ->
            if (event.size.width > 0) {
                userScale.floatValue = event.size.width / density.density / latestPresetWidth
            }
        }
    }

    val latestPanel by rememberUpdatedState(panel)
    val pinchPolicy = remember(pinchDetector, density) {
        SurfacePinchPolicy(pinchDetector) {
            with(density) { latestPanel.widthDp.dp.toPx() to latestPanel.heightDp.dp.toPx() }
        }
    }

    val cinemaModifier = SubspaceModifier
        .width(panel.widthDp.dp)
        .height(panel.heightDp.dp)
        .movable(enabled = true, movePolicy = MovePolicy.Default)
        .resizable(
            enabled = true,
            minimumSize = DpVolumeSize(480.dp, 270.dp, 0.dp),
            maximumSize = DpVolumeSize(2200.dp, 1240.dp, 0.dp),
            maintainAspectRatio = true,
            resizePolicy = resizePolicy,
        )

    val surfaceStereoMode = when (XrStereoDetector.toSurfaceStereoMode(state.effectiveStereoMode)) {
        XrResolvedStereoMode.Mono -> StereoMode.Mono
        XrResolvedStereoMode.SideBySide -> StereoMode.SideBySide
        XrResolvedStereoMode.TopBottom -> StereoMode.TopBottom
        XrResolvedStereoMode.MvHevc -> StereoMode.MultiviewLeftPrimary
    }

    Subspace {
        if (!state.isLibmpvActive) {
            SpatialExternalSurface(
                stereoMode = surfaceStereoMode,
                modifier = cinemaModifier,
                surfaceProtection = if (state.isProtectedDrm) {
                    SpatialExternalSurfaceProtection.Protected
                } else {
                    SpatialExternalSurfaceProtection.None
                },
                interactionPolicy = pinchPolicy,
            ) {
                onSurfaceCreated { surface ->
                    xrBridge.externalSurface = surface
                    xrBridge.spatialAudioAnchorEntity = runCatching {
                        session?.scene?.getEntitiesOfType(SurfaceEntity::class.java)?.lastOrNull()
                    }.getOrNull()
                }
                onSurfaceDestroyed { surface ->
                    if (xrBridge.externalSurface === surface) {
                        xrBridge.externalSurface = null
                    }
                    xrBridge.spatialAudioAnchorEntity = null
                }

                val subtitleOverlay = xrBridge.subtitleOverlayContent
                if (subtitleOverlay != null) {
                    Orbiter(
                        position = OrbiterPosition.Center(
                            // 3D films reach out of the screen, so their subtitles sit further forward.
                            DpVolumeOffset(z = if (state.effectiveStereoMode.isStereoscopic) 40.dp else 12.dp),
                        ),
                    ) {
                        // This layer catches the pinches meant for the video, so it stops short of the
                        // edges, where the system puts the handles to move and resize the screen.
                        Box(
                            modifier = Modifier
                                .size(panel.widthDp.dp - HANDLE_MARGIN * 2, panel.heightDp.dp - HANDLE_MARGIN * 2)
                                .clipToBounds()
                                .xrPinchInput(pinchDetector),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Signs and other positioned subtitles are placed relative to the whole frame.
                            Box(Modifier.requiredSize(panel.widthDp.dp, panel.heightDp.dp)) { subtitleOverlay() }
                        }
                    }
                }

                CinemaOrbiters(state, actions, panel, sidePickerState)

                dialogHost.current?.let { dialog ->
                    Orbiter(position = OrbiterPosition.Center(DpVolumeOffset(z = 56.dp))) {
                        XrScaled(XrCinemaSizing.controlScale(panel.widthDp)) { dialog.content() }
                    }
                }
            }
        } else {
            SpatialMainPanel(modifier = cinemaModifier)
            CinemaOrbiters(state, actions, panel, sidePickerState)
        }
    }

    dialogHost.current?.let { dialog -> BackHandler(onBack = dialog.onBack) }

    if (state.showXrSettingsDialog) {
        XrCinemaSettingsDialog(
            state = state,
            actions = actions,
        )
    }

    if (state.errorMessage != null) {
        DialogSurface(
            onDismissRequest = actions.onDismissError,
            title = stringResource(Res.string.compose_player_playback_error),
            message = state.errorMessage,
        ) {
            DialogButtons {
                DialogButton(
                    text = stringResource(Res.string.compose_player_close),
                    style = DialogButtonStyle.Primary,
                    onClick = actions.onDismissError,
                )
            }
        }
    }
}

/** Reports pinches on the video surface, which is not a Compose panel and has no pointer input. */
private class SurfacePinchPolicy(
    private val detector: XrPinchGestureDetector,
    private val surfaceSizePx: () -> Pair<Float, Float>,
) : InteractionPolicy {
    override val isEnabled: Boolean = true

    override fun onInputEvent(event: SpatialInputEvent) {
        val point = event.toPinchPoint()
        when (event.action) {
            InputEvent.Action.DOWN -> detector.press(point)
            InputEvent.Action.MOVE -> detector.move(point)
            InputEvent.Action.UP -> detector.release(point)
            InputEvent.Action.CANCEL -> detector.cancel()
            else -> Unit
        }
    }

    /** Hits are measured from the middle of the surface with Y pointing up. */
    private fun SpatialInputEvent.toPinchPoint(): XrPinchPoint? {
        val hit = hitPosition ?: return null
        val (width, height) = surfaceSizePx()
        if (width <= 0f || height <= 0f) return null
        return XrPinchPoint(x = 0.5f + hit.x / width, y = 0.5f - hit.y / height)
    }
}

/**
 * The controls around the screen. Offsets of an orbiter have Y pointing up, so moving something
 * further below the video takes a negative Y.
 */
@Composable
private fun CinemaOrbiters(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    panel: CinemaPanelDimensions,
    sidePickerState: XrSidePickerState,
) {
    val scale = XrCinemaSizing.controlScale(panel.widthDp)
    val gap = XrCinemaSizing.ORBITER_GAP_DP.dp
    val starting = !state.initialLoadCompleted || state.showOpeningOverlay
    val showDeck = state.controlsVisible && !state.playerControlsLocked

    if (state.playerControlsLocked) {
        if (state.lockedOverlayVisible) {
            Orbiter(position = below(gap), shape = glassShape(scale)) {
                XrScaled(scale) { XrUnlockPill(onUnlock = actions.onLockToggle) }
            }
        }
    } else if (state.controlsVisible || starting) {
        Orbiter(
            position = OrbiterPosition.TopCenter(
                OrbiterPosition.EdgeAlignment.Outside,
                DpVolumeOffset(y = gap, z = CONTROL_DEPTH),
            ),
            shape = glassShape(scale),
        ) {
            XrScaled(scale) {
                XrTitleBar(state = state, actions = actions, maxWidth = (panel.widthDp / scale).dp.coerceAtMost(760.dp))
            }
        }
    }

    if (showDeck) {
        Orbiter(position = below(gap), shape = glassShape(scale)) {
            XrScaled(scale) {
                XrControlDeck(
                    state = state,
                    actions = actions,
                    width = (XrCinemaSizing.deckWidthDp(panel.widthDp) / scale).dp,
                )
            }
        }
    }

    val statusText = if (state.showOpeningOverlay) state.openingLoadingMessage ?: state.title else state.p2pRebufferMessage
    if ((state.showOpeningOverlay || state.showP2pRebufferStats) && state.errorMessage == null && !statusText.isNullOrBlank()) {
        Orbiter(position = OrbiterPosition.Center(DpVolumeOffset(z = OVERLAY_DEPTH)), shape = glassShape(scale)) {
            XrScaled(scale) { XrStatusPill(text = statusText, progress = state.p2pInitialLoadingProgress) }
        }
    }

    state.gestureFeedback?.let { feedback ->
        Orbiter(
            position = OrbiterPosition.TopCenter(
                OrbiterPosition.EdgeAlignment.Inside,
                DpVolumeOffset(y = -gap * 1.5f, z = OVERLAY_DEPTH),
            ),
            shape = glassShape(scale),
        ) {
            XrScaled(scale) { XrGestureHud(feedback) }
        }
    }

    val canShowSkip = !state.playerControlsLocked &&
        state.initialLoadCompleted &&
        state.activeSkipInterval != null &&
        (!state.skipIntervalDismissed || state.controlsVisible)
    if (canShowSkip) {
        Orbiter(position = cardPosition(atEnd = false, panel, SKIP_CARD_WIDTH_DP * scale, showDeck)) {
            XrScaled(scale * CARD_SCALE) {
                SkipIntroButton(
                    interval = state.activeSkipInterval,
                    skipsToPostCredits = state.skipsToPostCredits,
                    dismissed = state.skipIntervalDismissed,
                    controlsVisible = state.controlsVisible,
                    onSkip = { state.activeSkipInterval?.let(actions.onSkipInterval) },
                    onDismiss = actions.onDismissSkipInterval,
                )
            }
        }
    }

    val showNextEpisode = state.isSeries &&
        state.nextEpisodeInfo != null &&
        (!state.playerControlsLocked || state.stillWatchingCountdown != null) &&
        (state.showNextEpisodeCard ||
            state.nextEpisodeAutoPlaySearching ||
            state.nextEpisodeAutoPlayCountdown != null ||
            state.stillWatchingCountdown != null)
    if (showNextEpisode) {
        Orbiter(position = cardPosition(atEnd = true, panel, NEXT_CARD_WIDTH_DP * scale, showDeck)) {
            XrScaled(scale * CARD_SCALE) {
                NextEpisodeCard(
                    nextEpisode = state.nextEpisodeInfo,
                    visible = true,
                    isAutoPlaySearching = state.nextEpisodeAutoPlaySearching,
                    autoPlaySourceName = state.nextEpisodeAutoPlaySourceName,
                    autoPlayCountdownSec = state.nextEpisodeAutoPlayCountdown,
                    stillWatchingCountdownSec = state.stillWatchingCountdown,
                    blurred = state.blurUnwatchedEpisodes && state.nextEpisodeInfo?.isWatched == false,
                    onPlayNext = if (state.stillWatchingCountdown != null) {
                        actions.onContinueStillWatching
                    } else {
                        actions.onPlayNextEpisode
                    },
                    onDismiss = if (state.stillWatchingCountdown != null) {
                        actions.onExitStillWatching
                    } else {
                        actions.onDismissNextEpisode
                    },
                )
            }
        }
    }

    sidePickerState.activePicker?.let { picker ->
        val beside = XrCinemaSizing.pickerFitsBesideScreen(panel.widthDp, PICKER_WIDTH_DP * scale)
        Orbiter(
            position = OrbiterPosition.CenterEnd(
                if (beside) OrbiterPosition.EdgeAlignment.Outside else OrbiterPosition.EdgeAlignment.Inside,
                DpVolumeOffset(x = if (beside) gap else -gap, z = if (beside) CONTROL_DEPTH else OVERLAY_DEPTH),
            ),
            shape = glassShape(scale),
        ) {
            XrScaled(scale) {
                XrGlassPanel(
                    modifier = Modifier.width(PICKER_WIDTH_DP.dp).heightIn(min = 360.dp, max = 680.dp),
                    dense = true,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        picker.content()
                        XrGlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(Res.string.compose_player_close),
                            onClick = picker.onDismiss,
                            size = 56.dp,
                            iconSize = 26.dp,
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun below(gap: Dp): OrbiterPosition =
    OrbiterPosition.BottomCenter(
        OrbiterPosition.EdgeAlignment.Outside,
        DpVolumeOffset(y = -gap, z = CONTROL_DEPTH),
    )

/** Below the corner of the video, or on it when the control deck leaves no room there. */
private fun cardPosition(
    atEnd: Boolean,
    panel: CinemaPanelDimensions,
    cardWidthDp: Float,
    deckVisible: Boolean,
): OrbiterPosition {
    val gap = XrCinemaSizing.ORBITER_GAP_DP.dp
    val belowVideo = !deckVisible || XrCinemaSizing.cardFitsBesideDeck(panel.widthDp, cardWidthDp)
    val vertical = if (belowVideo) OrbiterPosition.EdgeAlignment.Outside else OrbiterPosition.EdgeAlignment.Inside
    val offset = if (belowVideo) {
        DpVolumeOffset(y = -gap, z = CONTROL_DEPTH)
    } else {
        DpVolumeOffset(x = if (atEnd) -gap else gap, y = gap, z = OVERLAY_DEPTH)
    }
    return if (atEnd) {
        OrbiterPosition.BottomEnd(OrbiterPosition.EdgeAlignment.Inside, vertical, offset)
    } else {
        OrbiterPosition.BottomStart(OrbiterPosition.EdgeAlignment.Inside, vertical, offset)
    }
}

private fun glassShape(scale: Float) = SpatialRoundedCornerShape(CornerSize(XrGlass.PanelRadius * scale))

private const val PICKER_WIDTH_DP = 480f
private const val CARD_SCALE = 1.35f
private const val SKIP_CARD_WIDTH_DP = 210f * CARD_SCALE
private const val NEXT_CARD_WIDTH_DP = 360f * CARD_SCALE

private val HANDLE_MARGIN = 24.dp

/** In front of the video by the depth Android XR gives its own orbiters. */
private val CONTROL_DEPTH = 16.dp

/** For what covers the video itself, in front of the subtitles of 3D films. */
private val OVERLAY_DEPTH = 48.dp
