package com.nuvio.app.features.player.xr

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.xr.scenecore.PanelEntity
import androidx.xr.scenecore.scene
import androidx.xr.scenecore.testing.FakePanelEntity
import com.nuvio.app.core.xr.HeadsetTestBase
import com.nuvio.app.core.xr.LocalXrCapabilities
import com.nuvio.app.core.xr.LocalXrSpaceController
import com.nuvio.app.core.xr.XrCinemaDialogHost
import com.nuvio.app.core.xr.XrPinchGestureDetector
import com.nuvio.app.core.xr.XrPinchListener
import com.nuvio.app.core.xr.XrPinchZone
import com.nuvio.app.core.xr.XrSidePickerState
import com.nuvio.app.core.xr.XrSpaceController
import com.nuvio.app.features.player.AndroidPlaybackEngine
import com.nuvio.app.features.player.ExoPlayerSurfaceTestBase
import com.nuvio.app.features.player.FakeExoPlayer
import com.nuvio.app.features.player.PlatformPlayerSurface
import com.nuvio.app.features.player.PlayerEngineController
import com.nuvio.app.features.player.PlayerSettingsRepository
import com.nuvio.app.features.player.PlayerSettingsStorage
import com.nuvio.app.features.player.buildWithAssSupportCompat
import com.nuvio.app.features.player.getAssHandlerCompat
import com.nuvio.tv.libass.media.AssHandler
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The real player and the cinema around it, as the app puts them together. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w1024dp-h640dp-xhdpi")
class XrWatchingTest : HeadsetTestBase() {
    private var watching by mutableStateOf(false)
    private val players = mutableListOf<FakeExoPlayer>()
    private val gestures = mutableListOf<String>()
    private var spaceController: XrSpaceController? = null
    private var returnsHome = false
    private var controller: PlayerEngineController? = null

    @Before
    fun fakePlayer() {
        PlayerSettingsStorage.initialize(RuntimeEnvironment.getApplication())
        PlayerSettingsRepository.ensureLoaded()
        mockkStatic(ExoPlayerSurfaceTestBase.LIBASS_COMPAT)
        every {
            any<ExoPlayer.Builder>().buildWithAssSupportCompat(any(), any(), any(), any(), any(), any())
        } answers { FakeExoPlayer(firstArg()).also(players::add).player }
    }

    @After
    fun realPlayer() = unmockkStatic(ExoPlayerSurfaceTestBase.LIBASS_COMPAT)

    private fun showApp() = showOnHeadset {
        spaceController = LocalXrSpaceController.current
        if (watching) {
            // As the player does for a film that was started from a window.
            DisposableEffect(Unit) { onDispose { if (returnsHome) spaceController?.requestHomeSpace() } }
            val bridge = rememberXrPlaybackBridge()
            val scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalXrPlaybackBridge provides bridge) {
                PlatformPlayerSurface(
                    sourceUrl = "https://example.test/video.mkv",
                    playbackEngine = AndroidPlaybackEngine.ExoPlayer,
                    onControllerReady = { controller = it },
                    onSnapshot = {},
                    onError = {},
                )
                if (LocalXrCapabilities.current.isSpatialUiEnabled) {
                    XrCinemaPlayerHost(
                        state = cinemaState(),
                        actions = cinemaActions(),
                        xrBridge = bridge,
                        pinchDetector = remember {
                            XrPinchGestureDetector(scope = scope, listener = object : XrPinchListener {
                                override val playbackGesturesEnabled = true
                                override fun onPinch() { gestures += "pinch" }
                                override fun onDoublePinch(zone: XrPinchZone) { gestures += "double" }
                                override fun onHoldStart() { gestures += "fast" }
                                override fun onHoldEnd() { gestures += "normal" }
                            })
                        },
                        sidePickerState = remember { XrSidePickerState() },
                        dialogHost = remember { XrCinemaDialogHost() },
                    )
                }
            }
        }
    }

    private fun watch(value: Boolean) {
        compose.runOnUiThread { watching = value }
        settles()
    }

    private fun panels(): List<PanelEntity> =
        session.scene.getEntitiesOfType(PanelEntity::class.java).filter { it.parent == videoScreen() }

    private val PanelEntity.view: View
        get() = PanelEntity::class.java.superclass.declaredMethods.first { it.name.startsWith("getRtEntity") }
            .apply { isAccessible = true }.invoke(this).let { (it as FakePanelEntity).view!! }

    private fun subtitleLayer() = panels().maxBy { it.sizeInPixels.width * it.sizeInPixels.height }

    private fun View.brightPixels(): Int {
        val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap))
        var count = 0
        for (y in 0 until bitmap.height step 2) for (x in 0 until bitmap.width step 2) {
            if (android.graphics.Color.alpha(bitmap.getPixel(x, y)) > 200) count++
        }
        return count
    }

    /** Text drawn before a finished SurfaceView is gone from the layer. Phones draw the text after it. */
    private fun finishDrawing(view: View) {
        SurfaceView::class.java.getDeclaredField("mDrawFinished").apply { isAccessible = true }.setBoolean(view, true)
    }

    private fun View.surfaceViews(): List<SurfaceView> = when (this) {
        is SurfaceView -> listOf(this)
        is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).surfaceViews() }
        else -> emptyList()
    }

    private fun startFilm(subtitles: String) {
        every { any<ExoPlayer>().getAssHandlerCompat() } returns mockk<AssHandler>(relaxed = true)
        showApp(); enterHomeSpace(); watch(true); enterFullSpace(); settles()
        compose.runOnUiThread {
            players.last().embeddedTracks = listOf(
                Format.Builder().setId("1").setLanguage("en").setSampleMimeType(subtitles)
                    .setSelectionFlags(C.SELECTION_FLAG_FORCED or C.SELECTION_FLAG_DEFAULT).build(),
            )
            players.last().reportTracks()
            checkNotNull(controller).selectSubtitleTrack(0)
            players.last().reportTracks()
            assertEquals(subtitles, players.last().selected(C.TRACK_TYPE_TEXT)?.sampleMimeType)
            players.last().reportCues("Hello there, this is a subtitle")
        }
        settles()
    }

    @Test
    fun ordinarySubtitlesAreShownInTheCinema() {
        startFilm(MimeTypes.APPLICATION_SUBRIP)
        assertEquals(emptyList(), subtitleLayer().view.surfaceViews())
        assertTrue(subtitleLayer().view.brightPixels() > 0)
    }

    @Test
    fun theLayerForStyledSubtitlesLeavesTheOthersAlone() {
        startFilm(MimeTypes.TEXT_SSA)
        finishDrawing(subtitleLayer().view.surfaceViews().single())
        assertTrue(subtitleLayer().view.brightPixels() > 0)
    }

    /** Why that layer has to come first. */
    @Test
    fun aSurfaceViewErasesWhatIsBelowIt() {
        compose.setContent {
            Box(Modifier.size(200.dp).testTag("layer")) {
                AndroidView({ View(it).apply { setBackgroundColor(android.graphics.Color.WHITE) } }, Modifier.fillMaxSize())
                AndroidView({ SurfaceView(it).also(::finishDrawing) }, Modifier.fillMaxSize())
            }
        }
        compose.waitForIdle()
        assertEquals(0, compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0).brightPixels())
    }

    /** Remembers whether the app was in the room when the headset was asked to leave Full Space. */
    private fun watchTheWayOut(): () -> Boolean {
        var appWasThere = false
        session.scene.addSpatialCapabilitiesChangedListener { now ->
            if (now.isEmpty()) appWasThere = mainPanel.isEnabled() && mainPanel.parent != null
        }
        return { appWasThere }
    }

    @Test
    fun theAppReturnsBeforeFullSpaceEnds() {
        returnsHome = true
        showApp(); enterHomeSpace(); watch(true); enterFullSpace(); settles()
        assertFalse(mainPanel.isEnabled())
        val appWasThere = watchTheWayOut()

        compose.runOnUiThread { watching = false }
        repeat(2) { settles() }

        assertTrue(appWasThere())
        assertEquals(emptySet(), sceneRule.sceneTester.spatialCapabilities)
        assertTrue(mainPanel.isEnabled())
        assertNotNull(mainPanel.parent)
    }

    @Test
    fun aFilmGoesOnInAWindow() {
        showApp(); enterFullSpace(); watch(true)
        val player = players.last()
        val appWasThere = watchTheWayOut()

        compose.runOnUiThread { checkNotNull(spaceController).requestHomeSpace() }
        repeat(2) { settles() }

        assertTrue(appWasThere())
        assertTrue(mainPanel.isEnabled())
        assertEquals(player, players.last())
        assertTrue(videoScreens().isEmpty())
    }

    @Test
    fun closingAFilmInFullSpaceShowsTheAppThere() {
        showApp(); enterFullSpace(); watch(true); watch(false)
        assertTrue(mainPanel.isEnabled())
        assertNotNull(mainPanel.parent)
    }

    /** The system sends all of these when the ray or the mouse leaves the view of the viewer. */
    @Test
    fun leavingTheScreenEndsFastPlayback() {
        showApp(); enterFullSpace(); watch(true)
        val view = subtitleLayer().view
        fun send(action: Int, x: Float, y: Float, start: Long) = compose.runOnUiThread {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
            event.source = InputDevice.SOURCE_MOUSE
            view.dispatchTouchEvent(event)
        }
        val ways = mapOf<String, (Long) -> Unit>(
            "cancelled" to { send(MotionEvent.ACTION_CANCEL, 0f, 0f, it) },
            "far away" to { send(MotionEvent.ACTION_MOVE, 90_000f, -90_000f, it); send(MotionEvent.ACTION_UP, 90_000f, -90_000f, it) },
        )
        for ((name, leave) in ways) {
            gestures.clear()
            val start = SystemClock.uptimeMillis()
            send(MotionEvent.ACTION_DOWN, view.width / 2f, view.height / 2f, start)
            repeat(2) { settles() }
            leave(start)
            settles()
            assertEquals(listOf("fast", "normal"), gestures, name)
        }
    }
}
