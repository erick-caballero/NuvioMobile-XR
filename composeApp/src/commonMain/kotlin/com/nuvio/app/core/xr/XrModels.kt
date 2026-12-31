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

enum class XrStereoMode(
    val storageValue: String,
    val shortBadge: String,
) {
    Auto(storageValue = "auto", shortBadge = "3D AUTO"),
    Mono(storageValue = "mono", shortBadge = "2D"),
    HalfSideBySide(storageValue = "hsbs", shortBadge = "H-SBS"),
    FullSideBySide(storageValue = "fsbs", shortBadge = "F-SBS"),
    HalfTopBottom(storageValue = "htb", shortBadge = "H-TB"),
    FullTopBottom(storageValue = "ftb", shortBadge = "F-TB"),
    MvHevc(storageValue = "mvhevc", shortBadge = "MV-HEVC"),
    ;

    val isStereoscopic: Boolean
        get() = this != Mono && this != Auto

    companion object {
        fun fromStorage(raw: String?): XrStereoMode =
            entries.firstOrNull { it.storageValue.equals(raw?.trim(), ignoreCase = true) } ?: Auto
    }
}

enum class XrResolvedStereoMode {
    Mono,
    SideBySide,
    TopBottom,
    MvHevc,
}

enum class XrTheaterEnvironmentMode(
    val storageValue: String,
) {
    Passthrough(storageValue = "passthrough"),
    Dimmed(storageValue = "dimmed"),
    CinemaDark(storageValue = "cinema_dark"),
    ;

    fun next(): XrTheaterEnvironmentMode = when (this) {
        Passthrough -> Dimmed
        Dimmed -> CinemaDark
        CinemaDark -> Passthrough
    }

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

    fun next(): XrScreenSizePreset = when (this) {
        Compact -> Standard
        Standard -> Cinema
        Cinema -> Imax
        Imax -> Compact
    }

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
