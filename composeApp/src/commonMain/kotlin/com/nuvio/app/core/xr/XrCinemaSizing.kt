package com.nuvio.app.core.xr

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.tan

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
    const val MAX_PANEL_WIDTH_DP = 5000f
    private const val MIN_PANEL_HEIGHT_DP = 240f
    const val MAX_PANEL_HEIGHT_DP = 2820f

    /** The largest window Android XR draws in Full Space. */
    const val MAX_WINDOW_WIDTH_DP = 2560f
    const val MAX_WINDOW_HEIGHT_DP = 1800f

    /** Gap between the video and the controls around it. Android XR recommends 20dp. */
    const val ORBITER_GAP_DP = 20f

    /** Below this, the control deck stacks its buttons in two rows. */
    const val COMPACT_DECK_WIDTH_DP = 720f

    private const val DECK_WIDTH_DP = 900f
    private const val METERS_PER_DP_AT_ONE_METER = 0.000868
    private const val MAX_PICKER_ANGLE_DEGREES = 40f
    private const val MAX_CONTROL_ANGLE_DEGREES = 30f
    private const val PULLED_IN_ANGLE_DEGREES = 25f
    private const val MIN_CONTROL_SCALE = 1f
    private const val MAX_CONTROL_SCALE = 1.3f

    /**
     * How much to enlarge the controls for a screen of [panelWidthDp]. A bigger screen pushes the
     * controls further from the centre of view, where small buttons are harder to look at and hit.
     */
    fun controlScale(panelWidthDp: Float): Float {
        val smallest = XrScreenSizePreset.Compact.baseWidthDp
        val largest = XrScreenSizePreset.Imax.baseWidthDp
        val progress = ((panelWidthDp - smallest) / (largest - smallest)).coerceIn(0f, 1f)
        return MIN_CONTROL_SCALE + (MAX_CONTROL_SCALE - MIN_CONTROL_SCALE) * progress
    }

    /** Orbiters can't be wider than the panel they belong to, so the deck shrinks with narrow videos. */
    fun deckWidthDp(panelWidthDp: Float): Float =
        (DECK_WIDTH_DP * controlScale(panelWidthDp)).coerceAtMost(panelWidthDp)

    /**
     * Whether a card of [cardWidthDp] fits below the video next to the open control deck. If not, it
     * has to sit on the corner of the video instead, or it would cover the controls.
     */
    fun cardFitsBesideDeck(panelWidthDp: Float, cardWidthDp: Float): Boolean =
        (panelWidthDp - deckWidthDp(panelWidthDp)) / 2f >= cardWidthDp + ORBITER_GAP_DP

    /**
     * How far, in degrees, something [offsetDp] away from the middle of the screen is from looking
     * straight ahead. Android XR draws 1dp at 0.868mm for every metre of distance, so this holds
     * wherever the screen is placed.
     */
    fun degreesFromCenter(offsetDp: Float): Float = (atan(offsetDp * METERS_PER_DP_AT_ONE_METER) * 180.0 / PI).toFloat()

    /**
     * Whether a side panel of [pickerWidthDp] fits next to the video without having to turn away
     * from it. Next to the largest screens it would be out of view, so there it floats over the edge.
     */
    fun pickerFitsBesideScreen(panelWidthDp: Float, pickerWidthDp: Float): Boolean =
        degreesFromCenter(panelWidthDp / 2f + ORBITER_GAP_DP + pickerWidthDp / 2f) <= MAX_PICKER_ANGLE_DEGREES

    /**
     * How far from the middle of the screen a control belongs that would normally be centred [offsetDp] away, or
     * null when that is fine. The edge of a very large screen is out of view, and controls there with it.
     */
    fun pulledIntoViewDp(offsetDp: Float): Float? =
        if (degreesFromCenter(offsetDp) <= MAX_CONTROL_ANGLE_DEGREES) {
            null
        } else {
            (tan(PULLED_IN_ANGLE_DEGREES * PI / 180.0) / METERS_PER_DP_AT_ONE_METER).toFloat()
        }

    /** Applies the size the user gave the screen, keeping the shape of the video. */
    fun CinemaPanelDimensions.scaledBy(
        scale: Float,
        maxWidthDp: Float = MAX_PANEL_WIDTH_DP,
        maxHeightDp: Float = MAX_PANEL_HEIGHT_DP,
    ): CinemaPanelDimensions {
        val largest = minOf(maxWidthDp / widthDp, maxHeightDp / heightDp)
        val smallest = maxOf(MIN_PANEL_WIDTH_DP / widthDp, MIN_PANEL_HEIGHT_DP / heightDp).coerceAtMost(largest)
        val applied = scale.coerceIn(smallest, largest)
        return copy(widthDp = widthDp * applied, heightDp = heightDp * applied)
    }

    fun effectiveAspectRatio(
        videoWidth: Int,
        videoHeight: Int,
        stereoFormat: XrStereoFormat,
    ): Float {
        if (videoWidth <= 0 || videoHeight <= 0) return DEFAULT_ASPECT_RATIO
        val rawAspect = videoWidth.toFloat() / videoHeight.toFloat()
        val adjusted = when {
            !stereoFormat.fullSize -> rawAspect
            stereoFormat.packing == XrStereoPacking.SideBySide -> rawAspect / 2f
            stereoFormat.packing == XrStereoPacking.TopBottom -> rawAspect * 2f
            else -> rawAspect
        }
        return adjusted.coerceIn(MIN_ASPECT_RATIO, MAX_ASPECT_RATIO)
    }

    fun computePanelDimensions(
        videoWidth: Int,
        videoHeight: Int,
        stereoFormat: XrStereoFormat,
        preset: XrScreenSizePreset,
    ): CinemaPanelDimensions {
        val aspect = effectiveAspectRatio(videoWidth, videoHeight, stereoFormat)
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
