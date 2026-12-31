package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import com.nuvio.app.core.xr.LocalXrCapabilities
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState

/**
 * For blurring what is behind a panel. Headsets get the plain tint: their window has several times the pixels of a
 * phone and they have to finish each frame sooner, so a blur makes everything that moves behind it stutter.
 */
@Composable
internal fun rememberBackdropHazeState(): HazeState =
    rememberHazeState(blurEnabled = HazeDefaults.blurEnabled() && !LocalXrCapabilities.current.isXrDevice)
