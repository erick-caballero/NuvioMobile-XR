package com.nuvio.app.features.player.xr

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.core.xr.XrCinemaSizing
import com.nuvio.app.core.xr.XrScaled
import com.nuvio.app.core.xr.XrScreenSizePreset
import com.nuvio.app.core.xr.XrStereoFormat
import com.nuvio.app.features.player.GestureFeedbackIcon
import com.nuvio.app.features.player.GestureFeedbackState
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Also saves what it renders to `composeApp/build/xr-screens`, to look at the controls without a headset. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w1600dp-h760dp-mdpi")
class XrControlDeckTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    @Test
    fun playIsInTheMiddleForSeries() {
        assertPlayCentered(series = true)
        save("deck")
    }

    @Test
    fun playIsInTheMiddleForFilms() {
        assertPlayCentered(series = false)
        save("deck-film")
    }

    private fun assertPlayCentered(series: Boolean) {
        show { XrControlDeck(cinemaState(series = series), cinemaActions(calls), width = 900.dp, modifier = Modifier.testTag("deck")) }
        val deck = compose.onNodeWithTag("deck").getUnclippedBoundsInRoot()
        val play = compose.onNode(hasContentDescription("Pause")).getUnclippedBoundsInRoot()
        val offset = (deck.left + deck.right) / 2 - (play.left + play.right) / 2
        assertTrue(abs(offset.value) < 1f, "off by $offset")
    }

    @Test
    fun everyControlIsBigEnoughToHitByLookingAtIt() {
        show {
            XrControlDeck(cinemaState(), cinemaActions(calls), width = 900.dp, initialTray = XrDeckTray.More, modifier = Modifier.testTag("deck"))
        }
        val controls = compose.onAllNodes(hasClickAction())
        val count = controls.fetchSemanticsNodes().size
        assertTrue(count >= 15, "only $count")
        repeat(count) { index ->
            val bounds = controls[index].getUnclippedBoundsInRoot()
            assertTrue(bounds.width >= 56.dp && bounds.height >= 56.dp, "$index is ${bounds.width} x ${bounds.height}")
        }
        save("deck-more")
    }

    @Test
    fun speedIsPickedDirectly() {
        show { XrControlDeck(cinemaState(), cinemaActions(calls), width = 900.dp, initialTray = XrDeckTray.Speed) }
        compose.onNodeWithText("Or pinch and hold the video to play at 2x").assertExists()
        save("deck-speed")
        compose.onNode(hasText("1.5x") and hasClickAction()).performClick()
        assertEquals("speed 1.5", calls.last())
    }

    @Test
    fun screenTrayShowsWhatIsSelected() {
        show { XrControlDeck(cinemaState(), cinemaActions(calls), width = 900.dp, initialTray = XrDeckTray.Screen) }
        save("deck-screen")
        compose.onNode(hasText("IMAX") and hasClickAction()).performClick()
        assertEquals("size Imax", calls.last())
        compose.onNodeWithText("This video is in 3D.").assertExists()
        compose.onNode(hasText("Off") and hasClickAction()).performClick()
        assertEquals("3d Mono", calls.last())
    }

    @Test
    fun flatVideosLeadToTheWindowWhereAndroidConvertsThem() {
        val flat = cinemaState().copy(detectedStereo = XrStereoFormat.Mono, stereoFormat = XrStereoFormat.Mono)
        show { XrControlDeck(flat, cinemaActions(calls), width = 900.dp, initialTray = XrDeckTray.Screen) }
        save("deck-screen-2d")
        compose.onNode(hasText("Off") and hasClickAction()).assertDoesNotExist()
        compose.onNode(hasText("Watch in a window") and hasClickAction()).performClick()
        assertEquals("home", calls.last())
    }

    @Test
    fun narrowVideosGetACompactDeck() {
        show { XrControlDeck(cinemaState(), cinemaActions(calls), width = 420.dp, modifier = Modifier.testTag("deck")) }
        val deck = compose.onNodeWithTag("deck").getUnclippedBoundsInRoot()
        val play = compose.onNode(hasContentDescription("Pause")).getUnclippedBoundsInRoot()
        assertTrue(play.left >= deck.left && play.right <= deck.right)
        save("deck-compact")
    }

    @Test
    fun rendersEverythingAroundTheScreen() {
        val scale = XrCinemaSizing.controlScale(XrScreenSizePreset.Cinema.baseWidthDp)
        show {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                XrScaled(scale) {
                    XrTitleBar(cinemaState(), cinemaActions(calls), maxWidth = 760.dp)
                    XrGestureHud(GestureFeedbackState(message = "2x", icon = GestureFeedbackIcon.SeekForward))
                    XrStatusPill("Connecting to peers", progress = 0.4f)
                    XrUnlockPill(onUnlock = {})
                }
            }
        }
        save("pills")
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            NuvioTheme {
                // A bright room, which is the hardest background for glass.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFFFFF), Color(0xFFBFD8EA), Color(0xFFE8D3B4), Color(0xFF6E7F63)),
                                start = Offset.Zero,
                                end = Offset(1600f, 760f),
                            ),
                        )
                        .testTag("room")
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) { content() }
            }
        }
        compose.waitForIdle()
    }

    private fun save(name: String) {
        val file = File("build/xr-screens/$name.png")
        file.parentFile.mkdirs()
        val bitmap = compose.onNodeWithTag("room").captureToImage().asAndroidBitmap()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
