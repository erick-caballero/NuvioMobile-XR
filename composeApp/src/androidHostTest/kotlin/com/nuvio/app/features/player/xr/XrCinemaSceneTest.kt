package com.nuvio.app.features.player.xr

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.xr.runtime.math.FloatSize2d
import androidx.xr.runtime.math.FloatSize3d
import androidx.xr.runtime.math.Pose
import androidx.xr.runtime.math.Quaternion
import androidx.xr.runtime.math.Vector3
import androidx.xr.scenecore.PanelEntity
import androidx.xr.scenecore.ResizableComponent
import androidx.xr.scenecore.ResizeEvent
import androidx.xr.scenecore.SurfaceEntity
import androidx.xr.scenecore.scene
import androidx.xr.scenecore.testing.ResizableComponentTester
import com.nuvio.app.core.xr.HeadsetTestBase
import com.nuvio.app.core.xr.XrCinemaDialogHost
import com.nuvio.app.core.xr.XrCinemaSizing
import com.nuvio.app.core.xr.XrPinchGestureDetector
import com.nuvio.app.core.xr.XrPinchListener
import com.nuvio.app.core.xr.XrPinchZone
import com.nuvio.app.core.xr.XrSidePickerState
import com.nuvio.app.core.xr.XrStereoFormat
import com.nuvio.app.core.xr.XrStereoPacking
import com.nuvio.app.features.player.GestureFeedbackState
import com.nuvio.app.features.player.skip.NextEpisodeInfo
import com.nuvio.app.features.player.skip.SkipInterval
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w1280dp-h820dp-xhdpi")
class XrCinemaSceneTest : HeadsetTestBase() {
    private var playing by mutableStateOf(false)
    private var state by mutableStateOf(cinemaState())
    private val bridge = XrPlaybackBridge()

    private fun showApp() = showOnHeadset {
        if (playing) {
            val scope = rememberCoroutineScope()
            XrCinemaPlayerHost(
                state = state,
                actions = cinemaActions(),
                xrBridge = bridge,
                pinchDetector = remember {
                    XrPinchGestureDetector(scope = scope, listener = object : XrPinchListener {
                        override val playbackGesturesEnabled = true
                        override fun onPinch() = Unit
                        override fun onDoublePinch(zone: XrPinchZone) = Unit
                        override fun onHoldStart() = Unit
                        override fun onHoldEnd() = Unit
                    })
                },
                sidePickerState = remember { XrSidePickerState() },
                dialogHost = remember { XrCinemaDialogHost() },
            )
        }
    }

    private fun play(value: Boolean = true) {
        compose.runOnIdle { playing = value }
        applyStateChanges()
    }

    @Test
    fun theMovieOpensWhereTheAppWasMovedTo() {
        showApp()
        enterFullSpace()
        val moved = Pose(Vector3(-1.2f, 0.4f, 0.8f), Quaternion.fromEulerAngles(0f, 70f, 0f))
        drag(mainPanel, moved)
        assertSamePlace(moved, mainPanel.placeInRoom())

        play()

        assertSamePlace(moved, videoScreen().placeInRoom())
    }

    @Test
    fun theAppReturnsToWhereTheMovieWas() {
        showApp()
        enterFullSpace()
        play()
        val moved = Pose(Vector3(1f, 0.2f, 0.5f), Quaternion.fromEulerAngles(0f, -50f, 0f))
        drag(videoScreen(), moved)

        play(false)

        assertSamePlace(moved, mainPanel.placeInRoom())
    }

    @Test
    fun everyMoveCountsFromWhereTheLastOneEnded() {
        showApp()
        enterFullSpace()
        drag(mainPanel, Pose(Vector3(1f, 0f, 0f), Quaternion.fromEulerAngles(0f, 90f, 0f)), scale = 2f)
        play()
        // One metre to the right on a screen that is turned by 90 degrees and twice as large.
        drag(videoScreen(), Pose(Vector3(1f, 0f, 0f), Quaternion.Identity))
        play(false)

        assertSamePlace(
            Pose(Vector3(1f, 0f, -2f), Quaternion.fromEulerAngles(0f, 90f, 0f)),
            mainPanel.placeInRoom(),
        )
        assertEquals(2f, mainPanel.scaleInRoom(), 0.01f)
    }

    @Test
    fun theSystemPlacesTheAppAgainAfterHomeSpace() {
        showApp()
        enterFullSpace()
        drag(mainPanel, Pose(Vector3(2f, 0f, 0f)))
        enterHomeSpace()
        enterFullSpace()
        assertSamePlace(Pose.Identity, mainPanel.placeInRoom())
    }

    @Test
    fun theScreenTakesItsNewSizeWhenItIsLetGo() {
        showApp()
        enterFullSpace()
        play()
        val before = screenSize()

        resize(ResizeEvent.ResizeState.START, before)
        resize(ResizeEvent.ResizeState.ONGOING, before * 0.8f)
        assertEquals(before.width, screenSize().width, 0.001f)
        resize(ResizeEvent.ResizeState.END, before * 0.75f)

        assertEquals(before.width * 0.75f, screenSize().width, 0.01f)
        assertEquals(before.height * 0.75f, screenSize().height, 0.01f)
    }

    /** Laying it out would put the outline of the system back to the old size, under the hand that drags it. */
    @Test
    fun playbackDoesNotLayOutTheScreenAgain() {
        showApp()
        enterFullSpace()
        play()
        val dragged = FloatSize3d(0.123f, 0.456f, 0f)
        compose.runOnIdle { resizer().affordanceSize = dragged }

        repeat(3) { tick ->
            compose.runOnIdle {
                state = state.copy(
                    displayedPositionMs = 2_000_000L + tick * 250,
                    playbackSnapshot = state.playbackSnapshot.copy(positionMs = 2_000_000L + tick * 250),
                )
            }
            applyStateChanges()
        }

        assertEquals(dragged, resizer().affordanceSize)
    }

    /** Seen on a headset: they were missing on large screens, and cut off on very small ones. */
    @Test
    fun subtitlesFitOnScreensOfEverySize() {
        compose.runOnIdle { bridge.subtitleOverlayContent = { Box(Modifier.fillMaxSize()) } }
        showApp()
        enterFullSpace()
        play()
        val normal = screenSize()

        for (factor in listOf(0.31f, 0.5f, 1f, 1.4f, 3f)) {
            resize(ResizeEvent.ResizeState.END, normal * factor)
            val screen = screenSize()
            assertEquals(normal.width * factor, screen.width, 0.01f)

            val layer = subtitleLayer()
            assertTrue(layer.isEnabled())
            assertTrue(layer.getPose().translation.z > 0f)
            val pixels = layer.sizeInPixels
            assertTrue(pixels.width <= 2560 && pixels.height <= 1440, "$factor: ${pixels.width} x ${pixels.height}")
            val enlarged = layer.getScale() / session.scene.virtualPixelDensity.pixelsPerMeter
            // The text keeps 3.5% of the height of the picture from its bottom edge.
            val cutOff = (1f - pixels.height * enlarged / screen.height) / 2
            assertTrue(cutOff in 0f..0.03f, "$factor: $cutOff of the bottom is cut off")
        }
    }

    /** The headset sees about 50 degrees in each direction. */
    @Test
    fun theControlsOfAHugeScreenAreInView() {
        showApp()
        enterFullSpace()
        play()
        resize(ResizeEvent.ResizeState.END, screenSize() * 3f)

        val controls = panelsOn(videoScreen()).filter { it.isEnabled() }
        assertTrue(controls.size >= 2)
        val density = compose.activity.resources.displayMetrics.density
        controls.forEach { control ->
            val center = control.getPose().translation * (session.scene.virtualPixelDensity.pixelsPerMeter / density)
            assertTrue(XrCinemaSizing.degreesFromCenter(abs(center.y)) < 32f, "${center.y}dp from the middle")
        }
    }

    /** A crash on the headset: fast playback and jumps confirm themselves on the screen, and going away took the app with it. */
    @Test
    fun whateverAppearsOnTheScreenCanGoAwayAgain() {
        showApp()
        enterFullSpace()
        play()
        val interval = SkipInterval(startTime = 0.0, endTime = 90.0, type = "intro", provider = "test")
        val appearances = mapOf<String, XrCinemaUiState.() -> XrCinemaUiState>(
            "gesture" to { copy(gestureFeedback = GestureFeedbackState(message = "2x", secondaryMessage = "+10 s")) },
            "skip" to { copy(activeSkipInterval = interval) },
            "status" to { copy(showP2pRebufferStats = true, p2pRebufferMessage = "Buffering", p2pInitialLoadingProgress = 0.4f) },
            "locked" to { copy(playerControlsLocked = true, lockedOverlayVisible = true) },
            "next episode" to { copy(isSeries = true, nextEpisodeInfo = NEXT_EPISODE, showNextEpisodeCard = true, nextEpisodeAutoPlayCountdown = 5) },
        )
        val nothing = state.copy(controlsVisible = false)
        compose.runOnUiThread { state = nothing }
        settles()
        compose.mainClock.autoAdvance = false
        val without = panelsOn(videoScreen()).size
        for ((name, appear) in appearances) repeat(2) {
            compose.runOnUiThread { state = nothing.appear() }
            settles()
            assertEquals(without + 1, panelsOn(videoScreen()).size, name)
            compose.runOnUiThread { state = nothing }
            settles()
            assertEquals(without, panelsOn(videoScreen()).size, name)
        }
    }

    @Test
    fun eachEyeOnlyGetsItsOwnPictureWhenThereAreTwo() {
        showApp()
        enterFullSpace()
        compose.runOnIdle { state = state.copy(stereoFormat = XrStereoFormat.Mono) }
        play()
        assertEquals(SurfaceEntity.StereoMode.MONO, videoScreen().stereoMode)

        val modes = mapOf(
            XrStereoPacking.SideBySide to SurfaceEntity.StereoMode.SIDE_BY_SIDE,
            XrStereoPacking.TopBottom to SurfaceEntity.StereoMode.TOP_BOTTOM,
            XrStereoPacking.MultiviewLeftPrimary to SurfaceEntity.StereoMode.MULTIVIEW_LEFT_PRIMARY,
            XrStereoPacking.MultiviewRightPrimary to SurfaceEntity.StereoMode.MULTIVIEW_RIGHT_PRIMARY,
        )
        modes.forEach { (packing, mode) ->
            compose.runOnIdle { state = state.copy(stereoFormat = XrStereoFormat(packing)) }
            applyStateChanges()
            assertEquals(mode, videoScreen().stereoMode)
        }
    }

    private fun screenSize(): FloatSize2d = (videoScreen().shape as SurfaceEntity.Shape.Quad).extents

    private fun subtitleLayer(): PanelEntity =
        panelsOn(videoScreen()).maxBy { it.sizeInPixels.width * it.sizeInPixels.height }

    private fun panelsOn(screen: SurfaceEntity): List<PanelEntity> =
        session.scene.getEntitiesOfType(PanelEntity::class.java).filter { it.parent == screen }

    private fun resizer(): ResizableComponent =
        videoScreen().getComponentsOfType(ResizableComponent::class.java).single()

    private fun resize(resizeState: ResizeEvent.ResizeState, size: FloatSize2d) {
        compose.runOnIdle {
            sceneRule.createTester<ResizableComponentTester>(resizer())
                .triggerOnResizeEvent(ResizeEvent(videoScreen(), resizeState, FloatSize3d(size.width, size.height, 0f)))
        }
        applyStateChanges()
    }

    private operator fun FloatSize2d.times(factor: Float) = FloatSize2d(width * factor, height * factor)

    private fun assertSamePlace(expected: Pose, actual: Pose) {
        val distance = (expected.translation - actual.translation).length
        val angle = Quaternion.angle(expected.rotation, actual.rotation)
        assertTrue(distance < 0.01f && angle < 1f, "expected $expected but was $actual")
    }
}

private val NEXT_EPISODE = NextEpisodeInfo(
    videoId = "series:1:2",
    season = 1,
    episode = 2,
    title = "Next episode",
    thumbnail = null,
    overview = null,
    released = null,
    hasAired = true,
    isWatched = false,
    unairedMessage = null,
)
