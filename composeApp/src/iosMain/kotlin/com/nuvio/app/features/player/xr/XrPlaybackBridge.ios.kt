package com.nuvio.app.features.player.xr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

actual class XrPlaybackBridge actual constructor() {
    actual var isCinemaActive: Boolean by mutableStateOf(false)
    actual var spatialAudioEnabled: Boolean by mutableStateOf(true)
}

@Composable
actual fun rememberXrPlaybackBridge(): XrPlaybackBridge = remember { XrPlaybackBridge() }
