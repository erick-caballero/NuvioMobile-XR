package com.nuvio.app.core.xr

data class CinemaPanelDimensions(
    val widthDp: Float,
    val heightDp: Float,
    val aspectRatio: Float,
)

object XrCinemaSizing {
    private const val DEFAULT_ASPECT_RATIO = 16f / 9f
    private const val MIN_ASPECT_RATIO = 0.5f
    private const val MAX_ASPECT_RATIO = 3.2f
    private const val MIN_PANEL_WIDTH_DP = 320f
    private const val MAX_PANEL_WIDTH_DP = 2200f
    private const val MIN_PANEL_HEIGHT_DP = 240f
    private const val MAX_PANEL_HEIGHT_DP = 1240f

    fun effectiveAspectRatio(
        videoWidth: Int,
        videoHeight: Int,
        effectiveStereoMode: XrStereoMode,
    ): Float {
        if (videoWidth <= 0 || videoHeight <= 0) return DEFAULT_ASPECT_RATIO
        val rawAspect = videoWidth.toFloat() / videoHeight.toFloat()
        val adjusted = when (effectiveStereoMode) {
            XrStereoMode.FullSideBySide -> rawAspect / 2f
            XrStereoMode.FullTopBottom -> rawAspect * 2f
            XrStereoMode.Auto,
            XrStereoMode.Mono,
            XrStereoMode.HalfSideBySide,
            XrStereoMode.HalfTopBottom,
            XrStereoMode.MvHevc,
            -> rawAspect
        }
        return adjusted.coerceIn(MIN_ASPECT_RATIO, MAX_ASPECT_RATIO)
    }

    fun computePanelDimensions(
        videoWidth: Int,
        videoHeight: Int,
        effectiveStereoMode: XrStereoMode,
        preset: XrScreenSizePreset,
    ): CinemaPanelDimensions {
        val aspect = effectiveAspectRatio(videoWidth, videoHeight, effectiveStereoMode)
        val boxWidth = preset.baseWidthDp.coerceIn(MIN_PANEL_WIDTH_DP, MAX_PANEL_WIDTH_DP)
        val boxHeight = preset.maxHeightDp.coerceIn(MIN_PANEL_HEIGHT_DP, MAX_PANEL_HEIGHT_DP)

        var width = boxWidth
        var height = width / aspect
        if (height > boxHeight) {
            height = boxHeight
            width = height * aspect
        }

        if (width < MIN_PANEL_WIDTH_DP) {
            width = MIN_PANEL_WIDTH_DP
            height = (width / aspect).coerceIn(MIN_PANEL_HEIGHT_DP, MAX_PANEL_HEIGHT_DP)
        } else if (height < MIN_PANEL_HEIGHT_DP) {
            height = MIN_PANEL_HEIGHT_DP
            width = (height * aspect).coerceIn(MIN_PANEL_WIDTH_DP, MAX_PANEL_WIDTH_DP)
        }

        return CinemaPanelDimensions(
            widthDp = width,
            heightDp = height,
            aspectRatio = aspect,
        )
    }
}
