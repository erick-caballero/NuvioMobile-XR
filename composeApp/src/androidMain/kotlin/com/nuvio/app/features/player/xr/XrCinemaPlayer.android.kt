package com.nuvio.app.features.player.xr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Toc
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.spatial.Orbiter
import androidx.xr.compose.spatial.OrbiterPosition
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialExternalSurface
import androidx.xr.compose.subspace.SpatialExternalSurfaceProtection
import androidx.xr.compose.subspace.SpatialMainPanel
import androidx.xr.compose.subspace.StereoMode
import androidx.xr.compose.subspace.layout.InteractionPolicy
import androidx.xr.compose.subspace.layout.MovePolicy
import androidx.xr.compose.subspace.layout.ResizePolicy
import androidx.xr.compose.subspace.layout.SpatialInputEvent
import androidx.xr.compose.subspace.layout.SpatialRoundedCornerShape
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.width
import androidx.xr.compose.unit.DpVolumeOffset
import androidx.xr.compose.unit.DpVolumeSize
import androidx.xr.scenecore.InputEvent
import androidx.xr.scenecore.SurfaceEntity
import androidx.xr.scenecore.scene
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtonStyle
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.SurfaceEdge
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.xr.LocalXrCinemaModeActive
import com.nuvio.app.core.xr.XrCinemaSizing
import com.nuvio.app.core.xr.XrResolvedStereoMode
import com.nuvio.app.core.xr.XrSidePickerState
import com.nuvio.app.core.xr.XrStereoDetector
import com.nuvio.app.features.player.PlayerTimeline
import com.nuvio.app.features.player.formatPlaybackRuntime
import com.nuvio.app.features.player.formatPlaybackSpeedLabel
import com.nuvio.app.features.player.skip.NextEpisodeCard
import com.nuvio.app.features.player.skip.SkipIntroButton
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
import nuvio.composeapp.generated.resources.compose_player_playback_error
import nuvio.composeapp.generated.resources.compose_player_seek_back_10
import nuvio.composeapp.generated.resources.compose_player_seek_forward_10
import nuvio.composeapp.generated.resources.compose_player_sources
import nuvio.composeapp.generated.resources.compose_player_speed
import nuvio.composeapp.generated.resources.compose_player_subtitles
import nuvio.composeapp.generated.resources.compose_player_unlock_controls
import nuvio.composeapp.generated.resources.party_title
import nuvio.composeapp.generated.resources.player_next_episode
import nuvio.composeapp.generated.resources.submit_intro_action
import nuvio.composeapp.generated.resources.xr_cd_3d_settings
import nuvio.composeapp.generated.resources.xr_cd_screen_size
import nuvio.composeapp.generated.resources.xr_cd_spatial_audio_off
import nuvio.composeapp.generated.resources.xr_cd_spatial_audio_on
import nuvio.composeapp.generated.resources.xr_cd_theater_mode
import nuvio.composeapp.generated.resources.xr_home_space
import org.jetbrains.compose.resources.stringResource

@Composable
internal actual fun XrCinemaPlayerHost(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    xrBridge: XrPlaybackBridge,
    sidePickerState: XrSidePickerState,
) {
    val cinemaModeActive = LocalXrCinemaModeActive.current
    val session = LocalSession.current
    val latestOnToggleControls by rememberUpdatedState(actions.onToggleControls)

    DisposableEffect(cinemaModeActive) {
        cinemaModeActive?.value = true
        onDispose {
            cinemaModeActive?.value = false
        }
    }

    DisposableEffect(xrBridge, state.isLibmpvActive) {
        xrBridge.isCinemaActive = !state.isLibmpvActive
        onDispose {
            xrBridge.isCinemaActive = false
            xrBridge.externalSurface = null
            xrBridge.spatialAudioAnchorEntity = null
        }
    }

    val panelDims = XrCinemaSizing.computePanelDimensions(
        videoWidth = state.playbackSnapshot.videoWidth,
        videoHeight = state.playbackSnapshot.videoHeight,
        effectiveStereoMode = state.effectiveStereoMode,
        preset = state.screenSizePreset,
    )

    val resolvedStereoMode = XrStereoDetector.toSurfaceStereoMode(state.effectiveStereoMode)
    val surfaceStereoMode = when (resolvedStereoMode) {
        XrResolvedStereoMode.Mono -> StereoMode.Mono
        XrResolvedStereoMode.SideBySide -> StereoMode.SideBySide
        XrResolvedStereoMode.TopBottom -> StereoMode.TopBottom
        XrResolvedStereoMode.MvHevc -> StereoMode.MultiviewLeftPrimary
    }

    val toggleControlsPolicy = remember {
        object : InteractionPolicy {
            override val isEnabled: Boolean = true
            override fun onInputEvent(event: SpatialInputEvent) {
                if (event.action == InputEvent.Action.UP) {
                    latestOnToggleControls()
                }
            }
        }
    }

    val cinemaModifier = SubspaceModifier
        .width(panelDims.widthDp.dp)
        .height(panelDims.heightDp.dp)
        .movable(enabled = true, movePolicy = MovePolicy.Default)
        .resizable(
            enabled = true,
            minimumSize = DpVolumeSize(480.dp, 270.dp, 0.dp),
            maximumSize = DpVolumeSize(2200.dp, 1240.dp, 0.dp),
            maintainAspectRatio = true,
            resizePolicy = ResizePolicy.Default,
        )

    Subspace {
        if (!state.isLibmpvActive) {
            SpatialExternalSurface(
                stereoMode = surfaceStereoMode,
                modifier = cinemaModifier,
                surfaceProtection = if (state.isProtectedDrm) {
                    SpatialExternalSurfaceProtection.Protected
                } else {
                    SpatialExternalSurfaceProtection.None
                },
                interactionPolicy = toggleControlsPolicy,
            ) {
                onSurfaceCreated { surface ->
                    xrBridge.externalSurface = surface
                    xrBridge.spatialAudioAnchorEntity = runCatching {
                        session?.scene?.getEntitiesOfType(SurfaceEntity::class.java)?.lastOrNull()
                    }.getOrNull()
                }
                onSurfaceDestroyed { surface ->
                    if (xrBridge.externalSurface === surface) {
                        xrBridge.externalSurface = null
                    }
                    xrBridge.spatialAudioAnchorEntity = null
                }

                val subtitleOverlay = xrBridge.subtitleOverlayContent
                if (subtitleOverlay != null) {
                    Orbiter(
                        position = OrbiterPosition.BottomCenter(
                            OrbiterPosition.EdgeAlignment.Inside,
                            DpVolumeOffset(x = 0.dp, y = 20.dp, z = 16.dp),
                        ),
                        shape = SpatialRoundedCornerShape(CornerSize(0.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(minOf(panelDims.widthDp, 1100f).dp)
                                .height(220.dp),
                        ) {
                            subtitleOverlay()
                        }
                    }
                }

                RenderCinemaOrbiters(
                    state = state,
                    actions = actions,
                    sidePickerState = sidePickerState,
                )
            }
        } else {
            SpatialMainPanel(modifier = cinemaModifier)
            RenderCinemaOrbiters(
                state = state,
                actions = actions,
                sidePickerState = sidePickerState,
            )
        }
    }

    if (state.showXrSettingsDialog) {
        XrCinemaSettingsDialog(
            state = state,
            actions = actions,
        )
    }

    if (state.errorMessage != null) {
        DialogSurface(
            onDismissRequest = actions.onDismissError,
            title = stringResource(Res.string.compose_player_playback_error),
            message = state.errorMessage,
        ) {
            DialogButtons {
                DialogButton(
                    text = stringResource(Res.string.compose_player_close),
                    style = DialogButtonStyle.Primary,
                    onClick = actions.onDismissError,
                )
            }
        }
    }
}

@Composable
private fun RenderCinemaOrbiters(
    state: XrCinemaUiState,
    actions: XrCinemaActions,
    sidePickerState: XrSidePickerState,
) {
    val tokens = MaterialTheme.nuvio
    val pillColor = Color(0xFF101218).copy(alpha = 0.90f)
    val pillBorder = BorderStroke(1.dp, SurfaceEdge)

    // 1. Top Cinema Controls Orbiter (or compact unlock pill when locked).
    if (state.playerControlsLocked) {
        Orbiter(
            position = OrbiterPosition.TopCenter(
                OrbiterPosition.EdgeAlignment.Outside,
                DpVolumeOffset(x = 0.dp, y = 28.dp, z = 24.dp),
            ),
            shape = SpatialRoundedCornerShape(CornerSize(28.dp)),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = pillColor,
                contentColor = Color.White,
                border = pillBorder,
                onClick = actions.onLockToggle,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = stringResource(Res.string.compose_player_unlock_controls),
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(Res.string.compose_player_unlock_controls),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    } else if (state.controlsVisible || !state.initialLoadCompleted || state.showOpeningOverlay) {
        Orbiter(
            position = OrbiterPosition.TopCenter(
                OrbiterPosition.EdgeAlignment.Outside,
                DpVolumeOffset(x = 0.dp, y = 28.dp, z = 24.dp),
            ),
            shape = SpatialRoundedCornerShape(CornerSize(28.dp)),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = pillColor,
                contentColor = Color.White,
                border = pillBorder,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 60.dp)
                        .widthIn(min = 620.dp, max = 1080.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = actions.onBack,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.compose_player_close),
                            tint = Color.White,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                    ) {
                        val heading = if (state.seasonNumber != null && state.episodeNumber != null) {
                            "${stringResource(Res.string.compose_player_episode_code, state.seasonNumber, state.episodeNumber)} · ${state.title}"
                        } else {
                            state.title
                        }
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!state.episodeTitle.isNullOrBlank()) {
                            Text(
                                text = state.episodeTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    XrPillChip(
                        icon = Icons.Rounded.ViewInAr,
                        label = state.effectiveStereoMode.shortBadge,
                        contentDescription = stringResource(Res.string.xr_cd_3d_settings),
                        highlighted = state.effectiveStereoMode.isStereoscopic,
                        onClick = {
                            actions.onInteraction()
                            actions.onOpenXrSettings()
                        },
                    )
                    XrPillChip(
                        icon = Icons.Rounded.Brightness6,
                        label = stringResource(state.theaterEnvironmentMode.cinemaLabelRes()),
                        contentDescription = stringResource(Res.string.xr_cd_theater_mode),
                        onClick = {
                            actions.onInteraction()
                            actions.onCycleTheaterMode()
                        },
                    )
                    XrPillChip(
                        icon = Icons.Rounded.AspectRatio,
                        label = state.screenSizePreset.shortLabel,
                        contentDescription = stringResource(Res.string.xr_cd_screen_size),
                        onClick = {
                            actions.onInteraction()
                            actions.onCycleScreenSize()
                        },
                    )
                    IconButton(
                        onClick = {
                            actions.onInteraction()
                            actions.onToggleSpatialAudio()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (state.spatialAudioEnabled) {
                                Icons.Rounded.SpatialAudio
                            } else {
                                Icons.Rounded.SpatialAudioOff
                            },
                            contentDescription = stringResource(
                                if (state.spatialAudioEnabled) {
                                    Res.string.xr_cd_spatial_audio_on
                                } else {
                                    Res.string.xr_cd_spatial_audio_off
                                },
                            ),
                            tint = if (state.spatialAudioEnabled) tokens.colors.accent else Color.White.copy(alpha = 0.7f),
                        )
                    }
                    if (state.partyAvailable) {
                        IconButton(
                            onClick = {
                                actions.onInteraction()
                                actions.onPartyClick()
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = stringResource(Res.string.party_title),
                                tint = if (state.partyActive) tokens.colors.accent else Color.White,
                            )
                        }
                    }
                    if (state.canSwitchEngine) {
                        IconButton(
                            onClick = {
                                actions.onInteraction()
                                actions.onSwitchEngineClick()
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = stringResource(Res.string.cd_switch_player_engine),
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            actions.onInteraction()
                            actions.onLockToggle()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(Res.string.compose_player_lock_controls),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = actions.onRequestHomeSpace,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloseFullscreen,
                            contentDescription = stringResource(Res.string.xr_home_space),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }

    // 2. Opening / Buffering status pill outside video frame.
    if ((state.showOpeningOverlay || state.showP2pRebufferStats) && state.errorMessage == null) {
        val statusText = if (state.showOpeningOverlay) state.openingLoadingMessage else state.p2pRebufferMessage
        if (!statusText.isNullOrBlank() || state.showOpeningOverlay) {
            Orbiter(
                position = OrbiterPosition.BottomCenter(
                    OrbiterPosition.EdgeAlignment.Outside,
                    DpVolumeOffset(x = 0.dp, y = if (state.controlsVisible) 168.dp else 28.dp, z = 24.dp),
                ),
                shape = SpatialRoundedCornerShape(CornerSize(24.dp)),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = pillColor,
                    contentColor = Color.White,
                    border = pillBorder,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(min = 320.dp, max = 640.dp)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = tokens.colors.accent,
                            strokeWidth = 2.5.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = statusText ?: state.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val progress = state.p2pInitialLoadingProgress
                            if (progress != null) {
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = tokens.colors.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. Bottom Cinema Controls Orbiter (timeline + transport + pickers).
    if (state.controlsVisible && !state.playerControlsLocked) {
        Orbiter(
            position = OrbiterPosition.BottomCenter(
                OrbiterPosition.EdgeAlignment.Outside,
                DpVolumeOffset(x = 0.dp, y = 28.dp, z = 24.dp),
            ),
            shape = SpatialRoundedCornerShape(CornerSize(28.dp)),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = pillColor,
                contentColor = Color.White,
                border = pillBorder,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 680.dp, max = 960.dp)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerTimeline(
                            snapshot = state.playbackSnapshot,
                            displayedPositionMs = state.displayedPositionMs,
                            onScrubChange = { pos ->
                                actions.onInteraction()
                                actions.onScrubChange(pos)
                            },
                            onScrubFinished = { pos ->
                                actions.onInteraction()
                                actions.onScrubFinished(pos)
                            },
                            chapters = state.chapters,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    actions.onInteraction()
                                    actions.onRuntimeClick()
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Text(
                                text = formatPlaybackRuntime(
                                    state.displayedPositionMs,
                                    state.playbackSnapshot.durationMs,
                                    state.showRemainingTime,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    actions.onInteraction()
                                    actions.onSeekBack()
                                },
                                modifier = Modifier.size(52.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay10,
                                    contentDescription = stringResource(Res.string.compose_player_seek_back_10),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Surface(
                                modifier = Modifier.size(60.dp),
                                shape = CircleShape,
                                color = tokens.colors.accent,
                                contentColor = tokens.colors.onAccent,
                                onClick = {
                                    actions.onInteraction()
                                    actions.onTogglePlayback()
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (state.playbackSnapshot.isPlaying) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = stringResource(
                                            if (state.playbackSnapshot.isPlaying) {
                                                Res.string.compose_action_pause
                                            } else {
                                                Res.string.action_play
                                            },
                                        ),
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    actions.onInteraction()
                                    actions.onSeekForward()
                                },
                                modifier = Modifier.size(52.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forward10,
                                    contentDescription = stringResource(Res.string.compose_player_seek_forward_10),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        role = Role.Button,
                                        onClick = {
                                            actions.onInteraction()
                                            actions.onSubtitleClick()
                                        },
                                        onLongClick = {
                                            actions.onInteraction()
                                            actions.onSubtitleLongClick()
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = stringResource(Res.string.compose_player_subtitles),
                                    tint = Color.White,
                                )
                            }
                            IconButton(
                                onClick = {
                                    actions.onInteraction()
                                    actions.onAudioClick()
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Audiotrack,
                                    contentDescription = stringResource(Res.string.compose_player_audio),
                                    tint = Color.White,
                                )
                            }
                            if (state.canShowSources) {
                                IconButton(
                                    onClick = {
                                        actions.onInteraction()
                                        actions.onSourcesClick()
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = stringResource(Res.string.compose_player_sources),
                                        tint = Color.White,
                                    )
                                }
                            }
                            if (state.canShowEpisodes) {
                                IconButton(
                                    onClick = {
                                        actions.onInteraction()
                                        actions.onEpisodesClick()
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideoLibrary,
                                        contentDescription = stringResource(Res.string.compose_player_episodes),
                                        tint = Color.White,
                                    )
                                }
                            }
                            if (state.chapters.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        actions.onInteraction()
                                        actions.onChaptersClick()
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Toc,
                                        contentDescription = stringResource(Res.string.compose_player_chapters),
                                        tint = Color.White,
                                    )
                                }
                            }
                            XrPillChip(
                                icon = Icons.Rounded.Speed,
                                label = formatPlaybackSpeedLabel(state.playbackSnapshot.playbackSpeed),
                                contentDescription = stringResource(Res.string.compose_player_speed),
                                onClick = {
                                    actions.onInteraction()
                                    actions.onSpeedClick()
                                },
                            )
                            IconButton(
                                onClick = {
                                    actions.onInteraction()
                                    actions.onStreamInfoClick()
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = stringResource(Res.string.cd_stream_info),
                                    tint = Color.White,
                                )
                            }
                            if (state.canSubmitIntro) {
                                IconButton(
                                    onClick = {
                                        actions.onInteraction()
                                        actions.onSubmitIntroClick()
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = stringResource(Res.string.submit_intro_action),
                                        tint = Color.White,
                                    )
                                }
                            }
                            if (state.canPlayNextEpisode) {
                                IconButton(
                                    onClick = {
                                        actions.onInteraction()
                                        actions.onNextEpisodeClick()
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = stringResource(Res.string.player_next_episode),
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 4. Floating IntroDB Skip Intro Orbiter outside the video frame.
    val canShowSkip = !state.playerControlsLocked &&
        state.initialLoadCompleted &&
        state.activeSkipInterval != null &&
        (!state.skipIntervalDismissed || state.controlsVisible)
    if (canShowSkip) {
        Orbiter(
            position = OrbiterPosition.BottomStart(
                OrbiterPosition.EdgeAlignment.Inside,
                OrbiterPosition.EdgeAlignment.Outside,
                DpVolumeOffset(x = 0.dp, y = if (state.controlsVisible) 180.dp else 28.dp, z = 32.dp),
            ),
            shape = SpatialRoundedCornerShape(CornerSize(24.dp)),
        ) {
            SkipIntroButton(
                interval = state.activeSkipInterval,
                skipsToPostCredits = state.skipsToPostCredits,
                dismissed = state.skipIntervalDismissed,
                controlsVisible = state.controlsVisible,
                onSkip = { state.activeSkipInterval?.let(actions.onSkipInterval) },
                onDismiss = actions.onDismissSkipInterval,
            )
        }
    }

    // 5. Floating Next Episode / Still Watching Orbiter outside the video frame.
    val showNextOrbiter = state.isSeries &&
        state.nextEpisodeInfo != null &&
        (!state.playerControlsLocked || state.stillWatchingCountdown != null) &&
        (state.showNextEpisodeCard ||
            state.nextEpisodeAutoPlaySearching ||
            state.nextEpisodeAutoPlayCountdown != null ||
            state.stillWatchingCountdown != null)
    if (showNextOrbiter) {
        Orbiter(
            position = OrbiterPosition.BottomEnd(
                OrbiterPosition.EdgeAlignment.Inside,
                OrbiterPosition.EdgeAlignment.Outside,
                DpVolumeOffset(x = 0.dp, y = if (state.controlsVisible) 180.dp else 28.dp, z = 32.dp),
            ),
            shape = SpatialRoundedCornerShape(CornerSize(24.dp)),
        ) {
            NextEpisodeCard(
                nextEpisode = state.nextEpisodeInfo,
                visible = true,
                isAutoPlaySearching = state.nextEpisodeAutoPlaySearching,
                autoPlaySourceName = state.nextEpisodeAutoPlaySourceName,
                autoPlayCountdownSec = state.nextEpisodeAutoPlayCountdown,
                stillWatchingCountdownSec = state.stillWatchingCountdown,
                blurred = state.blurUnwatchedEpisodes && state.nextEpisodeInfo?.isWatched == false,
                onPlayNext = if (state.stillWatchingCountdown != null) {
                    actions.onContinueStillWatching
                } else {
                    actions.onPlayNextEpisode
                },
                onDismiss = if (state.stillWatchingCountdown != null) {
                    actions.onExitStillWatching
                } else {
                    actions.onDismissNextEpisode
                },
            )
        }
    }

    // 6. Floating Right-Side Picker Orbiter for Audio / Subtitles / Sources / Episodes / Chapters.
    val activePicker = sidePickerState.activePicker
    if (activePicker != null) {
        Orbiter(
            position = OrbiterPosition.CenterEnd(
                OrbiterPosition.EdgeAlignment.Outside,
                DpVolumeOffset(x = 28.dp, y = 0.dp, z = 24.dp),
            ),
            shape = SpatialRoundedCornerShape(CornerSize(24.dp)),
        ) {
            Surface(
                modifier = Modifier
                    .width(460.dp)
                    .heightIn(min = 360.dp, max = 660.dp),
                shape = RoundedCornerShape(24.dp),
                color = tokens.colors.surfaceElevated.copy(alpha = 0.96f),
                contentColor = tokens.colors.textPrimary,
                border = pillBorder,
            ) {
                Box {
                    activePicker.content()
                    IconButton(
                        onClick = activePicker.onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(Res.string.compose_player_close),
                            tint = tokens.colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun XrPillChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) {
            tokens.colors.accent.copy(alpha = 0.25f)
        } else {
            Color.White.copy(alpha = 0.12f)
        },
        contentColor = if (highlighted) tokens.colors.accent else Color.White,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
