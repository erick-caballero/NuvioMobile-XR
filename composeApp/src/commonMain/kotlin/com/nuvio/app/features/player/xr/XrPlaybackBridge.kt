package com.nuvio.app.features.player.xr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

expect class XrPlaybackBridge() {
    var isCinemaActive: Boolean
    var spatialAudioEnabled: Boolean
}

@Composable
expect fun rememberXrPlaybackBridge(): XrPlaybackBridge

val LocalXrPlaybackBridge = compositionLocalOf<XrPlaybackBridge?> { null }
