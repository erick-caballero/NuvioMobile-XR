package com.nuvio.app.core.xr

object XrStereoDetector {
    private val delimiterRegex = Regex("""[\s._\-/\[\](){},;:+|]+""")

    private val mvHevcPhrasePatterns = listOf(
        Regex("""\bmv[\s._-]?hevc\b""", RegexOption.IGNORE_CASE),
        Regex("""\bspatial[\s._-]video\b""", RegexOption.IGNORE_CASE),
        Regex("""\bhvc1\.2\b""", RegexOption.IGNORE_CASE),
        Regex("""\bmultiview\b""", RegexOption.IGNORE_CASE),
    )

    private val fullSbsPhrasePatterns = listOf(
        Regex("""\bfull[\s._-]?sbs\b""", RegexOption.IGNORE_CASE),
        Regex("""\bf[\s._-]?sbs\b""", RegexOption.IGNORE_CASE),
    )

    private val halfSbsPhrasePatterns = listOf(
        Regex("""\bhalf[\s._-]?sbs\b""", RegexOption.IGNORE_CASE),
        Regex("""\bh[\s._-]?sbs\b""", RegexOption.IGNORE_CASE),
        Regex("""\bside[\s._-]?by[\s._-]?side\b""", RegexOption.IGNORE_CASE),
    )

    private val fullTbPhrasePatterns = listOf(
        Regex("""\bfull[\s._-]?(?:ou|tb|tab)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bf[\s._-]?(?:ou|tb|tab)\b""", RegexOption.IGNORE_CASE),
    )

    private val halfTbPhrasePatterns = listOf(
        Regex("""\bhalf[\s._-]?(?:ou|tb|tab)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bh[\s._-]?(?:ou|tb|tab)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bover[\s._-]?under\b""", RegexOption.IGNORE_CASE),
        Regex("""\btop[\s._-]?bottom\b""", RegexOption.IGNORE_CASE),
        Regex("""\bt&b\b""", RegexOption.IGNORE_CASE),
    )

    fun detect(
        filename: String? = null,
        streamTitle: String? = null,
        streamSubtitle: String? = null,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
        videoCodec: String? = null,
    ): XrStereoMode {
        val candidates = listOfNotNull(filename, streamTitle, streamSubtitle, videoCodec)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (candidates.isEmpty()) return XrStereoMode.Mono

        val combined = candidates.joinToString(" | ")
        val tokens = candidates
            .flatMap { it.split(delimiterRegex) }
            .map { it.lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        val has3dMarker = "3d" in tokens || "stereo" in tokens || "stereoscopic" in tokens
        val rawAspect = if (videoWidth > 0 && videoHeight > 0) {
            videoWidth.toFloat() / videoHeight.toFloat()
        } else {
            null
        }

        // MV-HEVC / MVC / Spatial video hints.
        if (
            mvHevcPhrasePatterns.any { it.containsMatchIn(combined) } ||
            "mvc" in tokens ||
            "mvhevc" in tokens
        ) {
            return XrStereoMode.MvHevc
        }

        // Explicit Full SBS.
        if (fullSbsPhrasePatterns.any { it.containsMatchIn(combined) } || "fsbs" in tokens || "fullsbs" in tokens) {
            return XrStereoMode.FullSideBySide
        }

        // Explicit Half SBS.
        if (halfSbsPhrasePatterns.any { it.containsMatchIn(combined) } || "hsbs" in tokens || "halfsbs" in tokens) {
            return XrStereoMode.HalfSideBySide
        }

        // Explicit Full Top-Bottom / Over-Under.
        if (
            fullTbPhrasePatterns.any { it.containsMatchIn(combined) } ||
            "fou" in tokens || "ftb" in tokens || "ftab" in tokens ||
            "fullou" in tokens || "fulltb" in tokens || "fulltab" in tokens
        ) {
            return XrStereoMode.FullTopBottom
        }

        // Explicit Half Top-Bottom / Over-Under.
        if (
            halfTbPhrasePatterns.any { it.containsMatchIn(combined) } ||
            "hou" in tokens || "htb" in tokens || "htab" in tokens ||
            "halfou" in tokens || "halftb" in tokens || "halftab" in tokens
        ) {
            return XrStereoMode.HalfTopBottom
        }

        // Generic standalone SBS token.
        if ("sbs" in tokens) {
            return if (rawAspect != null && rawAspect >= 2.8f) {
                XrStereoMode.FullSideBySide
            } else {
                XrStereoMode.HalfSideBySide
            }
        }

        // Generic OU / TB / TAB tokens only count when paired with an explicit 3D marker
        // to avoid false positives on ordinary words.
        if (has3dMarker && ("ou" in tokens || "tb" in tokens || "tab" in tokens)) {
            return if (rawAspect != null && rawAspect <= 1.15f) {
                XrStereoMode.FullTopBottom
            } else {
                XrStereoMode.HalfTopBottom
            }
        }

        return XrStereoMode.Mono
    }

    fun resolve(selected: XrStereoMode, detected: XrStereoMode): XrStereoMode =
        when (selected) {
            XrStereoMode.Auto -> if (detected == XrStereoMode.Auto) XrStereoMode.Mono else detected
            else -> selected
        }

    fun toSurfaceStereoMode(effective: XrStereoMode): XrResolvedStereoMode =
        when (effective) {
            XrStereoMode.HalfSideBySide,
            XrStereoMode.FullSideBySide,
            -> XrResolvedStereoMode.SideBySide
            XrStereoMode.HalfTopBottom,
            XrStereoMode.FullTopBottom,
            -> XrResolvedStereoMode.TopBottom
            XrStereoMode.MvHevc -> XrResolvedStereoMode.MvHevc
            XrStereoMode.Auto,
            XrStereoMode.Mono,
            -> XrResolvedStereoMode.Mono
        }
}
