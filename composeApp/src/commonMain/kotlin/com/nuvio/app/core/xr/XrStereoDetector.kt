package com.nuvio.app.core.xr

/** Finds out whether a video is in 3D and how its frames have to be split between the eyes. */
object XrStereoDetector {
    private val delimiterRegex = Regex("""[\s._\-/\[\](){},;:+|]+""")

    private val fullSideBySide = Regex("""\bf(?:ull)?[\s._-]?sbs\b""", RegexOption.IGNORE_CASE)
    private val halfSideBySide = Regex(
        """\bh(?:alf)?[\s._-]?sbs\b|\bside[\s._-]?by[\s._-]?side\b""",
        RegexOption.IGNORE_CASE,
    )
    private val fullTopBottom = Regex("""\bf(?:ull)?[\s._-]?(?:ou|tb|tab)\b""", RegexOption.IGNORE_CASE)
    private val halfTopBottom = Regex(
        """\bh(?:alf)?[\s._-]?(?:ou|tb|tab)\b|\bover[\s._-]?under\b|\btop[\s._-]?bottom\b|\bt&b\b""",
        RegexOption.IGNORE_CASE,
    )

    private val stereoMarkers = setOf("3d", "stereo", "stereoscopic")
    private val topBottomMarkers = setOf("ou", "tb", "tab")

    /** Between a frame of 2.39:1 with squeezed halves and one of 32:9 with full ones. */
    private const val FULL_SIDE_BY_SIDE_MIN_ASPECT = 2.8f

    /** Between two full frames of 2.39:1 on top of each other and one squeezed frame of 4:3. */
    private const val FULL_TOP_BOTTOM_MAX_ASPECT = 1.25f

    /**
     * @param packing what the file says about itself, or null. It wins over names, which are only a guess.
     * @param names the file name and whatever else describes the stream.
     */
    fun detect(
        packing: XrStereoPacking?,
        names: List<String?>,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
    ): XrStereoFormat {
        if (packing != null && packing != XrStereoPacking.Mono) return format(packing, videoWidth, videoHeight)

        val text = names.filterNotNull().filter { it.isNotBlank() }.joinToString(" | ")
        fun has(pattern: Regex) = pattern.containsMatchIn(text)
        val aspect = aspectRatio(videoWidth, videoHeight)
        val words = text.lowercase().split(delimiterRegex).toSet()
        val marked = words.any { it in stereoMarkers }
        return when {
            has(fullSideBySide) -> XrStereoFormat(XrStereoPacking.SideBySide, fullSize = true)
            has(halfSideBySide) -> format(XrStereoPacking.SideBySide, videoWidth, videoHeight)
            has(fullTopBottom) -> XrStereoFormat(XrStereoPacking.TopBottom, fullSize = true)
            has(halfTopBottom) -> format(XrStereoPacking.TopBottom, videoWidth, videoHeight)
            // SBS is a TV network as well, and the others are ordinary words.
            "sbs" in words && (marked || (aspect != null && aspect >= FULL_SIDE_BY_SIDE_MIN_ASPECT)) ->
                format(XrStereoPacking.SideBySide, videoWidth, videoHeight)
            marked && words.any { it in topBottomMarkers } ->
                format(XrStereoPacking.TopBottom, videoWidth, videoHeight)
            else -> XrStereoFormat.Mono
        }
    }

    fun resolve(
        choice: XrStereoChoice,
        detected: XrStereoFormat,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
    ): XrStereoFormat = when (choice) {
        XrStereoChoice.Auto -> detected
        XrStereoChoice.Mono -> XrStereoFormat.Mono
        XrStereoChoice.SideBySide -> detected.takeIf { it.packing == XrStereoPacking.SideBySide }
            ?: format(XrStereoPacking.SideBySide, videoWidth, videoHeight)
        XrStereoChoice.TopBottom -> detected.takeIf { it.packing == XrStereoPacking.TopBottom }
            ?: format(XrStereoPacking.TopBottom, videoWidth, videoHeight)
    }

    private fun format(packing: XrStereoPacking, videoWidth: Int, videoHeight: Int): XrStereoFormat {
        val aspect = aspectRatio(videoWidth, videoHeight)
        val fullSize = aspect != null && when (packing) {
            XrStereoPacking.SideBySide -> aspect >= FULL_SIDE_BY_SIDE_MIN_ASPECT
            XrStereoPacking.TopBottom -> aspect <= FULL_TOP_BOTTOM_MAX_ASPECT
            else -> false
        }
        return XrStereoFormat(packing, fullSize)
    }

    private fun aspectRatio(width: Int, height: Int): Float? =
        if (width > 0 && height > 0) width.toFloat() / height else null
}
