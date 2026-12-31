package com.nuvio.app.core.xr

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.NuvioPrimaryButton
import com.nuvio.app.core.ui.NuvioTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A headset panel is wider than any phone or tablet: these are laid out at 1600dp. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w1600dp-h900dp-mdpi")
class XrLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    private fun setContent(capabilities: XrCapabilitiesState, content: @Composable () -> Unit) {
        compose.setContent {
            NuvioTheme {
                CompositionLocalProvider(LocalXrCapabilities provides capabilities, content = content)
            }
        }
    }

    private fun widthOf(text: String) =
        compose.onNode(hasText(text) and hasClickAction()).getUnclippedBoundsInRoot().width

    @Test
    fun signOutButtonIsNotStretchedAcrossAHeadsetPanel() {
        setContent(XrCapabilitiesState(isXrDevice = true)) {
            Column { NuvioPrimaryButton("Sign out") }
        }
        assertEquals(420.dp, widthOf("Sign out"))
    }

    @Test
    fun buttonsStillFillPhonesAndTablets() {
        setContent(XrCapabilitiesState()) {
            Column { NuvioPrimaryButton("Sign out") }
        }
        assertEquals(1600.dp, widthOf("Sign out"))
    }

    @Test
    fun floatingDialogsAreNotStretchedAcrossTheRoom() {
        setContent(XrCapabilitiesState(isXrDevice = true, isSpatialUiEnabled = true)) {
            DialogSurface(onDismissRequest = {}, title = "Sign out?") {
                DialogButton(text = "Sign out", onClick = {})
            }
        }
        assertTrue(widthOf("Sign out") <= 560.dp, "was ${widthOf("Sign out")}")
    }

    @Test
    fun dialogsOpenedDuringCinemaPlaybackGoToTheCinemaScreen() {
        // The main panel, where a SpatialDialog would attach, is hidden then.
        val host = XrCinemaDialogHost().apply { isAttached = true }
        var open by mutableStateOf(true)
        setContent(XrCapabilitiesState(isXrDevice = true, isSpatialUiEnabled = true)) {
            CompositionLocalProvider(LocalXrCinemaDialogHost provides host) {
                if (open) {
                    DialogSurface(onDismissRequest = { open = false }, title = "3D settings") {
                        DialogButton(text = "Done", onClick = {})
                    }
                }
            }
            host.current?.content?.invoke()
        }
        compose.onNodeWithText("3D settings").assertExists()

        // A pinch on the video next to it.
        compose.runOnIdle { assertTrue(host.onClickOutside()) }
        compose.onNodeWithText("3D settings").assertDoesNotExist()
        compose.runOnIdle {
            assertNull(host.current)
            assertFalse(host.onClickOutside())
        }
    }

    @Test
    fun glassKeepsTextReadableInFrontOfASunlitWindow() {
        for (tint in listOf(XrGlass.TintTop, XrGlass.TintBottom, XrGlass.DenseTintTop, XrGlass.DenseTintBottom)) {
            val glass = XrGlass.Sheen.compositeOver(tint.compositeOver(Color.White))
            val button = XrGlass.ButtonIdle.compositeOver(glass)
            assertTrue(contrast(XrGlass.ContentColor, glass) >= 4.5, "text on $tint")
            assertTrue(contrast(XrGlass.SecondaryContentColor, glass) >= 4.5, "secondary text on $tint")
            assertTrue(contrast(XrGlass.ContentColor, button) >= 4.5, "button text on $tint")
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05) / (low + 0.05)
    }
}
