package com.nuvio.app.core.xr

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class XrCinemaSizingTest {
    @Test
    fun matchesNativeAspectRatiosWithoutBlackBars() {
        val scope = XrCinemaSizing.computePanelDimensions(3840, 1606, XrStereoMode.Mono, XrScreenSizePreset.Cinema)
        assertClose(scope.widthDp / scope.heightDp, 3840f / 1606f)

        val widescreen = XrCinemaSizing.computePanelDimensions(1920, 1080, XrStereoMode.Mono, XrScreenSizePreset.Standard)
        assertClose(widescreen.widthDp / widescreen.heightDp, 16f / 9f)

        val academy = XrCinemaSizing.computePanelDimensions(1440, 1080, XrStereoMode.Mono, XrScreenSizePreset.Compact)
        assertClose(academy.widthDp / academy.heightDp, 4f / 3f)
    }

    @Test
    fun adjustsPackedFullStereoAspectRatios() {
        val fullSbs = XrCinemaSizing.computePanelDimensions(3840, 1080, XrStereoMode.FullSideBySide, XrScreenSizePreset.Cinema)
        assertClose(fullSbs.aspectRatio, 16f / 9f)
        assertClose(fullSbs.widthDp / fullSbs.heightDp, 16f / 9f)

        val fullTb = XrCinemaSizing.computePanelDimensions(1920, 2160, XrStereoMode.FullTopBottom, XrScreenSizePreset.Cinema)
        assertClose(fullTb.aspectRatio, 16f / 9f)
        assertClose(fullTb.widthDp / fullTb.heightDp, 16f / 9f)

        val halfSbs = XrCinemaSizing.computePanelDimensions(1920, 1080, XrStereoMode.HalfSideBySide, XrScreenSizePreset.Cinema)
        assertClose(halfSbs.aspectRatio, 16f / 9f)

        val halfTb = XrCinemaSizing.computePanelDimensions(1920, 1080, XrStereoMode.HalfTopBottom, XrScreenSizePreset.Cinema)
        assertClose(halfTb.aspectRatio, 16f / 9f)
    }

    @Test
    fun fallsBackAndClampsSafelyAcrossAllPresets() {
        val fallback = XrCinemaSizing.computePanelDimensions(0, 0, XrStereoMode.Mono, XrScreenSizePreset.Standard)
        assertClose(fallback.aspectRatio, 16f / 9f)

        XrScreenSizePreset.entries.forEach { preset ->
            val dims = XrCinemaSizing.computePanelDimensions(2560, 1080, XrStereoMode.Mono, preset)
            assertTrue(dims.widthDp in 320f..2200f, "width out of bounds for $preset: ${dims.widthDp}")
            assertTrue(dims.heightDp in 240f..1240f, "height out of bounds for $preset: ${dims.heightDp}")
            assertTrue(dims.widthDp <= preset.baseWidthDp + 0.01f)
            assertTrue(dims.heightDp <= preset.maxHeightDp + 0.01f)
        }

        val extremeWide = XrCinemaSizing.effectiveAspectRatio(5000, 500, XrStereoMode.Mono)
        assertClose(extremeWide, 3.2f)
        val extremeTall = XrCinemaSizing.effectiveAspectRatio(500, 5000, XrStereoMode.Mono)
        assertClose(extremeTall, 0.5f)
    }

    private fun assertClose(actual: Float, expected: Float, tolerance: Float = 0.01f) {
        assertTrue(abs(actual - expected) <= tolerance, "Expected $expected ± $tolerance but got $actual")
    }
}
