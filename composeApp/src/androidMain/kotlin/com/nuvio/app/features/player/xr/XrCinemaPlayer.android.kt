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
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.spatial.Orbiter
import androidx.xr.compose.spatial.OrbiterPosition
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialExternalSurface
import androidx.xr.compose.subspace.SpatialExternalSurfaceProtection
import androidx.xr.compose.subspace.SpatialMainPanel
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.StereoMode
import androidx.xr.compose.subspace.SubspaceComposable
import androidx.xr.compose.subspace.draw.scale
import androidx.xr.compose.subspace.layout.InteractionPolicy
import androidx.xr.compose.subspace.layout.ResizePolicy
import androidx.xr.compose.subspace.layout.SpatialInputEvent
import androidx.xr.compose.subspace.layout.SpatialResizeEventType
import androidx.xr.compose.subspace.layout.SpatialRoundedCornerShape
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.offset
import androidx.xr.compose.subspace.layout.requiredHeight
import androidx.xr.compose.subspace.layout.requiredWidth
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
import com.nuvio.app.core.xr.LocalXrScreenPlacement
import com.nuvio.app.core.xr.LocalXrUnscaledDensity
import com.nuvio.app.core.xr.XrCinemaDialogHost
import com.nuvio.app.core.xr.XrCinemaSizing
import com.nuvio.app.core.xr.XrCinemaSizing.scaledBy
import com.nuvio.app.core.xr.XrGlass
import com.nuvio.app.core.xr.XrGlassIconButton
import com.nuvio.app.core.xr.XrGlassPanel
import com.nuvio.app.core.xr.XrPinchGestureDetector
import com.nuvio.app.core.xr.XrPinchPoint
import com.nuvio.app.core.xr.XrPlacedScreen
import com.nuvio.app.core.xr.XrScaled
import com.nuvio.app.core.xr.XrScreenSizePreset
import com.nuvio.app.core.xr.XrSidePickerState
import com.nuvio.app.core.xr.XrStereoFormat
import com.nuvio.app.core.xr.XrStereoPacking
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

    // The state changes with every tick of the playback position. The scene gets the few things it is built from,
    // which don't, and the rest to read where it is shown. Otherwise each tick would lay out the screen again, and
    // that disturbs a drag that is going on.
    CinemaScene(
        screen = state.screen(),
        parts = state.parts(),
        state = rememberUpdatedState(state),
        actions = rememberUpdatedState(actions),
        xrBridge = xrBridge,
        pinchDetector = pinchDetector,
        sidePickerState = sidePickerState,
        dialogHost = dialogHost,
    )

    dialogHost.current?.let { dialog -> BackHandler(onBack = dialog.onBack) }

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

/** What the screen itself depends on. */
private data class CinemaScreen(
    val videoWidth: Int,
    val videoHeight: Int,
    val stereoFormat: XrStereoFormat,
    val sizePreset: XrScreenSizePreset,
    val isProtected: Boolean,
    val isLibmpv: Boolean,
)

private fun XrCinemaUiState.screen() = CinemaScreen(
    videoWidth = playbackSnapshot.videoWidth,
    videoHeight = playbackSnapshot.videoHeight,
    stereoFormat = stereoFormat,
    sizePreset = screenSizePreset,
    isProtected = isProtectedDrm,
    isLibmpv = isLibmpvActive,
)

@Composable
private fun CinemaScene(
    screen: CinemaScreen,
    parts: CinemaParts,
    state: State<XrCinemaUiState>,
    actions: State<XrCinemaActions>,
    xrBridge: XrPlaybackBridge,
    pinchDetector: XrPinchGestureDetector,
    sidePickerState: XrSidePickerState,
    dialogHost: XrCinemaDialogHost,
) {
    val session = LocalSession.current ?: return
    val placement = LocalXrScreenPlacement.current
    val presetSize = remember(screen) {
        XrCinemaSizing.computePanelDimensions(
            videoWidth = screen.videoWidth,
            videoHeight = screen.videoHeight,
            stereoFormat = screen.stereoFormat,
            preset = screen.sizePreset,
        )
    }
    // The size the user drags the screen to is kept as a factor instead of leaving it to the system
    // policy. That one holds on to the dragged size, which would make the size presets stop working
    // and stretch the next episode when it has another shape.
    val userScale = rememberSaveable(screen.sizePreset) { mutableFloatStateOf(1f) }
    val roomDensity = (LocalXrUnscaledDensity.current ?: LocalDensity.current).density
    val largest = remember(screen.isLibmpv, roomDensity) { largestScreen(screen.isLibmpv, roomDensity) }
    val panel = presetSize.scaledBy(userScale.floatValue, largest.width.value, largest.height.value)
    val latestPanel by rememberUpdatedState(panel)
    val latestPresetWidth by rememberUpdatedState(presetSize.widthDp)

    Subspace {
        XrPlacedScreen(placement) { movePolicy ->
            val density = LocalDensity.current
            val resizePolicy = remember(density, userScale) {
                ResizePolicy.custom { event ->
                    // The system hides the video and draws an outline until the screen is let go. Following along
                    // would only make every panel redo its layout for nothing, and pull the outline back.
                    if (event.type == SpatialResizeEventType.End && event.size.width > 0) {
                        userScale.floatValue = event.size.width / density.density / latestPresetWidth
                    }
                }
            }
            val pinchPolicy = remember(pinchDetector, density) {
                SurfacePinchPolicy(pinchDetector) {
                    with(density) { latestPanel.widthDp.dp.toPx() to latestPanel.heightDp.dp.toPx() }
                }
            }
            // Required: Android XR limits a plain size to what it recommends for an app, without a word. The screen
            // would lose its shape, and whatever is laid out for the size it should have would not fit on it.
            val screenModifier = SubspaceModifier
                .requiredWidth(panel.widthDp.dp)
                .requiredHeight(panel.heightDp.dp)
                .movable(movePolicy = movePolicy)
                .resizable(
                    minimumSize = DpVolumeSize(480.dp, 270.dp, 0.dp),
                    maximumSize = DpVolumeSize(largest.width, largest.height, 0.dp),
                    maintainAspectRatio = true,
                    resizePolicy = resizePolicy,
                )
            if (screen.isLibmpv) {
                SpatialMainPanel(modifier = screenModifier)
                CinemaOrbiters(parts, state, actions, panel, sidePickerState)
            } else {
                SpatialExternalSurface(
                    stereoMode = screen.stereoFormat.packing.toStereoMode(),
                    modifier = screenModifier,
                    surfaceProtection = if (screen.isProtected) {
                        SpatialExternalSurfaceProtection.Protected
                    } else {
                        SpatialExternalSurfaceProtection.None
                    },
                    interactionPolicy = pinchPolicy,
                ) {
                    onSurfaceCreated { surface ->
                        xrBridge.externalSurface = surface
                        xrBridge.spatialAudioAnchorEntity = runCatching {
                            session.scene.getEntitiesOfType(SurfaceEntity::class.java).lastOrNull()
                        }.getOrNull()
                    }
                    onSurfaceDestroyed { surface ->
                        if (xrBridge.externalSurface === surface) {
                            xrBridge.externalSurface = null
                        }
                        xrBridge.spatialAudioAnchorEntity = null
                    }

                    CinemaSubtitles(xrBridge, pinchDetector, panel, screen.stereoFormat.isStereoscopic)
                    CinemaOrbiters(parts, state, actions, panel, sidePickerState)
                    dialogHost.current?.let { dialog ->
                        Orbiter(position = OrbiterPosition.Center(DpVolumeOffset(z = 56.dp))) {
                            XrScaled(XrCinemaSizing.controlScale(panel.widthDp)) { dialog.content() }
                        }
                    }
                }
            }
        }
    }
}

/** The video has a surface of its own, but libmpv draws into the window of the app, which has its limits. */
private fun largestScreen(isLibmpv: Boolean, density: Float): DpSize = if (isLibmpv) {
    DpSize(
        minOf(XrCinemaSizing.MAX_WINDOW_WIDTH_DP, MAX_WINDOW_WIDTH_PX / density).dp,
        minOf(XrCinemaSizing.MAX_WINDOW_HEIGHT_DP, MAX_WINDOW_HEIGHT_PX / density).dp,
    )
} else {
    DpSize(XrCinemaSizing.MAX_PANEL_WIDTH_DP.dp, XrCinemaSizing.MAX_PANEL_HEIGHT_DP.dp)
}

private fun XrStereoPacking.toStereoMode(): StereoMode = when (this) {
    XrStereoPacking.Mono -> StereoMode.Mono
    XrStereoPacking.SideBySide -> StereoMode.SideBySide
    XrStereoPacking.TopBottom -> StereoMode.TopBottom
    XrStereoPacking.MultiviewLeftPrimary -> StereoMode.MultiviewLeftPrimary
    XrStereoPacking.MultiviewRightPrimary -> StereoMode.MultiviewRightPrimary
}

/**
 * The layer the subtitles are drawn on. It covers the video, because signs can be anywhere on it.
 *
 * Its resolution doesn't grow with the screen, or it would soon cost more to show than the video itself. A larger
 * screen shows the same layer enlarged.
 */
@Composable
@SubspaceComposable
private fun CinemaSubtitles(
    xrBridge: XrPlaybackBridge,
    pinchDetector: XrPinchGestureDetector,
    panel: CinemaPanelDimensions,
    stereoscopic: Boolean,
) {
    val subtitles = xrBridge.subtitleOverlayContent ?: return
    val density = LocalDensity.current.density
    val enlarged = maxOf(
        1f,
        panel.widthDp * density / SUBTITLE_LAYER_MAX_WIDTH_PX,
        panel.heightDp * density / SUBTITLE_LAYER_MAX_HEIGHT_PX,
    )
    // This layer catches the pinches meant for the video, so it stops short of the edges, where the system puts the
    // handles to move and resize the screen. Never by as much as the space below the text, or it would be cut off.
    val margin = minOf(HANDLE_MARGIN_DP, panel.heightDp * MAX_HANDLE_MARGIN_FRACTION)
    SpatialPanel(
        modifier = SubspaceModifier
            .width(((panel.widthDp - margin * 2) / enlarged).dp)
            .height(((panel.heightDp - margin * 2) / enlarged).dp)
            // 3D films reach out of the screen, so their subtitles sit further forward.
            .offset(z = if (stereoscopic) 40.dp else 12.dp)
            .scale(enlarged),
        shape = SpatialRoundedCornerShape(ZeroCornerSize),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().clipToBounds().xrPinchInput(pinchDetector),
            contentAlignment = Alignment.Center,
        ) {
            // Everything on it is placed relative to the whole frame.
            Box(Modifier.requiredSize((panel.widthDp / enlarged).dp, (panel.heightDp / enlarged).dp)) { subtitles() }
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

/** Which controls are around the screen right now. */
private data class CinemaParts(
    val unlock: Boolean,
    val titleBar: Boolean,
    val deck: Boolean,
    val status: Boolean,
    val gestureHud: Boolean,
    val skip: Boolean,
    val nextEpisode: Boolean,
)

private fun XrCinemaUiState.parts(): CinemaParts {
    val starting = !initialLoadCompleted || showOpeningOverlay
    return CinemaParts(
        unlock = playerControlsLocked && lockedOverlayVisible,
        titleBar = !playerControlsLocked && (controlsVisible || starting),
        deck = !playerControlsLocked && controlsVisible,
        status = (showOpeningOverlay || showP2pRebufferStats) && errorMessage == null && !statusText().isNullOrBlank(),
        gestureHud = gestureFeedback != null,
        skip = !playerControlsLocked && initialLoadCompleted && activeSkipInterval != null &&
            (!skipIntervalDismissed || controlsVisible),
        nextEpisode = isSeries && nextEpisodeInfo != null &&
            (!playerControlsLocked || stillWatchingCountdown != null) &&
            (showNextEpisodeCard ||
                nextEpisodeAutoPlaySearching ||
                nextEpisodeAutoPlayCountdown != null ||
                stillWatchingCountdown != null),
    )
}

private fun XrCinemaUiState.statusText(): String? =
    if (showOpeningOverlay) openingLoadingMessage ?: title else p2pRebufferMessage

/**
 * The state for a part of the screen, which stays as it was once that part goes away.
 *
 * An orbiter whose content changes in the very frame it is removed crashes in Compose, as both remove the same nodes.
 * So nothing that makes an orbiter disappear may be seen by what is in it.
 */
@Composable
private fun rememberWhileShown(
    state: State<XrCinemaUiState>,
    isShown: CinemaParts.() -> Boolean,
): State<XrCinemaUiState> = remember(state) {
    var last = state.value
    derivedStateOf {
        val now = state.value
        if (now.parts().isShown()) last = now
        last
    }
}

/**
 * The controls around the screen. Offsets of an orbiter have Y pointing up, so moving something
 * further below the video takes a negative Y.
 */
@Composable
private fun CinemaOrbiters(
    parts: CinemaParts,
    state: State<XrCinemaUiState>,
    actions: State<XrCinemaActions>,
    panel: CinemaPanelDimensions,
    sidePickerState: XrSidePickerState,
) {
    val scale = XrCinemaSizing.controlScale(panel.widthDp)
    val gap = XrCinemaSizing.ORBITER_GAP_DP.dp

    if (parts.unlock) {
        Orbiter(position = below(panel, UNLOCK_HEIGHT_DP * scale), shape = glassShape(scale)) {
            XrScaled(scale) { XrUnlockPill(onUnlock = { actions.value.onLockToggle() }) }
        }
    }

    val titleBarState = rememberWhileShown(state) { titleBar }
    if (parts.titleBar) {
        val pulledIn = XrCinemaSizing.pulledIntoViewDp(panel.heightDp / 2 + gap.value + TITLE_HEIGHT_DP * scale / 2)
        Orbiter(
            position = if (pulledIn != null) {
                OrbiterPosition.Center(DpVolumeOffset(y = pulledIn.dp, z = OVERLAY_DEPTH))
            } else {
                OrbiterPosition.TopCenter(
                    OrbiterPosition.EdgeAlignment.Outside,
                    DpVolumeOffset(y = gap, z = CONTROL_DEPTH),
                )
            },
            shape = glassShape(scale),
        ) {
            XrScaled(scale) {
                XrTitleBar(
                    state = titleBarState.value,
                    actions = actions.value,
                    maxWidth = (panel.widthDp / scale).dp.coerceAtMost(760.dp),
                )
            }
        }
    }

    val deckState = rememberWhileShown(state) { deck }
    if (parts.deck) {
        Orbiter(position = below(panel, DECK_HEIGHT_DP * scale), shape = glassShape(scale)) {
            XrScaled(scale) {
                XrControlDeck(
                    state = deckState.value,
                    actions = actions.value,
                    width = (XrCinemaSizing.deckWidthDp(panel.widthDp) / scale).dp,
                )
            }
        }
    }

    val statusState = rememberWhileShown(state) { status }
    if (parts.status) {
        Orbiter(position = OrbiterPosition.Center(DpVolumeOffset(z = OVERLAY_DEPTH)), shape = glassShape(scale)) {
            XrScaled(scale) {
                XrStatusPill(
                    text = statusState.value.statusText().orEmpty(),
                    progress = statusState.value.p2pInitialLoadingProgress,
                )
            }
        }
    }

    val gestureHudState = rememberWhileShown(state) { gestureHud }
    if (parts.gestureHud) {
        val pulledIn = XrCinemaSizing.pulledIntoViewDp(panel.heightDp / 2)
        Orbiter(
            position = if (pulledIn != null) {
                // Below the title bar.
                OrbiterPosition.Center(DpVolumeOffset(y = pulledIn.dp * 0.7f, z = OVERLAY_DEPTH))
            } else {
                OrbiterPosition.TopCenter(
                    OrbiterPosition.EdgeAlignment.Inside,
                    DpVolumeOffset(y = -gap * 1.5f, z = OVERLAY_DEPTH),
                )
            },
            shape = glassShape(scale),
        ) {
            XrScaled(scale) { gestureHudState.value.gestureFeedback?.let { XrGestureHud(it) } }
        }
    }

    val skipState = rememberWhileShown(state) { skip }
    if (parts.skip) {
        Orbiter(position = cardPosition(atEnd = false, panel, SKIP_CARD_WIDTH_DP * scale, scale, parts.deck)) {
            XrScaled(scale * CARD_SCALE) {
                val ui = skipState.value
                SkipIntroButton(
                    interval = ui.activeSkipInterval,
                    skipsToPostCredits = ui.skipsToPostCredits,
                    dismissed = ui.skipIntervalDismissed,
                    controlsVisible = ui.controlsVisible,
                    onSkip = { ui.activeSkipInterval?.let(actions.value.onSkipInterval) },
                    onDismiss = { actions.value.onDismissSkipInterval() },
                )
            }
        }
    }

    val nextEpisodeState = rememberWhileShown(state) { nextEpisode }
    if (parts.nextEpisode) {
        Orbiter(position = cardPosition(atEnd = true, panel, NEXT_CARD_WIDTH_DP * scale, scale, parts.deck)) {
            XrScaled(scale * CARD_SCALE) {
                val ui = nextEpisodeState.value
                val stillWatching = ui.stillWatchingCountdown != null
                NextEpisodeCard(
                    nextEpisode = ui.nextEpisodeInfo,
                    visible = true,
                    isAutoPlaySearching = ui.nextEpisodeAutoPlaySearching,
                    autoPlaySourceName = ui.nextEpisodeAutoPlaySourceName,
                    autoPlayCountdownSec = ui.nextEpisodeAutoPlayCountdown,
                    stillWatchingCountdownSec = ui.stillWatchingCountdown,
                    blurred = ui.blurUnwatchedEpisodes && ui.nextEpisodeInfo?.isWatched == false,
                    onPlayNext = actions.value.run { if (stillWatching) onContinueStillWatching else onPlayNextEpisode },
                    onDismiss = actions.value.run { if (stillWatching) onExitStillWatching else onDismissNextEpisode },
                )
            }
        }
    }

    sidePickerState.activePicker?.let { picker ->
        val beside = XrCinemaSizing.pickerFitsBesideScreen(panel.widthDp, PICKER_WIDTH_DP * scale)
        val pulledIn = XrCinemaSizing.pulledIntoViewDp(panel.widthDp / 2 - gap.value - PICKER_WIDTH_DP * scale / 2)
        Orbiter(
            position = when {
                beside -> OrbiterPosition.CenterEnd(
                    OrbiterPosition.EdgeAlignment.Outside,
                    DpVolumeOffset(x = gap, z = CONTROL_DEPTH),
                )
                pulledIn != null -> OrbiterPosition.Center(DpVolumeOffset(x = pulledIn.dp, z = OVERLAY_DEPTH))
                else -> OrbiterPosition.CenterEnd(
                    OrbiterPosition.EdgeAlignment.Inside,
                    DpVolumeOffset(x = -gap, z = OVERLAY_DEPTH),
                )
            },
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

/**
 * Below the video, or on its lower part when the edge is out of view. [heightDp] is that of the control. If it grows,
 * it grows downwards, so that nothing on it moves.
 */
private fun below(panel: CinemaPanelDimensions, heightDp: Float): OrbiterPosition {
    val gap = XrCinemaSizing.ORBITER_GAP_DP
    val pulledIn = XrCinemaSizing.pulledIntoViewDp(panel.heightDp / 2 + gap + heightDp / 2)
        ?: return OrbiterPosition.BottomCenter(
            OrbiterPosition.EdgeAlignment.Outside,
            DpVolumeOffset(y = -gap.dp, z = CONTROL_DEPTH),
        )
    return OrbiterPosition.TopCenter(
        OrbiterPosition.EdgeAlignment.Inside,
        DpVolumeOffset(y = -(panel.heightDp / 2 + pulledIn - heightDp / 2).dp, z = OVERLAY_DEPTH),
    )
}

/** Below the corner of the video, or on it when the control deck leaves no room there. */
private fun cardPosition(
    atEnd: Boolean,
    panel: CinemaPanelDimensions,
    cardWidthDp: Float,
    scale: Float,
    deckVisible: Boolean,
): OrbiterPosition {
    val gap = XrCinemaSizing.ORBITER_GAP_DP.dp
    val pulledUp = XrCinemaSizing.pulledIntoViewDp(panel.heightDp / 2)
    if (pulledUp != null) {
        val fromMiddle = panel.widthDp / 2 - cardWidthDp / 2
        val x = XrCinemaSizing.pulledIntoViewDp(fromMiddle) ?: fromMiddle
        val y = if (deckVisible) pulledUp - (DECK_HEIGHT_DP + CARD_HEIGHT_DP) * scale / 2 - gap.value else pulledUp
        return OrbiterPosition.Center(DpVolumeOffset(x = (if (atEnd) x else -x).dp, y = -y.dp, z = OVERLAY_DEPTH))
    }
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

/** Roughly, to tell whether they are in view. */
private const val DECK_HEIGHT_DP = 220f
private const val TITLE_HEIGHT_DP = 80f
private const val UNLOCK_HEIGHT_DP = 72f
private const val CARD_HEIGHT_DP = 130f

private const val HANDLE_MARGIN_DP = 24f

/** Less than the 3.5% that subtitles keep from the bottom of the picture. */
private const val MAX_HANDLE_MARGIN_FRACTION = 0.025f

/** The same limits as Compose for XR has for its panels. */
private const val MAX_WINDOW_WIDTH_PX = 7800f
private const val MAX_WINDOW_HEIGHT_PX = 4000f

private const val SUBTITLE_LAYER_MAX_WIDTH_PX = 2560f
private const val SUBTITLE_LAYER_MAX_HEIGHT_PX = 1440f

/** In front of the video by the depth Android XR gives its own orbiters. */
private val CONTROL_DEPTH = 16.dp

/** For what covers the video itself, in front of the subtitles of 3D films. */
private val OVERLAY_DEPTH = 48.dp
