package com.nuvio.app.features.streams

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.nuvio.app.core.xr.HeadsetTestBase
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Also saves what it renders to `composeApp/build/xr-screens`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w1280dp-h820dp-mdpi")
class XrStreamsLayoutTest : HeadsetTestBase() {
    private fun stream(name: String, description: String) =
        StreamItem(name = name, description = description, url = "https://example.test/$name", addonName = "Torrentio", addonId = "torrentio")

    private val streams = listOf(
        stream("Torrentio 4K DV | HDR", "The.Long.Way.Round.2024.2160p.WEB-DL.DDP5.1.Atmos.DV.HDR.H.265\n24.1 GB  ·  112 seeders"),
        stream("Torrentio 1080p", "The.Long.Way.Round.2024.1080p.BluRay.x264\n9.8 GB  ·  311 seeders"),
        stream("Torrentio 720p", "The.Long.Way.Round.2024.720p.WEB.x264\n1.9 GB  ·  87 seeders"),
    )

    @Test
    fun picksAVersionFromLargeCards() {
        val picked = mutableListOf<String>()
        val state = StreamsUiState(
            groups = listOf(
                AddonStreamGroup("Torrentio", "torrentio", streams),
                AddonStreamGroup("Comet", "comet", emptyList(), isLoading = true),
            ),
        )
        showOnHeadset {
            Box(Modifier.fillMaxSize().testTag("app")) {
                XrStreamsLayout(
                    isEpisode = false, title = "The Long Way Round", logo = null, poster = "poster", background = "art",
                    episodeThumbnail = null, seasonNumber = null, episodeNumber = null, episodeTitle = null,
                    uiState = state, debridEnabled = false, appendInstantServiceToDefaultName = false,
                    resumePositionMs = 1_830_000, resumeProgressFraction = null,
                    onStreamSelected = { stream, _, _ -> picked += stream.streamLabel },
                    onStreamLongPress = {}, onRefresh = {}, floating = false,
                )
            }
        }
        settles()
        val card = compose.onNode(hasText("Torrentio 1080p") and hasClickAction())
        assertTrue(card.getUnclippedBoundsInRoot().height >= 96.dp)
        card.performClick()
        assertEquals(listOf("Torrentio 1080p"), picked)

        val bitmap = compose.onNodeWithTag("app").captureToImage().asAndroidBitmap()
        val file = File("build/xr-screens/streams.png").also { it.parentFile.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun readsTheQualityFromTheName() {
        assertEquals(listOf("4K", "1080p", "720p"), streams.map { it.qualityLabel() })
        assertEquals("4K", stream("Addon", "Film.UHD.BluRay").qualityLabel())
        assertEquals("SD", stream("Addon", "Film.DVDRip").qualityLabel())
        assertNull(stream("Addon", "Film from 2024").qualityLabel())
    }
}
