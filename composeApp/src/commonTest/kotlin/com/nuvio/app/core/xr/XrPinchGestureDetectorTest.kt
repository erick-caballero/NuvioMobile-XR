package com.nuvio.app.core.xr

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class XrPinchGestureDetectorTest {
    private class Recorder(override var playbackGesturesEnabled: Boolean = true) : XrPinchListener {
        val events = mutableListOf<String>()
        override fun onPinch() { events += "pinch" }
        override fun onDoublePinch(zone: XrPinchZone) { events += "double $zone" }
        override fun onHoldStart() { events += "hold" }
        override fun onHoldEnd() { events += "release" }
    }

    private val left = XrPinchPoint(0.1f, 0.5f)
    private val center = XrPinchPoint(0.5f, 0.5f)
    private val right = XrPinchPoint(0.9f, 0.5f)

    private fun TestScope.wait(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun holdingPlaysFastUntilRelease() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(center)
        wait(XrPinchGestureDetector.HOLD_DELAY_MS - 50)
        assertEquals(emptyList(), recorder.events)
        wait(100)
        assertEquals(listOf("hold"), recorder.events)
        // Once holding, a drifting hand changes nothing.
        detector.move(right)
        wait(5_000)
        assertEquals(listOf("hold"), recorder.events)
        detector.release(right)
        wait(1_000)
        assertEquals(listOf("hold", "release"), recorder.events)
    }

    @Test
    fun holdAlwaysEndsWhenTrackingIsLostOrThePlayerCloses() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(center)
        wait(600)
        detector.cancel()
        detector.press(center)
        wait(600)
        detector.dispose()
        detector.release(null)
        assertEquals(listOf("hold", "release", "hold", "release"), recorder.events)
    }

    @Test
    fun holdEndsWhenReleasedAwayFromTheScreen() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(center)
        wait(600)
        detector.release(null)
        assertEquals(listOf("hold", "release"), recorder.events)
    }

    @Test
    fun pinchInTheMiddleRespondsImmediately() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(center)
        wait(80)
        detector.release(center)
        assertEquals(listOf("pinch"), recorder.events)
    }

    @Test
    fun doublePinchAtTheSidesSeeksInsteadOfTogglingControls() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        for (point in listOf(left, right)) {
            repeat(2) {
                detector.press(point)
                wait(80)
                detector.release(point)
                wait(120)
            }
            wait(1_000)
        }
        assertEquals(listOf("double Left", "double Right"), recorder.events)
    }

    @Test
    fun singlePinchAtTheSideTogglesAfterTheDoublePinchWindow() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(left)
        wait(80)
        detector.release(left)
        assertEquals(emptyList(), recorder.events)
        wait(XrPinchGestureDetector.DOUBLE_PINCH_WINDOW_MS + 1)
        assertEquals(listOf("pinch"), recorder.events)
    }

    @Test
    fun jitterStillCountsAsAPinchButADragDoesNot() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(center)
        detector.move(XrPinchPoint(0.52f, 0.51f))
        detector.release(XrPinchPoint(0.52f, 0.51f))
        assertEquals(listOf("pinch"), recorder.events)

        detector.press(center)
        detector.move(XrPinchPoint(0.7f, 0.5f))
        wait(2_000)
        detector.release(XrPinchPoint(0.7f, 0.5f))
        wait(1_000)
        assertEquals(listOf("pinch"), recorder.events)
    }

    @Test
    fun lockedControlsOnlyReportPlainPinches() = runTest {
        val recorder = Recorder(playbackGesturesEnabled = false)
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(left)
        wait(2_000)
        detector.release(left)
        assertEquals(listOf("pinch"), recorder.events)
    }

    @Test
    fun aSecondHandDoesNotRestartAHold() = runTest {
        val recorder = Recorder()
        val detector = XrPinchGestureDetector(backgroundScope, recorder)
        detector.press(center)
        wait(600)
        detector.press(left)
        wait(600)
        detector.release(center)
        assertEquals(listOf("hold", "release"), recorder.events)
    }
}
