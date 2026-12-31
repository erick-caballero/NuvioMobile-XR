package com.nuvio.app.core.xr

import kotlin.test.Test
import kotlin.test.assertEquals

class XrStereoDetectorTest {
    @Test
    fun detectsHalfSideBySideTags() {
        assertEquals(
            XrStereoMode.HalfSideBySide,
            XrStereoDetector.detect(filename = "Movie.2025.1080p.3D.HSBS.BluRay.x264.mkv"),
        )
        assertEquals(
            XrStereoMode.HalfSideBySide,
            XrStereoDetector.detect(streamTitle = "Avatar (H-SBS) 1080p"),
        )
        assertEquals(
            XrStereoMode.HalfSideBySide,
            XrStereoDetector.detect(streamSubtitle = "Half.SBS • TrueHD"),
        )
        assertEquals(
            XrStereoMode.HalfSideBySide,
            XrStereoDetector.detect(filename = "Demo.3D.SBS.mp4", videoWidth = 1920, videoHeight = 1080),
        )
        assertEquals(
            XrStereoMode.HalfSideBySide,
            XrStereoDetector.detect(streamSubtitle = "Side-By-Side 3D"),
        )
    }

    @Test
    fun detectsFullSideBySideTagsAndPromotesWideSbs() {
        assertEquals(
            XrStereoMode.FullSideBySide,
            XrStereoDetector.detect(filename = "Dune.2160p.FSBS.HEVC.mkv"),
        )
        assertEquals(
            XrStereoMode.FullSideBySide,
            XrStereoDetector.detect(streamTitle = "Gravity Full-SBS 3D"),
        )
        assertEquals(
            XrStereoMode.FullSideBySide,
            XrStereoDetector.detect(
                filename = "Concert.3D.SBS.mp4",
                videoWidth = 3840,
                videoHeight = 1080,
            ),
        )
    }

    @Test
    fun detectsHalfAndFullTopBottomTags() {
        assertEquals(
            XrStereoMode.HalfTopBottom,
            XrStereoDetector.detect(filename = "Movie.1080p.3D.HTAB.BluRay.mkv"),
        )
        assertEquals(
            XrStereoMode.HalfTopBottom,
            XrStereoDetector.detect(filename = "Movie.H-OU.1080p.mkv"),
        )
        assertEquals(
            XrStereoMode.HalfTopBottom,
            XrStereoDetector.detect(filename = "Movie.3D.OU.1080p.mkv", videoWidth = 1920, videoHeight = 1080),
        )
        assertEquals(
            XrStereoMode.HalfTopBottom,
            XrStereoDetector.detect(streamSubtitle = "Top-Bottom 3D"),
        )
        assertEquals(
            XrStereoMode.FullTopBottom,
            XrStereoDetector.detect(filename = "IMAX.FTAB.1920x2160.mkv"),
        )
        assertEquals(
            XrStereoMode.FullTopBottom,
            XrStereoDetector.detect(filename = "IMAX.Full-OU.mkv"),
        )
        assertEquals(
            XrStereoMode.FullTopBottom,
            XrStereoDetector.detect(
                filename = "Documentary.3D.TB.mkv",
                videoWidth = 1920,
                videoHeight = 2160,
            ),
        )
    }

    @Test
    fun detectsMvHevcAndSpatialVideo() {
        assertEquals(
            XrStereoMode.MvHevc,
            XrStereoDetector.detect(filename = "Clip.MV-HEVC.2160p.mov"),
        )
        assertEquals(
            XrStereoMode.MvHevc,
            XrStereoDetector.detect(streamTitle = "Spatial Video Demo"),
        )
        assertEquals(
            XrStereoMode.MvHevc,
            XrStereoDetector.detect(videoCodec = "hvc1.2.4.L153.B0"),
        )
        assertEquals(
            XrStereoMode.MvHevc,
            XrStereoDetector.detect(filename = "BluRay.3D.MVC.iso"),
        )
    }

    @Test
    fun avoidsFalsePositivesOnOrdinaryTitles() {
        val ordinaryTitles = listOf(
            "YouTube.Documentary.1080p.mkv",
            "About.Time.2013.2160p.UHD.mkv",
            "Outlander.S01E01.1080p.WEB-DL.mkv",
            "The.Table.2024.1080p.mkv",
            "Obsidian.Horizon.2025.4K.mkv",
            "Standard.2D.Movie.1080p.mkv",
        )
        ordinaryTitles.forEach { title ->
            assertEquals(XrStereoMode.Mono, XrStereoDetector.detect(filename = title), "False positive for $title")
        }
    }

    @Test
    fun resolvesAutoAndManualOverridesAndMapsSurfaceModes() {
        assertEquals(
            XrStereoMode.HalfSideBySide,
            XrStereoDetector.resolve(selected = XrStereoMode.Auto, detected = XrStereoMode.HalfSideBySide),
        )
        assertEquals(
            XrStereoMode.Mono,
            XrStereoDetector.resolve(selected = XrStereoMode.Auto, detected = XrStereoMode.Auto),
        )
        assertEquals(
            XrStereoMode.FullTopBottom,
            XrStereoDetector.resolve(selected = XrStereoMode.FullTopBottom, detected = XrStereoMode.Mono),
        )
        assertEquals(XrResolvedStereoMode.Mono, XrStereoDetector.toSurfaceStereoMode(XrStereoMode.Mono))
        assertEquals(XrResolvedStereoMode.SideBySide, XrStereoDetector.toSurfaceStereoMode(XrStereoMode.HalfSideBySide))
        assertEquals(XrResolvedStereoMode.SideBySide, XrStereoDetector.toSurfaceStereoMode(XrStereoMode.FullSideBySide))
        assertEquals(XrResolvedStereoMode.TopBottom, XrStereoDetector.toSurfaceStereoMode(XrStereoMode.HalfTopBottom))
        assertEquals(XrResolvedStereoMode.TopBottom, XrStereoDetector.toSurfaceStereoMode(XrStereoMode.FullTopBottom))
        assertEquals(XrResolvedStereoMode.MvHevc, XrStereoDetector.toSurfaceStereoMode(XrStereoMode.MvHevc))
    }
}
