package com.nuvio.app.core.xr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.subspace.SceneCoreEntity
import androidx.xr.compose.subspace.SubspaceComposable
import androidx.xr.compose.subspace.draw.scale
import androidx.xr.compose.subspace.layout.MovePolicy
import androidx.xr.compose.subspace.layout.SpatialMoveEventType
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.absoluteOffset
import androidx.xr.compose.subspace.layout.rotate
import androidx.xr.runtime.math.Pose
import androidx.xr.scenecore.Entity
import androidx.xr.scenecore.scene

/**
 * Where the viewer has put Nuvio in the room, and how large the app is.
 *
 * The app and the cinema screen are different panels, and only one exists at a time. Compose for XR keeps the place
 * a panel was dragged to with that panel, so a new one starts where the system first showed the app. That can be
 * behind the viewer by then. [XrPlacedScreen] hands the place on from one to the other.
 */
@Stable
internal class XrScreenPlacement {
    /** Where the current screen is, or the last one was. */
    var place = Place()
        private set

    /** The size the app was dragged to, or null for the default. */
    var appSize: DpSize? by mutableStateOf(null)

    /** Outside Full Space the system places the app, and it starts Full Space right there. */
    fun reset() {
        place = Place()
    }

    /** A screen that appeared at [start] was dragged by [drag] from there. */
    fun moved(start: Place, drag: Place) {
        place = Place(
            pose = Pose(
                translation = start.pose.translation + start.pose.rotation * (drag.pose.translation * start.scale),
                rotation = start.pose.rotation * drag.pose.rotation,
            ),
            scale = start.scale * drag.scale,
        )
    }

    /** Relative to where the system shows the app, in pixels. */
    data class Place(val pose: Pose = Pose.Identity, val scale: Float = 1f)
}

internal val LocalXrScreenPlacement = staticCompositionLocalOf { XrScreenPlacement() }

/**
 * Shows [content] where the last screen was. It has to be movable with the policy it is given.
 *
 * Sizes inside are sizes in the room, whatever the scale of the interface.
 */
@Composable
@SubspaceComposable
internal fun XrPlacedScreen(
    placement: XrScreenPlacement,
    content: @Composable @SubspaceComposable (MovePolicy) -> Unit,
) {
    val session = checkNotNull(LocalSession.current) { "Only used on a headset" }
    val density = LocalXrUnscaledDensity.current ?: LocalDensity.current
    // Fixed for as long as this screen exists. What it is dragged by comes on top.
    val start = remember(placement) { placement.place }
    val movePolicy = remember(placement, start) {
        MovePolicy.system { event ->
            if (event.type == SpatialMoveEventType.End) {
                placement.moved(start, XrScreenPlacement.Place(event.pose, event.scale))
            }
        }
    }
    CompositionLocalProvider(LocalDensity provides density) {
        val offset = start.pose.translation
        SceneCoreEntity(
            factory = { Entity.create(session, name = "NuvioScreen", parent = session.scene.activitySpace) },
            modifier = with(density) {
                SubspaceModifier
                    .absoluteOffset(offset.x.toDp(), offset.y.toDp(), offset.z.toDp())
                    .rotate(start.pose.rotation)
                    .scale(start.scale)
            },
        ) {
            content(movePolicy)
        }
    }
}
