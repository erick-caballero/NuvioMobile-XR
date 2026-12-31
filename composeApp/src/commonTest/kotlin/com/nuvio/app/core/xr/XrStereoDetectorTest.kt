package com.nuvio.app.core.xr

import kotlin.test.Test
import kotlin.test.assertEquals

class XrStereoDetectorTest {
    private val halfSbs = XrStereoFormat(XrStereoPacking.SideBySide)
    private val fullSbs = XrStereoFormat(XrStereoPacking.SideBySide, fullSize = true)
    private val halfTb = XrStereoFormat(XrStereoPacking.TopBottom)
    private val fullTb = XrStereoFormat(XrStereoPacking.TopBottom, fullSize = true)

    private fun detect(name: String, width: Int = 1920, height: Int = 1080, packing: XrStereoPacking? = null) =
        XrStereoDetector.detect(packing, listOf(name), width, height)

    @Test
    fun readsTheNamesOf3dReleases() {
        val names = mapOf(
            "Movie.2025.1080p.3D.HSBS.BluRay.x264.mkv" to halfSbs,
            "Avatar (H-SBS) 1080p" to halfSbs,
            "Half.SBS • TrueHD" to halfSbs,
            "Demo.3D.SBS.mp4" to halfSbs,
            "Side-By-Side 3D" to halfSbs,
            "Dune.2160p.FSBS.HEVC.mkv" to fullSbs,
            "Gravity Full-SBS 3D" to fullSbs,
            "Movie.1080p.3D.HTAB.BluRay.mkv" to halfTb,
            "Movie.H-OU.1080p.mkv" to halfTb,
            "Movie.3D.OU.1080p.mkv" to halfTb,
            "Top-Bottom 3D" to halfTb,
            "IMAX.FTAB.1920x2160.mkv" to fullTb,
            "IMAX.Full-OU.mkv" to fullTb,
        )
        names.forEach { (name, expected) -> assertEquals(expected, detect(name), name) }
    }

    @Test
    fun theFrameTellsWhetherEachEyeHasAFullPicture() {
        assertEquals(fullSbs, detect("Concert.3D.SBS.mp4", 3840, 1080))
        assertEquals(fullSbs, detect("Mislabeled.3D.HSBS.mkv", 3840, 1080))
        assertEquals(halfSbs, detect("Scope.3D.HSBS.mkv", 1920, 804))
        assertEquals(fullTb, detect("Documentary.3D.TB.mkv", 1920, 2160))
        assertEquals(fullTb, detect("Scope.3D.OU.mkv", 1920, 1608))
    }

    @Test
    fun ordinaryVideosStayFlat() {
        val names = listOf(
            "YouTube.Documentary.1080p.mkv",
            "About.Time.2013.2160p.UHD.mkv",
            "Outlander.S01E01.1080p.WEB-DL.mkv",
            "The.Table.2024.1080p.mkv",
            "Obsidian.Horizon.2025.4K.mkv",
            "Standard.2D.Movie.1080p.mkv",
            "Korean.Drama.E05.SBS.1080p.WEB-DL.mkv",
        )
        names.forEach { assertEquals(XrStereoFormat.Mono, detect(it), it) }
    }

    /** The headset leaves the right eye without a picture when it is told to expect a second one that never comes. */
    @Test
    fun aNameAloneNeverPromisesTwoPicturesFromTheDecoder() {
        listOf("Clip.MV-HEVC.2160p.mov", "Spatial Video Demo", "BluRay.3D.MVC.mkv").forEach { name ->
            assertEquals(XrStereoFormat.Mono, detect(name), name)
        }
        assertEquals(
            XrStereoFormat(XrStereoPacking.MultiviewLeftPrimary),
            detect("Holiday.mov", packing = XrStereoPacking.MultiviewLeftPrimary),
        )
    }

    @Test
    fun theFileKnowsBetterThanItsName() {
        assertEquals(halfTb, detect("Movie.3D.HSBS.mkv", packing = XrStereoPacking.TopBottom))
        // Many tools write "not 3D" without looking, so a clear name still counts.
        assertEquals(halfSbs, detect("Movie.3D.HSBS.mkv", packing = XrStereoPacking.Mono))
    }

    @Test
    fun theViewerCanOverrideIt() {
        fun resolve(choice: XrStereoChoice, detected: XrStereoFormat, width: Int = 1920, height: Int = 1080) =
            XrStereoDetector.resolve(choice, detected, width, height)
        assertEquals(halfSbs, resolve(XrStereoChoice.Auto, halfSbs))
        assertEquals(XrStereoFormat.Mono, resolve(XrStereoChoice.Mono, halfSbs))
        assertEquals(halfSbs, resolve(XrStereoChoice.SideBySide, XrStereoFormat.Mono))
        assertEquals(fullSbs, resolve(XrStereoChoice.SideBySide, XrStereoFormat.Mono, 3840, 1080))
        assertEquals(fullTb, resolve(XrStereoChoice.TopBottom, XrStereoFormat.Mono, 1920, 2160))
        assertEquals(fullTb, resolve(XrStereoChoice.TopBottom, fullTb, 0, 0))
    }
}
