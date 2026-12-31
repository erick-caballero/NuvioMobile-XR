package com.nuvio.app.core.xr

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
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
import androidx.xr.compose.subspace.layout.MovePolicy
import androidx.xr.compose.subspace.layout.ResizePolicy
import androidx.xr.compose.subspace.layout.SpatialRoundedCornerShape
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.width
import androidx.xr.compose.unit.DpVolumeOffset
import androidx.xr.compose.unit.DpVolumeSize
import androidx.xr.scenecore.SpatialEnvironment
import androidx.xr.scenecore.scene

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

    val capabilities = XrCapabilitiesState(
        isXrDevice = session != null,
        isSpatialUiEnabled = spatialCaps?.isSpatialUiEnabled == true,
        isContent3dEnabled = spatialCaps?.isContent3dEnabled == true,
        isAppEnvironmentEnabled = spatialCaps?.isAppEnvironmentEnabled == true,
        isPassthroughControlEnabled = spatialCaps?.isPassthroughControlEnabled == true,
        isSpatialAudioEnabled = spatialCaps?.isSpatialAudioEnabled == true,
    )
    val latestCapabilities = rememberUpdatedState(capabilities)

    val spaceController = remember(session) {
        if (session == null) {
            null
        } else {
            object : XrSpaceController {
                override fun requestFullSpace() {
                    runCatching { session.scene.requestFullSpace() }
                }

                override fun requestHomeSpace() {
                    runCatching { session.scene.requestHomeSpace() }
                }

                override fun toggleSpaceMode() {
                    if (latestCapabilities.value.isSpatialUiEnabled) {
                        requestHomeSpace()
                    } else {
                        requestFullSpace()
                    }
                }
            }
        }
    }

    val cinemaModeActive = remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalXrCapabilities provides capabilities,
        LocalXrSpaceController provides spaceController,
        LocalXrCinemaModeActive provides cinemaModeActive,
    ) {
        content()
        if (capabilities.isSpatialUiEnabled && !cinemaModeActive.value) {
            Subspace {
                SpatialMainPanel(
                    modifier = SubspaceModifier
                        .width(1280.dp)
                        .height(820.dp)
                        .movable(enabled = true, movePolicy = MovePolicy.Default)
                        .resizable(
                            enabled = true,
                            minimumSize = DpVolumeSize(640.dp, 480.dp, 0.dp),
                            maximumSize = DpVolumeSize(1920.dp, 1200.dp, 0.dp),
                            maintainAspectRatio = false,
                            resizePolicy = ResizePolicy.Default,
                        ),
                )
            }
        }
    }
}

@Composable
actual fun PlatformSpatialDialog(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
    usePlatformDefaultWidth: Boolean,
    content: @Composable () -> Unit,
) {
    if (LocalXrCapabilities.current.isSpatialUiEnabled) {
        SpatialDialog(
            onDismissRequest = onDismissRequest,
            properties = SpatialDialogProperties(
                dismissOnBackPress = dismissOnBackPress,
                dismissOnClickOutside = dismissOnClickOutside,
                usePlatformDefaultWidth = usePlatformDefaultWidth,
            ),
            content = content,
        )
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
    offsetX: Dp,
    offsetY: Dp,
    offsetZ: Dp,
    cornerRadius: Dp,
    content: @Composable () -> Unit,
) {
    if (!LocalXrCapabilities.current.isSpatialUiEnabled) return
    val offset = DpVolumeOffset(x = offsetX, y = offsetY, z = offsetZ)
    val position = when (edge) {
        XrOrbiterEdge.TopCenter -> OrbiterPosition.TopCenter(
            OrbiterPosition.EdgeAlignment.Outside,
            offset,
        )
        XrOrbiterEdge.BottomCenter -> OrbiterPosition.BottomCenter(
            OrbiterPosition.EdgeAlignment.Outside,
            offset,
        )
        XrOrbiterEdge.CenterStart -> OrbiterPosition.CenterStart(
            OrbiterPosition.EdgeAlignment.Outside,
            offset,
        )
        XrOrbiterEdge.CenterEnd -> OrbiterPosition.CenterEnd(
            OrbiterPosition.EdgeAlignment.Outside,
            offset,
        )
        XrOrbiterEdge.BottomStart -> OrbiterPosition.BottomStart(
            OrbiterPosition.EdgeAlignment.Inside,
            OrbiterPosition.EdgeAlignment.Outside,
            offset,
        )
        XrOrbiterEdge.BottomEnd -> OrbiterPosition.BottomEnd(
            OrbiterPosition.EdgeAlignment.Inside,
            OrbiterPosition.EdgeAlignment.Outside,
            offset,
        )
    }
    Orbiter(
        position = position,
        shape = SpatialRoundedCornerShape(CornerSize(cornerRadius)),
        content = content,
    )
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
