package com.nuvio.app.features.player.xr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Toc
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.xr.XrCinemaSizing
import com.nuvio.app.core.xr.XrGlass
import com.nuvio.app.core.xr.XrGlassChip
import com.nuvio.app.core.xr.XrGlassIconButton
import com.nuvio.app.core.xr.XrGlassPanel
import com.nuvio.app.core.xr.XrGlassTile
import com.nuvio.app.core.xr.XrScreenSizePreset
import com.nuvio.app.core.xr.XrStereoChoice
import com.nuvio.app.core.xr.XrTheaterEnvironmentMode
import com.nuvio.app.features.player.GestureFeedbackState
import com.nuvio.app.features.player.PlayerChapter
import com.nuvio.app.features.player.formatPlaybackRuntime
import com.nuvio.app.features.player.formatPlaybackSpeedLabel
import com.nuvio.app.features.player.formatPlaybackTime
import com.nuvio.app.features.player.imageVector
import com.nuvio.app.features.player.messageText
import com.nuvio.app.features.player.secondaryMessageText
import kotlinx.coroutines.delay
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_play
import nuvio.composeapp.generated.resources.cd_stream_info
import nuvio.composeapp.generated.resources.cd_switch_player_engine
import nuvio.composeapp.generated.resources.compose_action_pause
import nuvio.composeapp.generated.resources.compose_player_audio
import nuvio.composeapp.generated.resources.compose_player_chapters
import nuvio.composeapp.generated.resources.compose_player_close
import nuvio.composeapp.generated.resources.compose_player_episode_code
import nuvio.composeapp.generated.resources.compose_player_episodes
import nuvio.composeapp.generated.resources.compose_player_lock_controls
import nuvio.composeapp.generated.resources.compose_player_seek_back_10
import nuvio.composeapp.generated.resources.compose_player_seek_forward_10
import nuvio.composeapp.generated.resources.compose_player_sources
import nuvio.composeapp.generated.resources.compose_player_speed
import nuvio.composeapp.generated.resources.compose_player_subtitles
import nuvio.composeapp.generated.resources.compose_player_unlock_controls
import nuvio.composeapp.generated.resources.party_title
import nuvio.composeapp.generated.resources.player_next_episode
import nuvio.composeapp.generated.resources.player_seek_position
import nuvio.composeapp.generated.resources.submit_intro_action
import nuvio.composeapp.generated.resources.xr_3d_hint_detected
import nuvio.composeapp.generated.resources.xr_3d_hint_engine
import nuvio.composeapp.generated.resources.xr_3d_hint_flat
import nuvio.composeapp.generated.resources.xr_3d_open_window
import nuvio.composeapp.generated.resources.xr_deck_format
import nuvio.composeapp.generated.resources.xr_deck_hold_speed_hint
import nuvio.composeapp.generated.resources.xr_deck_more
import nuvio.composeapp.generated.resources.xr_deck_room
import nuvio.composeapp.generated.resources.xr_deck_room_light
import nuvio.composeapp.generated.resources.xr_deck_screen
import nuvio.composeapp.generated.resources.xr_deck_size
import nuvio.composeapp.generated.resources.xr_deck_sound
import nuvio.composeapp.generated.resources.xr_deck_spatial_audio
import nuvio.composeapp.generated.resources.xr_multitask
import nuvio.composeapp.generated.resources.xr_switch_to_exoplayer
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

internal enum class XrDeckTray { None, Speed, Screen, More }

internal val XrPlaybackSpeeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/**
 * The playback controls under the screen.
 *
 * Play stays in the exact middle whatever else is shown, so it can be hit without searching. The rest
 * is grouped by what it changes: the sound and words on the left, the screen on the right. Anything
 * used less than once per film lives in a tray that opens downwards, so opening it never moves a
 * button that is being looked at.
 */
@Composable
internal fun XrControlDeck(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    width: Dp,
    modifier: Modifier = Modifier,
    initialTray: XrDeckTray = XrDeckTray.None,
) {
    var tray by rememberSaveable { mutableStateOf(initialTray) }
    LaunchedEffect(tray) {
        while (tray != XrDeckTray.None) {
            actions.onInteraction()
            delay(TRAY_KEEP_ALIVE_MS)
        }
    }
    val toggleTray: (XrDeckTray) -> Unit = { target ->
        actions.onInteraction()
        tray = if (tray == target) XrDeckTray.None else target
    }
    val act: (() -> Unit) -> Unit = { action ->
        actions.onInteraction()
        action()
    }
    val compact = width < XrCinemaSizing.COMPACT_DECK_WIDTH_DP.dp

    XrGlassPanel(modifier = modifier.width(width)) {
        Column(
            modifier = Modifier
                // The deck can't be taller than the screen it belongs to, which may be small.
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (compact) 16.dp else 28.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            XrDeckTimeline(state = state, actions = actions, showElapsed = !compact)

            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    XrTransport(state, actions, act, compact = true)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(XrGlass.TargetGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    XrLanguageControls(state, actions, tray, toggleTray, act)
                    XrScreenControls(state, actions, tray, toggleTray, act)
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(XrGlass.TargetGap, Alignment.Start),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        XrLanguageControls(state, actions, tray, toggleTray, act)
                    }
                    XrTransport(state, actions, act, compact = false)
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(XrGlass.TargetGap, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        XrScreenControls(state, actions, tray, toggleTray, act)
                    }
                }
            }

            XrTray(visible = tray == XrDeckTray.Speed) { XrSpeedTray(state, actions) }
            XrTray(visible = tray == XrDeckTray.Screen) { XrScreenTray(state, actions) }
            XrTray(visible = tray == XrDeckTray.More) { XrMoreTray(state, actions) }
        }
    }
}

@Composable
private fun XrTransport(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    act: (() -> Unit) -> Unit,
    compact: Boolean,
) {
    val playSize = if (compact) 76.dp else 92.dp
    val seekSize = if (compact) 60.dp else 72.dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        XrGlassIconButton(
            icon = Icons.Rounded.Replay10,
            contentDescription = stringResource(Res.string.compose_player_seek_back_10),
            onClick = { act(actions.onSeekBack) },
            size = seekSize,
            iconSize = seekSize * 0.56f,
        )
        val playing = state.playbackSnapshot.isPlaying
        XrGlassIconButton(
            icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(
                if (playing) Res.string.compose_action_pause else Res.string.action_play,
            ),
            onClick = { act(actions.onTogglePlayback) },
            size = playSize,
            iconSize = playSize * 0.56f,
            prominent = true,
        )
        XrGlassIconButton(
            icon = Icons.Rounded.Forward10,
            contentDescription = stringResource(Res.string.compose_player_seek_forward_10),
            onClick = { act(actions.onSeekForward) },
            size = seekSize,
            iconSize = seekSize * 0.56f,
        )
    }
}

@Composable
private fun XrLanguageControls(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    tray: XrDeckTray,
    toggleTray: (XrDeckTray) -> Unit,
    act: (() -> Unit) -> Unit,
) {
    XrGlassIconButton(
        icon = Icons.Rounded.Subtitles,
        contentDescription = stringResource(Res.string.compose_player_subtitles),
        onClick = { act(actions.onSubtitleClick) },
        onLongClick = { act(actions.onSubtitleLongClick) },
    )
    XrGlassIconButton(
        icon = Icons.Rounded.Audiotrack,
        contentDescription = stringResource(Res.string.compose_player_audio),
        onClick = { act(actions.onAudioClick) },
    )
    XrGlassChip(
        label = formatPlaybackSpeedLabel(state.playbackSnapshot.playbackSpeed),
        icon = Icons.Rounded.Speed,
        contentDescription = stringResource(Res.string.compose_player_speed),
        selected = tray == XrDeckTray.Speed,
        onClick = { toggleTray(XrDeckTray.Speed) },
    )
}

@Composable
private fun XrScreenControls(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    tray: XrDeckTray,
    toggleTray: (XrDeckTray) -> Unit,
    act: (() -> Unit) -> Unit,
) {
    if (state.canPlayNextEpisode) {
        XrGlassIconButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = stringResource(Res.string.player_next_episode),
            onClick = { act(actions.onNextEpisodeClick) },
        )
    }
    if (state.canShowEpisodes) {
        XrGlassIconButton(
            icon = Icons.Rounded.VideoLibrary,
            contentDescription = stringResource(Res.string.compose_player_episodes),
            onClick = { act(actions.onEpisodesClick) },
        )
    }
    XrGlassIconButton(
        icon = Icons.Rounded.ViewInAr,
        contentDescription = stringResource(Res.string.xr_deck_screen),
        selected = tray == XrDeckTray.Screen,
        onClick = { toggleTray(XrDeckTray.Screen) },
    )
    XrGlassIconButton(
        icon = Icons.Rounded.MoreHoriz,
        contentDescription = stringResource(Res.string.xr_deck_more),
        selected = tray == XrDeckTray.More,
        onClick = { toggleTray(XrDeckTray.More) },
    )
}

@Composable
private fun XrTray(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XrTrayFlow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(XrGlass.TargetGap, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(XrGlass.TargetGap),
    ) {
        content()
    }
}

@Composable
private fun XrSpeedTray(state: XrCinemaUiState, actions: XrCinemaActions) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        XrTrayFlow {
            XrPlaybackSpeeds.forEach { speed ->
                XrGlassChip(
                    label = formatPlaybackSpeedLabel(speed),
                    selected = abs(state.playbackSnapshot.playbackSpeed - speed) < 0.01f,
                    onClick = {
                        actions.onInteraction()
                        actions.onSelectSpeed(speed)
                    },
                )
            }
        }
        state.holdSpeed?.let { speed ->
            Text(
                text = stringResource(Res.string.xr_deck_hold_speed_hint, formatPlaybackSpeedLabel(speed)),
                style = MaterialTheme.typography.bodyLarge,
                color = XrGlass.SecondaryContentColor,
            )
        }
    }
}

@Composable
private fun XrScreenTray(state: XrCinemaUiState, actions: XrCinemaActions) {
    Column(verticalArrangement = Arrangement.spacedBy(XrGlass.TargetGap)) {
        XrTrayRow(title = stringResource(Res.string.xr_deck_size)) {
            XrScreenSizePreset.entries.forEach { preset ->
                XrGlassChip(
                    label = stringResource(preset.cinemaLabelRes()),
                    selected = state.screenSizePreset == preset,
                    onClick = { actions.onSelectScreenSize(preset) },
                )
            }
        }
        XrTrayRow(title = stringResource(Res.string.xr_deck_room)) {
            XrTheaterEnvironmentMode.entries.forEach { mode ->
                XrGlassChip(
                    label = stringResource(mode.cinemaLabelRes()),
                    selected = state.theaterEnvironmentMode == mode,
                    onClick = { actions.onSelectTheaterMode(mode) },
                )
            }
            if (state.theaterEnvironmentMode == XrTheaterEnvironmentMode.Dimmed) {
                val description = stringResource(Res.string.xr_deck_room_light)
                Slider(
                    value = state.passthroughDimOpacity.coerceIn(0f, MAX_ROOM_LIGHT),
                    onValueChange = {
                        actions.onInteraction()
                        actions.onPassthroughOpacityChange(it)
                    },
                    valueRange = 0f..MAX_ROOM_LIGHT,
                    modifier = Modifier
                        .width(196.dp)
                        .height(XrGlass.MinTarget)
                        .semantics { contentDescription = description },
                )
            }
        }
        XrStereoRow(state, actions)
        XrTrayRow(title = stringResource(Res.string.xr_deck_sound)) {
            XrGlassChip(
                label = stringResource(Res.string.xr_deck_spatial_audio),
                icon = if (state.spatialAudioEnabled) Icons.Rounded.SpatialAudio else Icons.Rounded.SpatialAudioOff,
                selected = state.spatialAudioEnabled,
                onClick = actions.onToggleSpatialAudio,
            )
        }
    }
}

/**
 * 3D only separates two pictures that are already in the video. There is nothing to choose for any other, but Android
 * XR can turn it into 3D by itself. It only does that for an app in a window.
 */
@Composable
private fun XrStereoRow(state: XrCinemaUiState, actions: XrCinemaActions) {
    val is3d = state.detectedStereo.isStereoscopic
    XrTrayRow(title = stringResource(Res.string.xr_deck_format)) {
        when {
            !is3d -> XrGlassChip(
                label = stringResource(Res.string.xr_3d_open_window),
                icon = Icons.Rounded.CloseFullscreen,
                onClick = actions.onRequestHomeSpace,
            )
            state.isLibmpvActive -> XrGlassChip(
                label = stringResource(Res.string.xr_switch_to_exoplayer),
                icon = Icons.Rounded.SwapHoriz,
                onClick = actions.onSwitchToExoPlayer,
            )
            else -> XrStereoChoice.entries.forEach { choice ->
                XrGlassChip(
                    label = stringResource(choice.cinemaLabelRes()),
                    selected = state.stereoChoice == choice,
                    onClick = { actions.onSelectStereo(choice) },
                )
            }
        }
    }
    Text(
        text = stringResource(
            when {
                !is3d -> Res.string.xr_3d_hint_flat
                state.isLibmpvActive -> Res.string.xr_3d_hint_engine
                else -> Res.string.xr_3d_hint_detected
            },
        ),
        modifier = Modifier.padding(start = TRAY_TITLE_WIDTH + XrGlass.TargetGap),
        style = MaterialTheme.typography.bodyLarge,
        color = XrGlass.SecondaryContentColor,
    )
}

@Composable
private fun XrTrayRow(title: String, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(XrGlass.TargetGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.width(TRAY_TITLE_WIDTH),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = XrGlass.SecondaryContentColor,
        )
        content()
    }
}

@Composable
private fun XrMoreTray(state: XrCinemaUiState, actions: XrCinemaActions) {
    XrTrayFlow {
        if (state.canShowSources) {
            XrGlassTile(Icons.Rounded.Layers, stringResource(Res.string.compose_player_sources), actions.onSourcesClick)
        }
        if (state.chapters.isNotEmpty()) {
            XrGlassTile(
                Icons.AutoMirrored.Rounded.Toc,
                stringResource(Res.string.compose_player_chapters),
                actions.onChaptersClick,
            )
        }
        XrGlassTile(Icons.Rounded.Info, stringResource(Res.string.cd_stream_info), actions.onStreamInfoClick)
        if (state.partyAvailable) {
            XrGlassTile(
                Icons.Rounded.Groups,
                stringResource(Res.string.party_title),
                actions.onPartyClick,
                selected = state.partyActive,
            )
        }
        if (state.canSubmitIntro) {
            XrGlassTile(Icons.Rounded.Flag, stringResource(Res.string.submit_intro_action), actions.onSubmitIntroClick)
        }
        if (state.canSwitchEngine) {
            XrGlassTile(
                Icons.Rounded.SwapHoriz,
                stringResource(Res.string.cd_switch_player_engine),
                actions.onSwitchEngineClick,
            )
        }
        XrGlassTile(Icons.Rounded.Lock, stringResource(Res.string.compose_player_lock_controls), actions.onLockToggle)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XrDeckTimeline(state: XrCinemaUiState, actions: XrCinemaActions, showElapsed: Boolean) {
    val durationMs = state.playbackSnapshot.durationMs.coerceAtLeast(0L)
    val timeStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 22.sp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showElapsed) {
            Text(
                text = formatPlaybackTime(state.displayedPositionMs),
                style = timeStyle,
                fontWeight = FontWeight.SemiBold,
                color = XrGlass.ContentColor,
                maxLines = 1,
            )
        }
        XrTimelineSlider(
            positionMs = state.displayedPositionMs,
            bufferedMs = state.playbackSnapshot.bufferedPositionMs,
            durationMs = durationMs,
            chapters = state.chapters,
            onScrubChange = {
                actions.onInteraction()
                actions.onScrubChange(it)
            },
            onScrubFinished = {
                actions.onInteraction()
                actions.onScrubFinished(it)
            },
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .heightIn(min = XrGlass.MinTarget)
                .clip(RoundedCornerShape(20.dp))
                .clickable(role = Role.Button) {
                    actions.onInteraction()
                    actions.onRuntimeClick()
                }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    state.showRemainingTime || !showElapsed ->
                        formatPlaybackRuntime(state.displayedPositionMs, durationMs, state.showRemainingTime)
                    else -> formatPlaybackTime(durationMs)
                },
                style = timeStyle,
                color = XrGlass.SecondaryContentColor,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XrTimelineSlider(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    chapters: List<PlayerChapter>,
    onScrubChange: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rangeEnd = durationMs.coerceAtLeast(1L).toFloat()
    val accent = MaterialTheme.nuvio.colors.accent
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val dragged by interaction.collectIsDraggedAsState()
    val active = pressed || dragged
    val trackHeight by animateDpAsState(if (active) 14.dp else 10.dp, label = "xrTimelineTrack")
    val thumbSize by animateDpAsState(if (active) 34.dp else 26.dp, label = "xrTimelineThumb")
    var scrubPosition by remember { mutableStateOf<Long?>(null) }
    val description = stringResource(Res.string.player_seek_position)

    val sliderState = remember(rangeEnd) { SliderState(trackRange = 0f..rangeEnd) }
    sliderState.value = positionMs.coerceIn(0L, durationMs).toFloat()

    // Time runs left to right in every language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Slider(
            state = sliderState,
            onValueChange = { value ->
                val position = value.toLong().coerceIn(0L, durationMs)
                scrubPosition = position
                onScrubChange(position)
            },
            onValueChangeFinished = {
                onScrubFinished((scrubPosition ?: positionMs).coerceIn(0L, durationMs))
                scrubPosition = null
            },
            enabled = durationMs > 0L,
            interactionSource = interaction,
            thumb = {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(thumbSize)
                            .background(Color.White, CircleShape)
                            .border(4.dp, accent, CircleShape),
                    )
                }
            },
            track = { slider ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(XrGlass.MinTarget)
                        .drawBehind {
                            val height = trackHeight.toPx()
                            val origin = Offset(0f, (size.height - height) / 2f)
                            val radius = CornerRadius(height / 2f)
                            fun segment(fraction: Float, color: Color) = drawRoundRect(
                                color = color,
                                topLeft = origin,
                                size = Size(size.width * fraction.coerceIn(0f, 1f), height),
                                cornerRadius = radius,
                            )
                            segment(1f, Color.White.copy(alpha = 0.22f))
                            segment(bufferedMs / rangeEnd, Color.White.copy(alpha = 0.26f))
                            segment(slider.value / rangeEnd, accent)
                            val markWidth = 3.dp.toPx()
                            chapters.forEach { chapter ->
                                val fraction = chapter.startMs / rangeEnd
                                if (durationMs <= 0L || fraction <= 0f || fraction >= 1f) return@forEach
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    topLeft = Offset(size.width * fraction - markWidth / 2f, origin.y),
                                    size = Size(markWidth, height),
                                )
                            }
                        },
                )
            },
            modifier = modifier.height(XrGlass.MinTarget).semantics { contentDescription = description },
        )
    }
}

/** Above the screen: what is playing, and the ways out. Nothing here is needed while watching. */
@Composable
internal fun XrTitleBar(state: XrCinemaUiState, actions: XrCinemaActions, maxWidth: Dp, modifier: Modifier = Modifier) {
    XrGlassPanel(modifier = modifier.widthIn(max = maxWidth)) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            XrGlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(Res.string.compose_player_close),
                onClick = actions.onBack,
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = XrGlass.ContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val episode = listOfNotNull(
                    if (state.seasonNumber != null && state.episodeNumber != null) {
                        stringResource(Res.string.compose_player_episode_code, state.seasonNumber, state.episodeNumber)
                    } else {
                        null
                    },
                    state.episodeTitle?.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (episode.isNotEmpty()) {
                    Text(
                        text = episode,
                        style = MaterialTheme.typography.bodyLarge,
                        color = XrGlass.SecondaryContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            XrGlassChip(
                label = stringResource(Res.string.xr_multitask),
                icon = Icons.Rounded.CloseFullscreen,
                onClick = actions.onRequestHomeSpace,
            )
        }
    }
}

@Composable
internal fun XrUnlockPill(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    XrGlassPanel(modifier = modifier) {
        XrGlassChip(
            label = stringResource(Res.string.compose_player_unlock_controls),
            icon = Icons.Rounded.LockOpen,
            onClick = onUnlock,
            modifier = Modifier.padding(6.dp),
        )
    }
}

@Composable
internal fun XrStatusPill(text: String, progress: Float?, modifier: Modifier = Modifier) {
    XrGlassPanel(modifier = modifier) {
        Row(
            modifier = Modifier.widthIn(min = 280.dp, max = 460.dp).padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = MaterialTheme.nuvio.colors.accent,
                strokeWidth = 3.dp,
            )
            Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = XrGlass.ContentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.nuvio.colors.accent,
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                }
            }
        }
    }
}

/** Confirms a pinch on the video: the speed while it is held, or how far it jumped. */
@Composable
internal fun XrGestureHud(feedback: GestureFeedbackState, modifier: Modifier = Modifier) {
    XrGlassPanel(modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = feedback.icon.imageVector,
                contentDescription = null,
                tint = XrGlass.ContentColor,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = feedback.messageText(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = XrGlass.ContentColor,
            )
            feedback.secondaryMessageText()?.let { secondary ->
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.titleMedium,
                    color = feedback.secondaryMessageColor ?: XrGlass.SecondaryContentColor,
                )
            }
        }
    }
}

private const val TRAY_KEEP_ALIVE_MS = 2_000L
private const val MAX_ROOM_LIGHT = 0.85f
private val TRAY_TITLE_WIDTH = 112.dp
