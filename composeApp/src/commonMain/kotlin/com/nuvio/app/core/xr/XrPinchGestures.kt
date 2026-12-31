package com.nuvio.app.core.xr

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

/** Which part of the screen a pinch landed on. The outer zones seek, the middle one toggles the controls. */
enum class XrPinchZone { Left, Center, Right }

/** Where a pinch ray meets the video, from 0 (left / top) to 1 (right / bottom). */
data class XrPinchPoint(val x: Float, val y: Float)

interface XrPinchListener {
    /** False while loading, on an error or with the controls locked: only plain pinches are reported then. */
    val playbackGesturesEnabled: Boolean

    fun onPinch()
    fun onDoublePinch(zone: XrPinchZone)
    fun onHoldStart()
    fun onHoldEnd()
}

/**
 * Turns the raw press / move / release stream of a headset pinch (or a controller trigger) into the
 * gestures the touch player has: pinch, double pinch and pinch-and-hold.
 *
 * Every hold that starts is guaranteed to end, including when hand tracking is lost ([cancel]) or the
 * screen goes away ([dispose]), so playback can't be left running at 2x.
 */
class XrPinchGestureDetector(
    private val scope: CoroutineScope,
    private val listener: XrPinchListener,
    private val leftBoundary: Float = 0.4f,
    private val rightBoundary: Float = 0.6f,
) {
    private var start: XrPinchPoint? = null
    private var pressed = false
    private var travelled = false
    private var holding = false
    private var holdJob: Job? = null
    private var pendingPinch: Job? = null
    private var isSecondPinch = false

    fun press(point: XrPinchPoint?) {
        // A second hand joining in must not restart the gesture that is already running.
        if (pressed) return
        pressed = true
        travelled = false
        start = point
        isSecondPinch = pendingPinch?.isActive == true
        pendingPinch?.cancel()
        pendingPinch = null
        if (!listener.playbackGesturesEnabled) return
        holdJob = scope.launch {
            delay(HOLD_DELAY_MS)
            holding = true
            listener.onHoldStart()
        }
    }

    fun move(point: XrPinchPoint?) {
        val from = start ?: return
        if (!pressed || holding || travelled || point == null) return
        // Hands are never still while pinching, so this is far more forgiving than touch slop.
        if (hypot(point.x - from.x, point.y - from.y) > MOVE_SLOP) {
            travelled = true
            holdJob?.cancel()
        }
    }

    fun release(point: XrPinchPoint?) {
        if (!pressed) return
        val from = start
        val wasHolding = holding
        val wasSecond = isSecondPinch
        val moved = travelled
        reset()
        when {
            wasHolding -> listener.onHoldEnd()
            // Released off the screen, or dragged: the user backed out.
            moved || point == null -> Unit
            !listener.playbackGesturesEnabled -> listener.onPinch()
            else -> {
                val zone = zoneOf(from ?: point)
                when {
                    // The middle has no double pinch, so it doesn't have to wait for one.
                    zone == XrPinchZone.Center -> listener.onPinch()
                    wasSecond -> listener.onDoublePinch(zone)
                    else -> pendingPinch = scope.launch {
                        delay(DOUBLE_PINCH_WINDOW_MS)
                        pendingPinch = null
                        listener.onPinch()
                    }
                }
            }
        }
    }

    /** The system took the input away, for example because hand tracking was lost. */
    fun cancel() {
        val wasHolding = holding
        reset()
        if (wasHolding) listener.onHoldEnd()
    }

    fun dispose() {
        pendingPinch?.cancel()
        pendingPinch = null
        cancel()
    }

    private fun reset() {
        holdJob?.cancel()
        holdJob = null
        holding = false
        pressed = false
        travelled = false
        isSecondPinch = false
        start = null
    }

    private fun zoneOf(point: XrPinchPoint): XrPinchZone = when {
        point.x < leftBoundary -> XrPinchZone.Left
        point.x > rightBoundary -> XrPinchZone.Right
        else -> XrPinchZone.Center
    }

    companion object {
        const val HOLD_DELAY_MS = 450L
        const val DOUBLE_PINCH_WINDOW_MS = 320L

        /** Share of the screen the ray may wander before a pinch counts as a drag. */
        const val MOVE_SLOP = 0.05f
    }
}

/**
 * Feeds pointer input of a 2D panel into [detector]. The subtitle layer floats in front of the video
 * and receives the pinches meant for it, and libmpv renders into the main panel.
 */
fun Modifier.xrPinchInput(detector: XrPinchGestureDetector): Modifier =
    pointerInput(detector) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            detector.press(down.position.toPinchPoint(size))
            var released = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        released = true
                        detector.release(change.position.toPinchPoint(size).takeIf { it.isOnScreen })
                        break
                    }
                    detector.move(change.position.toPinchPoint(size))
                }
            } finally {
                if (!released) detector.cancel()
            }
        }
    }

private val XrPinchPoint.isOnScreen: Boolean
    get() = x in 0f..1f && y in 0f..1f

private fun Offset.toPinchPoint(size: IntSize): XrPinchPoint =
    XrPinchPoint(
        x = if (size.width > 0) x / size.width else 0.5f,
        y = if (size.height > 0) y / size.height else 0.5f,
    )
