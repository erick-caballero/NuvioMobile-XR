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

class XrCinemaDialog(
    val key: Any,
    val dismissOnClickOutside: Boolean,
    val onDismissRequest: () -> Unit,
    val onBack: () -> Unit = onDismissRequest,
    val content: @Composable () -> Unit,
)

/**
 * Shows dialogs in front of the cinema screen.
 *
 * `SpatialDialog` attaches to the app's main panel. The cinema screen replaces that panel, and Android
 * XR neither draws nor sends input to anything attached to a hidden panel, so dialogs opened during
 * playback would be invisible. While [isAttached], [PlatformSpatialDialog] hands them over to the
 * cinema player instead.
 */
@Stable
class XrCinemaDialogHost {
    private var dialogs by mutableStateOf(emptyList<XrCinemaDialog>())

    var isAttached by mutableStateOf(false)

    val current: XrCinemaDialog?
        get() = dialogs.lastOrNull()

    fun show(dialog: XrCinemaDialog) {
        dialogs = dialogs.filterNot { it.key == dialog.key } + dialog
    }

    fun hide(key: Any) {
        dialogs = dialogs.filterNot { it.key == key }
    }

    /** A pinch on the video while a dialog is open. Returns false when there is no dialog. */
    fun onClickOutside(): Boolean {
        val dialog = current ?: return false
        if (dialog.dismissOnClickOutside) dialog.onDismissRequest()
        return true
    }
}

@Composable
fun rememberXrCinemaDialogHost(): XrCinemaDialogHost = remember { XrCinemaDialogHost() }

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

/** Floats [content] outside [edge] of the main panel, [gap] away from it. */
@Composable
expect fun PlatformOrbiter(
    edge: XrOrbiterEdge,
    gap: Dp = XrCinemaSizing.ORBITER_GAP_DP.dp,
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
