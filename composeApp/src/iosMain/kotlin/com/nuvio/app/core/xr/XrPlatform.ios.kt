package com.nuvio.app.core.xr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
actual fun ProvideXrEnvironment(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalXrCapabilities provides XrCapabilitiesState(),
        LocalXrSpaceController provides null,
        LocalXrCinemaModeActive provides null,
    ) {
        content()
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

@Composable
actual fun PlatformOrbiter(
    edge: XrOrbiterEdge,
    offsetX: Dp,
    offsetY: Dp,
    offsetZ: Dp,
    cornerRadius: Dp,
    content: @Composable () -> Unit,
) = Unit

@Composable
actual fun XrTheaterEnvironmentEffect(
    enabled: Boolean,
    mode: XrTheaterEnvironmentMode,
    customPassthroughOpacity: Float,
) = Unit
