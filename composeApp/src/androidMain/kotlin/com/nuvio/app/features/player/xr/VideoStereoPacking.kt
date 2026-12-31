@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nuvio.app.features.player.xr

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import com.nuvio.app.core.xr.XrStereoPacking

/**
 * How this video carries the pictures of the two eyes, or null when the file doesn't say.
 *
 * An MV-HEVC file only counts as 3D when the decoder in use, [decoderName], puts out both pictures. Media3 plays
 * it with an ordinary HEVC decoder otherwise, which drops the second one, and Android XR would leave that eye blank.
 */
internal fun Format.stereoPacking(
    decoderName: String?,
    isMultiviewDecoder: (String) -> Boolean = ::isMultiviewDecoder,
): XrStereoPacking? = when {
    sampleMimeType == MimeTypes.VIDEO_MV_HEVC -> when {
        decoderName == null || !isMultiviewDecoder(decoderName) -> XrStereoPacking.Mono
        stereoMode == C.STEREO_MODE_INTERLEAVED_RIGHT_PRIMARY -> XrStereoPacking.MultiviewRightPrimary
        else -> XrStereoPacking.MultiviewLeftPrimary
    }
    stereoMode == C.STEREO_MODE_LEFT_RIGHT -> XrStereoPacking.SideBySide
    stereoMode == C.STEREO_MODE_TOP_BOTTOM -> XrStereoPacking.TopBottom
    stereoMode == C.STEREO_MODE_MONO -> XrStereoPacking.Mono
    else -> null
}

private fun isMultiviewDecoder(name: String): Boolean = runCatching {
    MediaCodecUtil.getDecoderInfos(MimeTypes.VIDEO_MV_HEVC, false, false).any { it.name == name }
}.getOrDefault(false)
