package com.nuvio.app.features.player.xr

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import com.nuvio.app.core.xr.XrStereoPacking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VideoStereoPackingTest {
    private fun packing(mimeType: String, stereoMode: Int = Format.NO_VALUE, decoder: String? = "ordinary"): XrStereoPacking? =
        Format.Builder().setSampleMimeType(mimeType).setStereoMode(stereoMode).build()
            .stereoPacking(decoder) { it == "multiview" }

    @Test
    fun readsWhatTheFileSays() {
        assertNull(packing(MimeTypes.VIDEO_H265))
        assertEquals(XrStereoPacking.Mono, packing(MimeTypes.VIDEO_H265, C.STEREO_MODE_MONO))
        assertEquals(XrStereoPacking.SideBySide, packing(MimeTypes.VIDEO_H264, C.STEREO_MODE_LEFT_RIGHT))
        assertEquals(XrStereoPacking.TopBottom, packing(MimeTypes.VIDEO_AV1, C.STEREO_MODE_TOP_BOTTOM))
    }

    @Test
    fun multiviewVideoIsFlatUnlessTheDecoderPutsOutBothPictures() {
        val leftFirst = C.STEREO_MODE_INTERLEAVED_LEFT_PRIMARY
        assertEquals(XrStereoPacking.Mono, packing(MimeTypes.VIDEO_MV_HEVC, leftFirst, decoder = "ordinary"))
        assertEquals(XrStereoPacking.Mono, packing(MimeTypes.VIDEO_MV_HEVC, leftFirst, decoder = null))
        assertEquals(
            XrStereoPacking.MultiviewLeftPrimary,
            packing(MimeTypes.VIDEO_MV_HEVC, leftFirst, decoder = "multiview"),
        )
        assertEquals(
            XrStereoPacking.MultiviewRightPrimary,
            packing(MimeTypes.VIDEO_MV_HEVC, C.STEREO_MODE_INTERLEAVED_RIGHT_PRIMARY, decoder = "multiview"),
        )
    }
}
