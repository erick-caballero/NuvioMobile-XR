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
import com.nuvio.app.core.xr.XrStereoMode
import com.nuvio.app.core.xr.XrTheaterEnvironmentMode
import com.nuvio.app.features.player.GestureFeedbackIcon
import com.nuvio.app.features.player.GestureFeedbackState
import com.nuvio.app.features.player.PlayerChapter
import com.nuvio.app.features.player.PlayerPlaybackSnapshot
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
        show { XrControlDeck(state(series = series), actions(), width = 900.dp, modifier = Modifier.testTag("deck")) }
        val deck = compose.onNodeWithTag("deck").getUnclippedBoundsInRoot()
        val play = compose.onNode(hasContentDescription("Pause")).getUnclippedBoundsInRoot()
        val offset = (deck.left + deck.right) / 2 - (play.left + play.right) / 2
        assertTrue(abs(offset.value) < 1f, "off by $offset")
    }

    @Test
    fun everyControlIsBigEnoughToHitByLookingAtIt() {
        show {
            XrControlDeck(state(), actions(), width = 900.dp, initialTray = XrDeckTray.More, modifier = Modifier.testTag("deck"))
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
        show { XrControlDeck(state(), actions(), width = 900.dp, initialTray = XrDeckTray.Speed) }
        compose.onNodeWithText("Or pinch and hold the video to play at 2x").assertExists()
        save("deck-speed")
        compose.onNode(hasText("1.5x") and hasClickAction()).performClick()
        assertEquals("speed 1.5", calls.last())
    }

    @Test
    fun screenTrayShowsWhatIsSelected() {
        show { XrControlDeck(state(), actions(), width = 900.dp, initialTray = XrDeckTray.Screen) }
        save("deck-screen")
        compose.onNode(hasText("IMAX") and hasClickAction()).performClick()
        assertEquals("size Imax", calls.last())
    }

    @Test
    fun narrowVideosGetACompactDeck() {
        show { XrControlDeck(state(), actions(), width = 420.dp, modifier = Modifier.testTag("deck")) }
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
                    XrTitleBar(state(), actions(), maxWidth = 760.dp)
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

    private fun state(series: Boolean = true) = XrCinemaUiState(
        title = "The Long Way Round",
        seasonNumber = if (series) 1 else null,
        episodeNumber = if (series) 4 else null,
        episodeTitle = if (series) "Low Orbit" else null,
        playbackSnapshot = PlayerPlaybackSnapshot(
            isLoading = false,
            isPlaying = true,
            durationMs = 3_010_000,
            positionMs = 1_150_000,
            bufferedPositionMs = 1_500_000,
            videoWidth = 3840,
            videoHeight = 2160,
        ),
        displayedPositionMs = 1_150_000,
        showRemainingTime = true,
        controlsVisible = true,
        playerControlsLocked = false,
        lockedOverlayVisible = false,
        gestureFeedback = null,
        holdSpeed = 2f,
        initialLoadCompleted = true,
        showOpeningOverlay = false,
        openingLoadingMessage = null,
        p2pInitialLoadingProgress = null,
        showP2pRebufferStats = false,
        p2pRebufferMessage = null,
        isSeries = series,
        chapters = listOf(PlayerChapter(0, null), PlayerChapter(700_000, null), PlayerChapter(2_100_000, null)),
        activeSkipInterval = null,
        skipsToPostCredits = false,
        skipIntervalDismissed = false,
        nextEpisodeInfo = null,
        showNextEpisodeCard = false,
        nextEpisodeAutoPlaySearching = false,
        nextEpisodeAutoPlaySourceName = null,
        nextEpisodeAutoPlayCountdown = null,
        stillWatchingCountdown = null,
        blurUnwatchedEpisodes = false,
        errorMessage = null,
        selectedStereoMode = XrStereoMode.Auto,
        detectedStereoMode = XrStereoMode.HalfSideBySide,
        effectiveStereoMode = XrStereoMode.HalfSideBySide,
        theaterEnvironmentMode = XrTheaterEnvironmentMode.Dimmed,
        passthroughDimOpacity = 0.25f,
        screenSizePreset = XrScreenSizePreset.Cinema,
        spatialAudioEnabled = true,
        partyAvailable = true,
        partyActive = false,
        canSwitchEngine = true,
        canSubmitIntro = true,
        canShowSources = true,
        canShowEpisodes = series,
        canPlayNextEpisode = series,
        isProtectedDrm = false,
        isLibmpvActive = false,
        showXrSettingsDialog = false,
    )

    private fun actions(): XrCinemaActions {
        fun call(name: String): () -> Unit = { calls += name }
        return XrCinemaActions(
            onInteraction = {},
            onBack = call("back"),
            onTogglePlayback = call("toggle"),
            onSeekBack = call("back 10"),
            onSeekForward = call("forward 10"),
            onScrubChange = {},
            onScrubFinished = {},
            onRuntimeClick = call("runtime"),
            onSubtitleClick = call("subtitles"),
            onSubtitleLongClick = {},
            onAudioClick = call("audio"),
            onSourcesClick = call("sources"),
            onEpisodesClick = call("episodes"),
            onChaptersClick = call("chapters"),
            onSelectSpeed = { calls += "speed $it" },
            onStreamInfoClick = call("info"),
            onSubmitIntroClick = call("intro"),
            onNextEpisodeClick = call("next"),
            onSkipInterval = {},
            onDismissSkipInterval = {},
            onPlayNextEpisode = {},
            onDismissNextEpisode = {},
            onContinueStillWatching = {},
            onExitStillWatching = {},
            onPartyClick = call("party"),
            onSwitchEngineClick = call("engine"),
            onSwitchToExoPlayer = {},
            onLockToggle = call("lock"),
            onOpenXrSettings = call("settings"),
            onDismissXrSettings = {},
            onSelectStereoMode = {},
            onSelectTheaterMode = { calls += "room $it" },
            onPassthroughOpacityChange = {},
            onSelectScreenSize = { calls += "size $it" },
            onToggleSpatialAudio = call("spatial"),
            onRequestHomeSpace = call("home"),
            onDismissError = {},
        )
    }
}
