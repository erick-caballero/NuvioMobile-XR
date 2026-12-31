package com.nuvio.app

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.xr.scenecore.PanelEntity
import androidx.xr.scenecore.scene
import com.nuvio.app.core.ui.rememberPlatformBack
import com.nuvio.app.core.xr.HeadsetTestBase
import com.nuvio.app.core.xr.XrScaled
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w1280dp-h820dp-mdpi")
class XrNavigationBarTest : HeadsetTestBase() {
    private val calls = mutableListOf<String>()

    private fun showBar(tab: AppScreenTab, canGoBack: Boolean) = showOnHeadset {
        BackHandler { calls += "went back" }
        val back = checkNotNull(rememberPlatformBack())
        Box(Modifier.fillMaxSize().background(Color(0xFFBFD8EA)).testTag("room"), Alignment.Center) {
            XrScaled {
                XrNavigationBar(
                    selectedTab = tab,
                    canGoBack = canGoBack,
                    onBack = back,
                    onTabSelected = { calls += it.name },
                    onHomeSpace = { calls += "home space" },
                )
            }
        }
    }

    private fun item(label: String) = compose.onNode(hasText(label) and hasClickAction())

    @Test
    fun leadsBackAndToEveryTabFromAnyScreen() {
        showBar(AppScreenTab.Search, canGoBack = true)
        listOf("Back", "Home", "Library", "Multitask").forEach { item(it).assertIsEnabled().performClick() }
        compose.waitForIdle()
        assertEquals(listOf("went back", "Home", "Library", "home space"), calls)

        val file = File("build/xr-screens/bar.png").also { it.parentFile.mkdirs() }
        val bitmap = compose.onNodeWithTag("room").captureToImage().asAndroidBitmap()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun thereIsNoWayBackFromHome() {
        showBar(AppScreenTab.Home, canGoBack = false)
        item("Back").assertIsNotEnabled()
    }

    @Test
    fun floatsBelowTheAppInFullSpaceOnly() {
        showOnHeadset {
            XrNavigationOrbiter(AppScreenTab.Home, canGoBack = false, onBack = {}, onTabSelected = {})
        }
        enterHomeSpace()
        fun bars() = session.scene.getEntitiesOfType(PanelEntity::class.java)
            .filter { it !== mainPanel && it.parent == mainPanel }
        assertTrue(bars().isEmpty())

        enterFullSpace()

        val bar = bars().single()
        assertTrue(bar.isEnabled())
        assertTrue(bar.getPose().translation.y + bar.size.height / 2 < -mainPanel.size.height / 2)
        assertTrue(bar.size.width < mainPanel.size.width)
    }
}
