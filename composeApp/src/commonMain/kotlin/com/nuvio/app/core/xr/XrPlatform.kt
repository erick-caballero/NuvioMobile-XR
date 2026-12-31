package com.nuvio.app.core.xr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class XrOrbiterEdge {
    TopCenter,
    BottomCenter,
    CenterStart,
    CenterEnd,
    BottomStart,
    BottomEnd,
}

data class ActiveXrPicker(
    val key: String,
    val onDismiss: () -> Unit,
    val content: @Composable () -> Unit,
)

@Stable
class XrSidePickerState : XrSidePickerHost {
    var activePicker by mutableStateOf<ActiveXrPicker?>(null)
        private set

    override fun setPickerContent(
        key: String,
        onDismiss: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        activePicker = ActiveXrPicker(
            key = key,
            onDismiss = onDismiss,
            content = content,
        )
    }

    override fun clearPickerContent(key: String) {
        if (activePicker?.key == key) {
            activePicker = null
        }
    }
}

@Composable
fun rememberXrSidePickerHost(): XrSidePickerState = remember { XrSidePickerState() }

@Composable
expect fun ProvideXrEnvironment(content: @Composable () -> Unit)

@Composable
expect fun PlatformSpatialDialog(
    onDismissRequest: () -> Unit,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    usePlatformDefaultWidth: Boolean = true,
    content: @Composable () -> Unit,
)

@Composable
expect fun PlatformOrbiter(
    edge: XrOrbiterEdge,
    offsetX: Dp = 0.dp,
    offsetY: Dp = 0.dp,
    offsetZ: Dp = 24.dp,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit,
)

@Composable
expect fun XrTheaterEnvironmentEffect(
    enabled: Boolean,
    mode: XrTheaterEnvironmentMode,
    customPassthroughOpacity: Float = 0.25f,
)
