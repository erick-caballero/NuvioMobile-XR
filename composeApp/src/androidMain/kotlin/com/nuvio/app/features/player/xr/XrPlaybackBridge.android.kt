package com.nuvio.app.features.player.xr

import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.xr.scenecore.Entity

actual class XrPlaybackBridge actual constructor() {
    actual var isCinemaActive: Boolean by mutableStateOf(false)
    actual var spatialAudioEnabled: Boolean by mutableStateOf(true)
    var externalSurface: Surface? by mutableStateOf(null)
    var spatialAudioAnchorEntity: Entity? by mutableStateOf(null)
    var subtitleOverlayContent: (@Composable () -> Unit)? by mutableStateOf(null)
}

@Composable
actual fun rememberXrPlaybackBridge(): XrPlaybackBridge = remember { XrPlaybackBridge() }
