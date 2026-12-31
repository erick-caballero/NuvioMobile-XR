package com.nuvio.app.core.xr

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How much larger the app is drawn on a headset. Its smallest labels are sized for a phone in the hand
 * and fall short of the 14dp Android XR asks for on a panel 1.75m away.
 */
const val XR_UI_SCALE = 1.15f

/** The widest a form or a settings list gets. Wider, a switch is too far from the label it belongs to. */
private val XrReadableWidth = 840.dp
private val XrButtonMaxWidth = 420.dp

/** The density before [XrScaled], for placing things in the room, where 1dp has a fixed size. */
val LocalXrUnscaledDensity = compositionLocalOf<Density?> { null }

/**
 * Enlarges everything inside by [scale], text and touch targets alike. Dialogs and orbiters are
 * separate panels that start over with the density of the device, so each needs its own.
 */
@Composable
fun XrScaled(scale: Float = XR_UI_SCALE, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalXrUnscaledDensity provides (LocalXrUnscaledDensity.current ?: density),
        LocalDensity provides Density(density.density * scale, density.fontScale),
        content = content,
    )
}

/** Fills the width like on a phone, but keeps a button on a wide headset panel the size of a button. */
@Composable
fun Modifier.fillButtonWidth(): Modifier =
    if (LocalXrCapabilities.current.isXrDevice) {
        fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = XrButtonMaxWidth)
            .fillMaxWidth()
    } else {
        fillMaxWidth()
    }

/**
 * Side padding for a list of settings or a form. On a headset it grows with the panel so the content
 * stays readable in the middle. [reservedWidth] is taken by something next to the list.
 */
@Composable
fun readableSidePadding(minimum: Dp, reservedWidth: Dp = 0.dp): Dp {
    if (!LocalXrCapabilities.current.isXrDevice) return minimum
    val panelWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return maxOf(minimum, (panelWidth - reservedWidth - XrReadableWidth) / 2)
}
