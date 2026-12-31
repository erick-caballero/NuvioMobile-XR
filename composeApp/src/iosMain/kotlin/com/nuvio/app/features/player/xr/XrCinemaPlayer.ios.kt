package com.nuvio.app.features.player.xr

import androidx.compose.runtime.Composable
import com.nuvio.app.core.xr.XrCinemaDialogHost
import com.nuvio.app.core.xr.XrPinchGestureDetector
import com.nuvio.app.core.xr.XrSidePickerState

@Composable
internal actual fun XrCinemaPlayerHost(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    xrBridge: XrPlaybackBridge,
    pinchDetector: XrPinchGestureDetector,
    sidePickerState: XrSidePickerState,
    dialogHost: XrCinemaDialogHost,
) = Unit
