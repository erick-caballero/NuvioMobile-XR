package com.nuvio.app.core.xr

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.spatial.Orbiter
import androidx.xr.compose.spatial.OrbiterPosition
import androidx.xr.compose.spatial.SpatialDialog
import androidx.xr.compose.spatial.SpatialDialogProperties
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialMainPanel
import androidx.xr.compose.subspace.layout.ResizePolicy
import androidx.xr.compose.subspace.layout.SpatialResizeEventType
import androidx.xr.compose.subspace.layout.SpatialRoundedCornerShape
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.requiredHeight
import androidx.xr.compose.subspace.layout.requiredWidth
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.unit.DpVolumeOffset
import androidx.xr.compose.unit.DpVolumeSize
import androidx.xr.scenecore.PanelEntity
import androidx.xr.scenecore.SpatialEnvironment
import androidx.xr.scenecore.scene
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@Composable
actual fun ProvideXrEnvironment(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val hasXrFeature = remember(context) {
        runCatching {
            val pm = context.packageManager
            pm.hasSystemFeature("android.software.xr.api.spatial") ||
                pm.hasSystemFeature("android.software.xr.api.openxr") ||
                pm.hasSystemFeature("android.software.xr.immersive") ||
                runCatching { Class.forName("com.android.extensions.xr.XrExtensionsProvider") != null }
                    .getOrDefault(false)
        }.getOrDefault(false)
    }
    val session = if (hasXrFeature) LocalSession.current else null
    val spatialCaps = if (session != null) LocalSpatialCapabilities.current else null

    val inFullSpace = spatialCaps?.isSpatialUiEnabled == true
    val leavingFullSpace = remember(session) { mutableStateOf(false) }
    val spatial = inFullSpace && !leavingFullSpace.value

    val capabilities = XrCapabilitiesState(
        isXrDevice = session != null,
        isSpatialUiEnabled = spatial,
        isContent3dEnabled = spatial && spatialCaps?.isContent3dEnabled == true,
        isAppEnvironmentEnabled = spatial && spatialCaps?.isAppEnvironmentEnabled == true,
        isPassthroughControlEnabled = spatial && spatialCaps?.isPassthroughControlEnabled == true,
        isSpatialAudioEnabled = spatialCaps?.isSpatialAudioEnabled == true,
    )
    val latestInFullSpace = rememberUpdatedState(inFullSpace)

    val spaceController = remember(session) {
        if (session == null) {
            null
        } else {
            object : XrSpaceController {
                override fun requestFullSpace() {
                    leavingFullSpace.value = false
                    runCatching { session.scene.requestFullSpace() }
                }

                override fun requestHomeSpace() {
                    if (latestInFullSpace.value) {
                        leavingFullSpace.value = true
                    } else {
                        // Full Space may have been requested, but not have started yet.
                        runCatching { session.scene.requestHomeSpace() }
                    }
                }

                override fun toggleSpaceMode() {
                    if (latestInFullSpace.value) requestHomeSpace() else requestFullSpace()
                }
            }
        }
    }

    // The system puts the window where the panel of the app is, and does nothing if the app has no focus. While a
    // film plays that panel is not in the room at all, and Nuvio would be gone. So the app comes back first.
    LaunchedEffect(session, inFullSpace, leavingFullSpace.value) {
        if (session == null || !leavingFullSpace.value) return@LaunchedEffect
        if (inFullSpace) {
            withTimeoutOrNull(APP_RETURN_TIMEOUT_MS) {
                while (!session.scene.mainPanelEntity.isInRoom()) withFrameNanos {}
            }
            delay(APP_RETURN_SETTLE_MS)
            runCatching { session.scene.requestHomeSpace() }
            // If the system refuses, the app stays in Full Space, with everything that belongs there.
            delay(LEAVE_TIMEOUT_MS)
        }
        leavingFullSpace.value = false
    }

    val cinemaModeActive = remember { mutableStateOf(false) }
    val screenPlacement = remember(session) { XrScreenPlacement() }
    LaunchedEffect(screenPlacement, inFullSpace) {
        if (!inFullSpace) screenPlacement.reset()
    }
    val density = LocalDensity.current

    CompositionLocalProvider(
        LocalXrCapabilities provides capabilities,
        LocalXrSpaceController provides spaceController,
        LocalXrCinemaModeActive provides cinemaModeActive,
        LocalXrScreenPlacement provides screenPlacement,
        // Not through XrScaled: wrapping the app only once the headset is ready would restart it.
        LocalXrUnscaledDensity provides density.takeIf { capabilities.isXrDevice },
        LocalDensity provides if (capabilities.isXrDevice) {
            Density(density.density * XR_UI_SCALE, density.fontScale)
        } else {
            density
        },
    ) {
        content()
        if (inFullSpace && !cinemaModeActive.value) XrAppScreen(screenPlacement)
    }
}

private fun PanelEntity.isInRoom(): Boolean = parent != null && isEnabled()

private const val APP_RETURN_TIMEOUT_MS = 1_000L

/** For the panel to be drawn where it was put. */
private const val APP_RETURN_SETTLE_MS = 150L
private const val LEAVE_TIMEOUT_MS = 3_000L

/** The app itself, floating in Full Space. */
@Composable
private fun XrAppScreen(placement: XrScreenPlacement) {
    Subspace {
        XrPlacedScreen(placement) { movePolicy ->
            val density = LocalDensity.current
            val resizePolicy = remember(placement, density) {
                ResizePolicy.custom { event ->
                    if (event.type == SpatialResizeEventType.End) {
                        placement.appSize = with(density) { DpSize(event.size.width.toDp(), event.size.height.toDp()) }
                    }
                }
            }
            val size = placement.appSize ?: DEFAULT_APP_SIZE
            SpatialMainPanel(
                modifier = SubspaceModifier
                    .requiredWidth(size.width)
                    .requiredHeight(size.height)
                    .movable(movePolicy = movePolicy)
                    .resizable(
                        minimumSize = DpVolumeSize(640.dp, 480.dp, 0.dp),
                        maximumSize = DpVolumeSize(1920.dp, 1200.dp, 0.dp),
                        resizePolicy = resizePolicy,
                    ),
            )
        }
    }
}

private val DEFAULT_APP_SIZE = DpSize(1280.dp, 820.dp)

@Composable
actual fun PlatformSpatialDialog(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
    usePlatformDefaultWidth: Boolean,
    content: @Composable () -> Unit,
) {
    val cinemaHost = LocalXrCinemaDialogHost.current
    if (cinemaHost?.isAttached == true) {
        val latestOnDismiss by rememberUpdatedState(onDismissRequest)
        val latestDismissOnBack by rememberUpdatedState(dismissOnBackPress)
        val latestContent by rememberUpdatedState(content)
        DisposableEffect(cinemaHost, dismissOnClickOutside) {
            val key = Any()
            cinemaHost.show(
                XrCinemaDialog(
                    key = key,
                    dismissOnClickOutside = dismissOnClickOutside,
                    onDismissRequest = { latestOnDismiss() },
                    onBack = { if (latestDismissOnBack) latestOnDismiss() },
                    content = { latestContent() },
                ),
            )
            onDispose { cinemaHost.hide(key) }
        }
    } else if (LocalXrCapabilities.current.isSpatialUiEnabled) {
        SpatialDialog(
            onDismissRequest = onDismissRequest,
            properties = SpatialDialogProperties(
                dismissOnBackPress = dismissOnBackPress,
                dismissOnClickOutside = dismissOnClickOutside,
                usePlatformDefaultWidth = usePlatformDefaultWidth,
            ),
        ) {
            XrScaled(content = content)
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                dismissOnBackPress = dismissOnBackPress,
                dismissOnClickOutside = dismissOnClickOutside,
                usePlatformDefaultWidth = usePlatformDefaultWidth,
            ),
            content = content,
        )
    }
}

@Composable
actual fun PlatformOrbiter(
    edge: XrOrbiterEdge,
    gap: Dp,
    offsetZ: Dp,
    cornerRadius: Dp,
    content: @Composable () -> Unit,
) {
    if (!LocalXrCapabilities.current.isSpatialUiEnabled) return
    val inside = OrbiterPosition.EdgeAlignment.Inside
    val outside = OrbiterPosition.EdgeAlignment.Outside
    // Orbiter offsets have Y pointing up, so away from the panel is negative at the bottom.
    val above = DpVolumeOffset(y = gap, z = offsetZ)
    val below = DpVolumeOffset(y = -gap, z = offsetZ)
    val position = when (edge) {
        XrOrbiterEdge.TopCenter -> OrbiterPosition.TopCenter(outside, above)
        XrOrbiterEdge.BottomCenter -> OrbiterPosition.BottomCenter(outside, below)
        XrOrbiterEdge.CenterStart -> OrbiterPosition.CenterStart(outside, DpVolumeOffset(x = -gap, z = offsetZ))
        XrOrbiterEdge.CenterEnd -> OrbiterPosition.CenterEnd(outside, DpVolumeOffset(x = gap, z = offsetZ))
        XrOrbiterEdge.BottomStart -> OrbiterPosition.BottomStart(inside, outside, below)
        XrOrbiterEdge.BottomEnd -> OrbiterPosition.BottomEnd(inside, outside, below)
    }
    Orbiter(
        position = position,
        shape = SpatialRoundedCornerShape(CornerSize(cornerRadius * XR_UI_SCALE)),
    ) {
        XrScaled(content = content)
    }
}

@Composable
actual fun XrTheaterEnvironmentEffect(
    enabled: Boolean,
    mode: XrTheaterEnvironmentMode,
    customPassthroughOpacity: Float,
) {
    val caps = LocalXrCapabilities.current
    val session = if (caps.isXrDevice) LocalSession.current else null
    DisposableEffect(
        session,
        enabled,
        mode,
        customPassthroughOpacity,
        caps.isSpatialUiEnabled,
        caps.isPassthroughControlEnabled,
        caps.isAppEnvironmentEnabled,
    ) {
        if (session == null || !enabled || !caps.isSpatialUiEnabled) {
            return@DisposableEffect onDispose {}
        }
        runCatching {
            val env = session.scene.spatialEnvironment
            when (mode) {
                XrTheaterEnvironmentMode.Passthrough -> {
                    env.preferredPassthroughOpacity =
                        SpatialEnvironment.NO_PASSTHROUGH_OPACITY_PREFERENCE
                    env.preferredSpatialEnvironment = null
                }
                XrTheaterEnvironmentMode.Dimmed -> {
                    if (caps.isAppEnvironmentEnabled) {
                        env.preferredSpatialEnvironment =
                            SpatialEnvironment.SpatialEnvironmentPreference(null, null)
                    }
                    if (caps.isPassthroughControlEnabled) {
                        env.preferredPassthroughOpacity = customPassthroughOpacity.coerceIn(0f, 1f)
                    }
                }
                XrTheaterEnvironmentMode.CinemaDark -> {
                    if (caps.isAppEnvironmentEnabled) {
                        env.preferredSpatialEnvironment =
                            SpatialEnvironment.SpatialEnvironmentPreference(null, null)
                    }
                    if (caps.isPassthroughControlEnabled) {
                        env.preferredPassthroughOpacity = 0.0f
                    }
                }
            }
        }
        onDispose {
            runCatching {
                val env = session.scene.spatialEnvironment
                env.preferredPassthroughOpacity =
                    SpatialEnvironment.NO_PASSTHROUGH_OPACITY_PREFERENCE
                env.preferredSpatialEnvironment = null
            }
        }
    }
}
