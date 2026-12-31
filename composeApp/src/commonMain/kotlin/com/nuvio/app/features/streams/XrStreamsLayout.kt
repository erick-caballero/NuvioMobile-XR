package com.nuvio.app.features.streams

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.i18n.localizedEpisodeTitle
import com.nuvio.app.core.ui.LocalOnBackdrop
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.shimmer
import com.nuvio.app.core.xr.PlatformOrbiter
import com.nuvio.app.core.xr.XrGlass
import com.nuvio.app.core.xr.XrGlassChip
import com.nuvio.app.core.xr.XrGlassPanel
import com.nuvio.app.core.xr.XrOrbiterEdge
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * Picking a version on a headset: what is about to play on the left, large glass cards on the right.
 *
 * @param floating whether the add-ons can float above the app, which only Full Space has room for.
 */
@Composable
internal fun XrStreamsLayout(
    isEpisode: Boolean,
    title: String,
    logo: String?,
    poster: String?,
    background: String?,
    episodeThumbnail: String?,
    seasonNumber: Int?,
    episodeNumber: Int?,
    episodeTitle: String?,
    uiState: StreamsUiState,
    debridEnabled: Boolean,
    appendInstantServiceToDefaultName: Boolean,
    resumePositionMs: Long?,
    resumeProgressFraction: Float?,
    onStreamSelected: (stream: StreamItem, resumePositionMs: Long?, resumeProgressFraction: Float?) -> Unit,
    onStreamLongPress: (StreamItem) -> Unit,
    onRefresh: () -> Unit,
    floating: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AsyncImage(
            model = background ?: poster,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.78f))),
            ),
        )
        Row(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            Column(
                modifier = Modifier.weight(0.34f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NowChoosing(
                    title = title,
                    logo = logo,
                    artwork = if (isEpisode) episodeThumbnail ?: poster else poster,
                    artworkAspect = if (isEpisode && !episodeThumbnail.isNullOrBlank()) 16f / 9f else 2f / 3f,
                    episode = if (isEpisode && seasonNumber != null && episodeNumber != null) {
                        stringResource(
                            Res.string.streams_episode_title_with_name,
                            seasonNumber,
                            episodeNumber,
                            localizedEpisodeTitle(episodeTitle, episodeNumber)
                                ?: episodeTitle?.takeIf { it.isNotBlank() }
                                ?: stringResource(Res.string.streams_episode_fallback_title),
                        )
                    } else {
                        null
                    },
                )
                ResumeBanner(positionMs = resumePositionMs, progressFraction = resumeProgressFraction)
            }

            Column(
                modifier = Modifier.weight(0.66f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.xr_streams_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = XrGlass.ContentColor,
                    )
                    if (uiState.groups.any { it.isLoading }) {
                        Text(
                            text = stringResource(Res.string.xr_streams_searching),
                            modifier = Modifier.shimmer(),
                            style = MaterialTheme.typography.titleMedium,
                            color = XrGlass.SecondaryContentColor,
                        )
                    }
                }
                if (!floating) XrStreamFilters(uiState, onRefresh)
                CompositionLocalProvider(LocalOnBackdrop provides true) {
                    StreamList(
                        uiState = uiState,
                        debridEnabled = debridEnabled,
                        appendInstantServiceToDefaultName = appendInstantServiceToDefaultName,
                        onStreamSelected = onStreamSelected,
                        onStreamLongPress = onStreamLongPress,
                        resumePositionMs = resumePositionMs,
                        resumeProgressFraction = resumeProgressFraction,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (floating) {
        PlatformOrbiter(edge = XrOrbiterEdge.TopCenter, cornerRadius = XrGlass.PanelRadius) {
            XrGlassPanel(Modifier.widthIn(max = 960.dp)) { XrStreamFilters(uiState, onRefresh) }
        }
    }
}

@Composable
private fun NowChoosing(title: String, logo: String?, artwork: String?, artworkAspect: Float, episode: String?) {
    val shape = RoundedCornerShape(28.dp)
    if (!artwork.isNullOrBlank()) {
        AsyncImage(
            model = artwork,
            contentDescription = null,
            modifier = Modifier
                .widthIn(max = if (artworkAspect < 1f) 260.dp else 360.dp)
                .fillMaxWidth()
                .aspectRatio(artworkAspect)
                .clip(shape)
                .border(1.5.dp, Brush.verticalGradient(listOf(XrGlass.RimTop, XrGlass.RimBottom)), shape),
            contentScale = ContentScale.Crop,
        )
    }
    var logoFailed by remember(logo) { mutableStateOf(false) }
    if (!logo.isNullOrBlank() && !logoFailed) {
        AsyncImage(
            model = logo,
            contentDescription = title,
            modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth().heightIn(max = 96.dp),
            contentScale = ContentScale.Fit,
            onError = { logoFailed = true },
        )
    } else {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = XrGlass.ContentColor,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (episode != null) {
        Text(
            text = episode,
            style = MaterialTheme.typography.titleMedium,
            color = XrGlass.SecondaryContentColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun XrStreamFilters(uiState: StreamsUiState, onRefresh: () -> Unit) {
    ProviderFilterRow(
        groups = uiState.groups,
        selectedFilter = uiState.selectedFilter,
        onFilterSelected = StreamsRepository::selectFilter,
        onRefresh = onRefresh,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        refreshChip = { _, onClick ->
            XrGlassChip(label = stringResource(Res.string.streams_refresh), icon = Icons.Rounded.Refresh, onClick = onClick)
        },
        filterChip = { group, selected, onClick ->
            XrGlassChip(
                label = group?.addonName ?: stringResource(Res.string.collections_tab_all),
                selected = selected,
                onClick = onClick,
            )
        },
    )
}

/** The picture quality a stream names itself with, as people say it, or null. */
internal fun StreamItem.qualityLabel(): String? {
    val text = listOfNotNull(name, title, description, behaviorHints.filename).joinToString(" ")
    return QUALITIES.firstOrNull { (_, pattern) -> pattern.containsMatchIn(text) }?.first
}

private val QUALITIES = listOf(
    "4K" to """\b(?:2160p|4k|uhd)\b""",
    "1440p" to """\b(?:1440p|2k)\b""",
    "1080p" to """\b(?:1080[pi]|fhd)\b""",
    "720p" to """\b720p\b""",
    "SD" to """\b(?:576p|480p|360p|sd|dvdrip)\b""",
).map { (label, pattern) -> label to Regex(pattern, RegexOption.IGNORE_CASE) }

/** How the quality stands out in the list: the accent for 4K, glass for the others. */
@Composable
internal fun XrQualityTile(label: String?, modifier: Modifier = Modifier) {
    val best = label == "4K"
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (best) MaterialTheme.nuvio.colors.accent else XrGlass.ButtonIdle),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label ?: "–",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (best) MaterialTheme.nuvio.colors.onAccent else XrGlass.ContentColor,
            maxLines = 1,
        )
    }
}
