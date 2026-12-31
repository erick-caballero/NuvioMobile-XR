package com.nuvio.app.core.xr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf

@Immutable
data class XrCapabilitiesState(
    val isXrDevice: Boolean = false,
    val isSpatialUiEnabled: Boolean = false,
    val isContent3dEnabled: Boolean = false,
    val isAppEnvironmentEnabled: Boolean = false,
    val isPassthroughControlEnabled: Boolean = false,
    val isSpatialAudioEnabled: Boolean = false,
)

/** How a frame carries the pictures of the two eyes. */
enum class XrStereoPacking {
    Mono,
    SideBySide,
    TopBottom,

    /** Two separate pictures from an MV-HEVC decoder. Any other decoder leaves one eye without a picture. */
    MultiviewLeftPrimary,
    MultiviewRightPrimary,
}

/**
 * @param fullSize each eye has a full frame, so the video is twice as wide or tall as the picture.
 * Otherwise both are squeezed into one frame of the normal shape.
 */
@Immutable
data class XrStereoFormat(
    val packing: XrStereoPacking = XrStereoPacking.Mono,
    val fullSize: Boolean = false,
) {
    val isStereoscopic: Boolean get() = packing != XrStereoPacking.Mono

    companion object {
        val Mono = XrStereoFormat()
    }
}

/** What the viewer picked for the current video. */
enum class XrStereoChoice { Auto, Mono, SideBySide, TopBottom }

enum class XrTheaterEnvironmentMode(
    val storageValue: String,
) {
    Passthrough(storageValue = "passthrough"),
    Dimmed(storageValue = "dimmed"),
    CinemaDark(storageValue = "cinema_dark"),
    ;

    companion object {
        fun fromStorage(raw: String?): XrTheaterEnvironmentMode =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: Dimmed
    }
}

enum class XrScreenSizePreset(
    val storageValue: String,
    val shortLabel: String,
    val baseWidthDp: Float,
    val maxHeightDp: Float,
) {
    Compact(storageValue = "compact", shortLabel = "S", baseWidthDp = 960f, maxHeightDp = 600f),
    Standard(storageValue = "standard", shortLabel = "M", baseWidthDp = 1280f, maxHeightDp = 760f),
    Cinema(storageValue = "cinema", shortLabel = "L", baseWidthDp = 1600f, maxHeightDp = 920f),
    Imax(storageValue = "imax", shortLabel = "IMAX", baseWidthDp = 1920f, maxHeightDp = 1080f),
    ;

    companion object {
        fun fromStorage(raw: String?): XrScreenSizePreset =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: Cinema
    }
}

interface XrSpaceController {
    fun requestFullSpace()
    fun requestHomeSpace()
    fun toggleSpaceMode()
}

/**
 * Allows player overlays (audio/subtitle/source/episode/chapter pickers) to render inside the
 * XR Cinema player's floating side orbiter instead of dimming or covering the video panel.
 */
interface XrSidePickerHost {
    fun setPickerContent(key: String, onDismiss: () -> Unit, content: @Composable () -> Unit)
    fun clearPickerContent(key: String)
}

val LocalXrCapabilities = compositionLocalOf { XrCapabilitiesState() }
val LocalXrSpaceController = compositionLocalOf<XrSpaceController?> { null }
val LocalXrCinemaModeActive = compositionLocalOf<MutableState<Boolean>?> { null }
val LocalXrSidePickerHost = compositionLocalOf<XrSidePickerHost?> { null }
val LocalXrCinemaDialogHost = compositionLocalOf<XrCinemaDialogHost?> { null }
