package com.nuvio.app.features.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.PlatformBackHandler
import com.nuvio.app.core.ui.SurfaceEdge
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.xr.LocalXrCapabilities
import com.nuvio.app.core.xr.LocalXrSidePickerHost
import com.nuvio.app.core.xr.PlatformSpatialDialog

@Composable
internal fun PlayerOverlayScaffold(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    overlayTint: Color = Color.Black.copy(alpha = 0.34f),
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable BoxScope.() -> Unit,
) {
    PlatformBackHandler(enabled = visible, onBack = onDismiss)

    if (LocalXrCapabilities.current.isSpatialUiEnabled) {
        val sidePickerHost = LocalXrSidePickerHost.current
        val pickerKey = remember { "xr-overlay-${Any().hashCode()}-${kotlin.random.Random.nextLong()}" }
        val latestContent by rememberUpdatedState(content)
        val latestOnDismiss by rememberUpdatedState(onDismiss)
        if (sidePickerHost != null) {
            DisposableEffect(sidePickerHost, pickerKey, visible) {
                if (visible) {
                    sidePickerHost.setPickerContent(
                        key = pickerKey,
                        onDismiss = { latestOnDismiss() },
                        content = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(contentPadding),
                                content = latestContent,
                            )
                        },
                    )
                } else {
                    sidePickerHost.clearPickerContent(pickerKey)
                }
                onDispose {
                    sidePickerHost.clearPickerContent(pickerKey)
                }
            }
            return
        }
        if (visible) {
            val tokens = MaterialTheme.nuvio
            PlatformSpatialDialog(
                onDismissRequest = onDismiss,
                usePlatformDefaultWidth = false,
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(min = 420.dp, max = 560.dp)
                        .heightIn(max = 680.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = tokens.colors.surfaceElevated,
                    contentColor = tokens.colors.textPrimary,
                    border = BorderStroke(tokens.borders.thin, SurfaceEdge),
                ) {
                    Box(
                        modifier = Modifier.padding(contentPadding),
                        content = content,
                    )
                }
            }
        }
        return
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250)),
        exit = fadeOut(tween(200)),
        modifier = modifier,
    ) {
        val interactionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val horizontalGradient = Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent),
                        )
                        val verticalGradient = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.6f),
                                0.3f to Color.Black.copy(alpha = 0.4f),
                                0.6f to Color.Black.copy(alpha = 0.2f),
                                1f to Color.Transparent,
                            ),
                        )
                        onDrawBehind {
                            drawRect(horizontalGradient)
                            if (overlayTint.alpha > 0f) drawRect(overlayTint)
                            drawRect(verticalGradient)
                        }
                    }
                    .padding(contentPadding),
                content = content,
            )
        }
    }
}
