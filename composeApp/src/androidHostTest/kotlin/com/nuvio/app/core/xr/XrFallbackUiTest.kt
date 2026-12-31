package com.nuvio.app.core.xr

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.features.player.PlayerSettingsRepository
import com.nuvio.app.features.player.PlayerSettingsStorage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class XrFallbackUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun provideXrEnvironmentFallsBackToNonXrCapabilitiesOnPhoneHost() {
        var caps: XrCapabilitiesState? = null
        var controller: XrSpaceController? = null

        compose.setContent {
            NuvioTheme {
                ProvideXrEnvironment {
                    caps = LocalXrCapabilities.current
                    controller = LocalXrSpaceController.current
                    Text("Fallback Ready")
                }
            }
        }

        compose.onNodeWithText("Fallback Ready").assertIsDisplayed()
        assertEquals(XrCapabilitiesState(), caps)
        assertFalse(caps!!.isXrDevice)
        assertFalse(caps!!.isSpatialUiEnabled)
        assertNull(controller)
    }

    @Test
    fun dialogSurfaceRendersAsStandard2dDialogWhenNotInXrSpatialUi() {
        compose.setContent {
            NuvioTheme {
                ProvideXrEnvironment {
                    DialogSurface(
                        onDismissRequest = {},
                        title = "Test Dialog",
                        message = "2D fallback body",
                    ) {
                        DialogButton(text = "OK", onClick = {})
                    }
                }
            }
        }

        compose.onNodeWithText("Test Dialog").assertIsDisplayed()
        compose.onNodeWithText("2D fallback body").assertIsDisplayed()
        compose.onNodeWithText("OK").assertIsDisplayed()
    }

    @Test
    fun playerSettingsRepositoryPersistsAndReloadsXrPreferences() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        PlayerSettingsStorage.initialize(context)
        PlayerSettingsRepository.clearLocalState()

        PlayerSettingsRepository.setXrAutoEnterFullSpaceOnPlayback(false)
        PlayerSettingsRepository.setXrTheaterEnvironmentMode(XrTheaterEnvironmentMode.CinemaDark)
        PlayerSettingsRepository.setXrPassthroughDimOpacity(0.45f)
        PlayerSettingsRepository.setXrSpatialAudioEnabled(false)
        PlayerSettingsRepository.setXrDefaultStereoMode(XrStereoMode.FullSideBySide)
        PlayerSettingsRepository.setXrScreenSizePreset(XrScreenSizePreset.Imax)

        val savedState = PlayerSettingsRepository.uiState.value
        assertFalse(savedState.xrAutoEnterFullSpaceOnPlayback)
        assertEquals(XrTheaterEnvironmentMode.CinemaDark, savedState.xrTheaterEnvironmentMode)
        assertEquals(0.45f, savedState.xrPassthroughDimOpacity, 0.001f)
        assertFalse(savedState.xrSpatialAudioEnabled)
        assertEquals(XrStereoMode.FullSideBySide, savedState.xrDefaultStereoMode)
        assertEquals(XrScreenSizePreset.Imax, savedState.xrScreenSizePreset)

        // Reset in-memory state and reload from SharedPreferences to verify persistence round-trip.
        PlayerSettingsRepository.clearLocalState()
        assertTrue(PlayerSettingsRepository.uiState.value.xrAutoEnterFullSpaceOnPlayback)
        PlayerSettingsRepository.ensureLoaded()

        val reloadedState = PlayerSettingsRepository.uiState.value
        assertFalse(reloadedState.xrAutoEnterFullSpaceOnPlayback)
        assertEquals(XrTheaterEnvironmentMode.CinemaDark, reloadedState.xrTheaterEnvironmentMode)
        assertEquals(0.45f, reloadedState.xrPassthroughDimOpacity, 0.001f)
        assertFalse(reloadedState.xrSpatialAudioEnabled)
        assertEquals(XrStereoMode.FullSideBySide, reloadedState.xrDefaultStereoMode)
        assertEquals(XrScreenSizePreset.Imax, reloadedState.xrScreenSizePreset)
    }
}
