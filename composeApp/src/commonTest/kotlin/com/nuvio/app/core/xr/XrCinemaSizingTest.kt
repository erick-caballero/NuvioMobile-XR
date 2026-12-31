package com.nuvio.app.core.xr

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class XrCinemaSizingTest {
    @Test
    fun matchesNativeAspectRatiosWithoutBlackBars() {
        val scope = XrCinemaSizing.computePanelDimensions(3840, 1606, XrStereoFormat.Mono, XrScreenSizePreset.Cinema)
        assertClose(scope.widthDp / scope.heightDp, 3840f / 1606f)

        val widescreen = XrCinemaSizing.computePanelDimensions(1920, 1080, XrStereoFormat.Mono, XrScreenSizePreset.Standard)
        assertClose(widescreen.widthDp / widescreen.heightDp, 16f / 9f)

        val academy = XrCinemaSizing.computePanelDimensions(1440, 1080, XrStereoFormat.Mono, XrScreenSizePreset.Compact)
        assertClose(academy.widthDp / academy.heightDp, 4f / 3f)
    }

    @Test
    fun adjustsPackedFullStereoAspectRatios() {
        val fullSbs = XrCinemaSizing.computePanelDimensions(3840, 1080, XrStereoFormat(XrStereoPacking.SideBySide, fullSize = true), XrScreenSizePreset.Cinema)
        assertClose(fullSbs.aspectRatio, 16f / 9f)
        assertClose(fullSbs.widthDp / fullSbs.heightDp, 16f / 9f)

        val fullTb = XrCinemaSizing.computePanelDimensions(1920, 2160, XrStereoFormat(XrStereoPacking.TopBottom, fullSize = true), XrScreenSizePreset.Cinema)
        assertClose(fullTb.aspectRatio, 16f / 9f)
        assertClose(fullTb.widthDp / fullTb.heightDp, 16f / 9f)

        val halfSbs = XrCinemaSizing.computePanelDimensions(1920, 1080, XrStereoFormat(XrStereoPacking.SideBySide), XrScreenSizePreset.Cinema)
        assertClose(halfSbs.aspectRatio, 16f / 9f)

        val halfTb = XrCinemaSizing.computePanelDimensions(1920, 1080, XrStereoFormat(XrStereoPacking.TopBottom), XrScreenSizePreset.Cinema)
        assertClose(halfTb.aspectRatio, 16f / 9f)
    }

    @Test
    fun fallsBackAndClampsSafelyAcrossAllPresets() {
        val fallback = XrCinemaSizing.computePanelDimensions(0, 0, XrStereoFormat.Mono, XrScreenSizePreset.Standard)
        assertClose(fallback.aspectRatio, 16f / 9f)

        XrScreenSizePreset.entries.forEach { preset ->
            val dims = XrCinemaSizing.computePanelDimensions(2560, 1080, XrStereoFormat.Mono, preset)
            assertTrue(dims.widthDp in 320f..2200f, "width out of bounds for $preset: ${dims.widthDp}")
            assertTrue(dims.heightDp in 240f..1240f, "height out of bounds for $preset: ${dims.heightDp}")
            assertTrue(dims.widthDp <= preset.baseWidthDp + 0.01f)
            assertTrue(dims.heightDp <= preset.maxHeightDp + 0.01f)
        }

        val extremeWide = XrCinemaSizing.effectiveAspectRatio(5000, 500, XrStereoFormat.Mono)
        assertClose(extremeWide, 3.2f)
        val extremeTall = XrCinemaSizing.effectiveAspectRatio(500, 5000, XrStereoFormat.Mono)
        assertClose(extremeTall, 0.5f)
    }

    @Test
    fun controlsGrowWithTheScreen() {
        assertClose(XrCinemaSizing.controlScale(400f), 1f)
        assertClose(XrCinemaSizing.controlScale(XrScreenSizePreset.Compact.baseWidthDp), 1f)
        assertClose(XrCinemaSizing.controlScale(XrScreenSizePreset.Imax.baseWidthDp), 1.3f)
        val scales = XrScreenSizePreset.entries.map { XrCinemaSizing.controlScale(it.baseWidthDp) }
        assertTrue(scales == scales.sorted() && scales.distinct().size == scales.size)
    }

    @Test
    fun deckNeverOutgrowsTheVideoItBelongsTo() {
        for (width in listOf(320f, 700f, 960f, 1280f, 1600f, 2200f)) {
            assertTrue(XrCinemaSizing.deckWidthDp(width) <= width)
        }
    }

    @Test
    fun nextEpisodeCardStaysClearOfTheDeck() {
        assertTrue(!XrCinemaSizing.cardFitsBesideDeck(panelWidthDp = 960f, cardWidthDp = 300f))
        assertTrue(XrCinemaSizing.cardFitsBesideDeck(panelWidthDp = 1920f, cardWidthDp = 300f))
    }

    @Test
    fun pickersNextToLargeScreensMoveBackIntoView() {
        // Google's own example: 1024dp is 1556mm wide at 1.75m.
        assertClose(XrCinemaSizing.degreesFromCenter(1024f), 41.63f, 0.1f)
        assertTrue(XrCinemaSizing.pickerFitsBesideScreen(XrScreenSizePreset.Compact.baseWidthDp, 480f))
        assertTrue(!XrCinemaSizing.pickerFitsBesideScreen(XrScreenSizePreset.Imax.baseWidthDp, 624f))
    }

    @Test
    fun draggedSizeKeepsTheShapeOfTheVideo() = with(XrCinemaSizing) {
        val panel = computePanelDimensions(3840, 1606, XrStereoFormat.Mono, XrScreenSizePreset.Standard)
        for (scale in listOf(0.1f, 0.7f, 1f, 1.4f, 9f)) {
            val scaled = panel.scaledBy(scale)
            assertClose(scaled.widthDp / scaled.heightDp, panel.widthDp / panel.heightDp)
            assertTrue(scaled.widthDp in 320f..5000.5f && scaled.heightDp in 239.5f..2820.5f, "$scale -> $scaled")
        }
    }

    @Test
    fun controlsOfAVeryLargeScreenStayInView() {
        assertTrue(XrCinemaSizing.pulledIntoViewDp(XrScreenSizePreset.Cinema.maxHeightDp / 2 + 140f) == null)
        val pulledIn = checkNotNull(XrCinemaSizing.pulledIntoViewDp(1500f))
        assertClose(XrCinemaSizing.degreesFromCenter(pulledIn), 25f, 0.1f)
    }

    private fun assertClose(actual: Float, expected: Float, tolerance: Float = 0.01f) {
        assertTrue(abs(actual - expected) <= tolerance, "Expected $expected ± $tolerance but got $actual")
    }
}
