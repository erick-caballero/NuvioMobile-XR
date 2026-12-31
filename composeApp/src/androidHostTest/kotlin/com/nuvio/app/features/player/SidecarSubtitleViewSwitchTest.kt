package com.nuvio.app.features.player

import android.app.Application
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.common.text.Cue
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.ui.SubtitleView
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** The cinema screen of a headset has a subtitle view of its own, which replaces the one of the player. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SidecarSubtitleViewSwitchTest {
    private val scope = CoroutineScope(Dispatchers.Main)
    private var positionMs = 1_500L
    private val player = mockk<Player>(relaxed = true) { every { currentPosition } answers { positionMs } }
    private val controller = SidecarSubtitleController(scope = scope, getPlayer = { player })
    private val cues = listOf(
        CuesWithTiming(listOf(Cue.Builder().setText("first").build()), 1_000_000L, 2_000_000L),
        CuesWithTiming(listOf(Cue.Builder().setText("second").build()), 5_000_000L, 2_000_000L),
    )

    @After
    fun stop() = scope.cancel()

    @Test
    fun addonSubtitlesMoveToTheNewView() {
        val onThePlayer = SubtitleView(RuntimeEnvironment.getApplication())
        val inTheCinema = SubtitleView(RuntimeEnvironment.getApplication())
        controller.bindSubtitleView(onThePlayer)
        controller.startPreparedSidecarSubtitle("https://example.test/a.srt", cues)
        assertEquals(listOf("first"), onThePlayer.texts())

        // The line being spoken appears at once, not only the next one.
        controller.bindSubtitleView(inTheCinema)
        assertEquals(listOf("first"), inTheCinema.texts())

        positionMs = 5_500L
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300))
        assertEquals(listOf("second"), inTheCinema.texts())
    }

    @Test
    fun addonSubtitlesChosenBeforeThereIsAViewAppearInTheFirstOne() {
        controller.startPreparedSidecarSubtitle("https://example.test/a.srt", cues)
        val view = SubtitleView(RuntimeEnvironment.getApplication())
        controller.bindSubtitleView(view)
        assertEquals(listOf("first"), view.texts())
    }

    private fun SubtitleView.texts(): List<String> {
        val field = SubtitleView::class.java.getDeclaredField("cues").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        return (field.get(this) as List<Cue>).map { it.text.toString() }
    }
}
