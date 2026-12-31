package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogOption
import com.nuvio.app.core.ui.DialogSurface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.xr.XrScreenSizePreset
import com.nuvio.app.core.xr.XrStereoMode
import com.nuvio.app.core.xr.XrTheaterEnvironmentMode
import com.nuvio.app.features.player.AndroidPlaybackEngine
import com.nuvio.app.features.player.ExternalPlayerApp
import com.nuvio.app.features.player.ExternalPlayerPlatform
import com.nuvio.app.features.player.streamAutoPlayFallbackActive
import com.nuvio.app.features.player.PlayerSettingsRepository
import com.nuvio.app.isIos
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import com.nuvio.app.features.player.PlayerSettingsUiState

@Composable
internal fun PlaybackPlayerSettings(
    isTablet: Boolean,
    settings: PlayerSettingsUiState,
) {
    var showExternalPlayerDialog by remember { mutableStateOf(false) }
    var showExternalPlayerAppDialog by remember { mutableStateOf(false) }
    var showPlaybackEngineDialog by remember { mutableStateOf(false) }
    var showXrStereoDialog by remember { mutableStateOf(false) }
    var showXrTheaterModeDialog by remember { mutableStateOf(false) }
    var showXrScreenSizeDialog by remember { mutableStateOf(false) }
    val availableExternalPlayers = ExternalPlayerPlatform.availablePlayers()
    val selectedExternalPlayer = availableExternalPlayers.firstOrNull { it.id == settings.externalPlayerId }
    Column(verticalArrangement = Arrangement.spacedBy(if (isTablet) 18.dp else 12.dp)) {
        SettingsSection(
            title = stringResource(Res.string.settings_playback_section_player),
            isTablet = isTablet,
        ) {
            SettingsGroup(isTablet = isTablet) {
                SettingsNavigationRow(
                    title = stringResource(Res.string.settings_playback_player_preference),
                    description = if (settings.externalPlayerEnabled) {
                        stringResource(Res.string.settings_playback_player_preference_external)
                    } else {
                        stringResource(Res.string.settings_playback_player_preference_internal)
                    },
                    isTablet = isTablet,
                    onClick = { showExternalPlayerDialog = true },
                )
                if (isIos && settings.externalPlayerEnabled) {
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.settings_playback_external_player_app),
                        description = selectedExternalPlayer?.name
                            ?: if (availableExternalPlayers.isEmpty()) {
                                stringResource(Res.string.settings_playback_external_player_none_available)
                            } else {
                                stringResource(Res.string.settings_playback_not_set)
                            },
                        isTablet = isTablet,
                        onClick = { showExternalPlayerAppDialog = true },
                    )
                }
                if (!isIos && settings.externalPlayerEnabled) {
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_playback_external_player_forward_subtitles),
                        description = stringResource(Res.string.settings_playback_external_player_forward_subtitles_description),
                        checked = settings.externalPlayerForwardSubtitles,
                        isTablet = isTablet,
                        onCheckedChange = PlayerSettingsRepository::setExternalPlayerForwardSubtitles,
                    )
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_playback_external_player_send_skip_segments),
                        description = stringResource(Res.string.settings_playback_external_player_send_skip_segments_description),
                        checked = settings.externalPlayerSendSkipSegments,
                        isTablet = isTablet,
                        onCheckedChange = PlayerSettingsRepository::setExternalPlayerSendSkipSegments,
                    )
                }
            }
        }

        if (!isIos) {
            SettingsSection(
                title = stringResource(Res.string.settings_playback_section_decoder),
                isTablet = isTablet,
            ) {
                SettingsGroup(isTablet = isTablet) {
                    SettingsNavigationRow(
                        title = stringResource(Res.string.settings_playback_engine),
                        description = settings.androidPlaybackEngine.label,
                        enabled = !settings.externalPlayerEnabled,
                        isTablet = isTablet,
                        onClick = { showPlaybackEngineDialog = true },
                    )
                    SettingsGroupDivider(isTablet = isTablet)
                    // Excludes falling back to the next source: both react to the same failure. Only the
                    // switch that is off is locked, so both stay reachable if both ended up on.
                    val blockedBySourceFallback = settings.streamAutoPlayFallbackActive &&
                        !settings.autoSwitchPlaybackEngineOnError
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_playback_auto_switch_engine_on_error),
                        description = stringResource(
                            if (blockedBySourceFallback) {
                                Res.string.settings_playback_auto_switch_engine_blocked_by_fallback
                            } else {
                                Res.string.settings_playback_auto_switch_engine_on_error_description
                            },
                        ),
                        checked = settings.autoSwitchPlaybackEngineOnError,
                        enabled = !settings.externalPlayerEnabled && !blockedBySourceFallback,
                        isTablet = isTablet,
                        onCheckedChange = PlayerSettingsRepository::setAutoSwitchPlaybackEngineOnError,
                    )
                }
            }

            SettingsSection(
                title = stringResource(Res.string.xr_section_title),
                isTablet = isTablet,
            ) {
                SettingsGroup(isTablet = isTablet) {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.xr_auto_full_space_title),
                        description = stringResource(Res.string.xr_auto_full_space_desc),
                        checked = settings.xrAutoEnterFullSpaceOnPlayback,
                        isTablet = isTablet,
                        onCheckedChange = PlayerSettingsRepository::setXrAutoEnterFullSpaceOnPlayback,
                    )
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.xr_default_stereo_title),
                        description = stringResource(settings.xrDefaultStereoMode.labelRes()),
                        isTablet = isTablet,
                        onClick = { showXrStereoDialog = true },
                    )
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.xr_theater_mode_title),
                        description = stringResource(settings.xrTheaterEnvironmentMode.labelRes()),
                        isTablet = isTablet,
                        onClick = { showXrTheaterModeDialog = true },
                    )
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsNavigationRow(
                        title = stringResource(Res.string.xr_screen_size_title),
                        description = stringResource(settings.xrScreenSizePreset.labelRes()),
                        isTablet = isTablet,
                        onClick = { showXrScreenSizeDialog = true },
                    )
                    SettingsGroupDivider(isTablet = isTablet)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.xr_spatial_audio_title),
                        description = stringResource(Res.string.xr_spatial_audio_desc),
                        checked = settings.xrSpatialAudioEnabled,
                        isTablet = isTablet,
                        onCheckedChange = PlayerSettingsRepository::setXrSpatialAudioEnabled,
                    )
                }
            }
        }
    }

    if (showExternalPlayerDialog) {
        PlayerPreferenceDialog(
            isExternal = settings.externalPlayerEnabled,
            onPreferenceSelected = { external ->
                PlayerSettingsRepository.setExternalPlayerEnabled(external)
                showExternalPlayerDialog = false
            },
            onDismiss = { showExternalPlayerDialog = false },
        )
    }

    if (showExternalPlayerAppDialog) {
        ExternalPlayerSelectionDialog(
            players = availableExternalPlayers,
            selectedPlayerId = settings.externalPlayerId,
            onPlayerSelected = { playerId ->
                PlayerSettingsRepository.setExternalPlayerId(playerId)
                showExternalPlayerAppDialog = false
            },
            onDismiss = { showExternalPlayerAppDialog = false },
        )
    }

    if (showPlaybackEngineDialog) {
        PlaybackEngineDialog(
            selectedEngine = settings.androidPlaybackEngine,
            onEngineSelected = { engine ->
                PlayerSettingsRepository.setAndroidPlaybackEngine(engine)
                showPlaybackEngineDialog = false
            },
            onDismiss = { showPlaybackEngineDialog = false },
        )
    }

    if (showXrStereoDialog) {
        XrDefaultStereoDialog(
            selectedMode = settings.xrDefaultStereoMode,
            onModeSelected = { mode ->
                PlayerSettingsRepository.setXrDefaultStereoMode(mode)
                showXrStereoDialog = false
            },
            onDismiss = { showXrStereoDialog = false },
        )
    }

    if (showXrTheaterModeDialog) {
        XrTheaterModeDialog(
            selectedMode = settings.xrTheaterEnvironmentMode,
            onModeSelected = { mode ->
                PlayerSettingsRepository.setXrTheaterEnvironmentMode(mode)
                showXrTheaterModeDialog = false
            },
            onDismiss = { showXrTheaterModeDialog = false },
        )
    }

    if (showXrScreenSizeDialog) {
        XrScreenSizeDialog(
            selectedPreset = settings.xrScreenSizePreset,
            onPresetSelected = { preset ->
                PlayerSettingsRepository.setXrScreenSizePreset(preset)
                showXrScreenSizeDialog = false
            },
            onDismiss = { showXrScreenSizeDialog = false },
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PlayerPreferenceDialog(
    isExternal: Boolean,
    onPreferenceSelected: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.settings_playback_player_preference),
    ) {
        Text(
            text = stringResource(Res.string.settings_playback_player_preference_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val internalSelected = !isExternal
            DialogOption(
                text = stringResource(Res.string.settings_playback_player_preference_internal),
                selected = internalSelected,
                onClick = { onPreferenceSelected(false) },
            )
            DialogOption(
                text = stringResource(Res.string.settings_playback_player_preference_external),
                selected = isExternal,
                onClick = { onPreferenceSelected(true) },
            )
        }

        DialogButtons {
            DialogButton(
                text = stringResource(Res.string.action_done),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ExternalPlayerSelectionDialog(
    players: List<ExternalPlayerApp>,
    selectedPlayerId: String?,
    onPlayerSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.settings_playback_external_player_app),
    ) {
        if (players.isEmpty()) {
            Text(
                text = stringResource(Res.string.settings_playback_external_player_none_available),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                players.forEach { player ->
                    val isSelected = player.id == selectedPlayerId
                    DialogOption(
                        text = player.name,
                        selected = isSelected,
                        onClick = { onPlayerSelected(player.id) },
                    )
                }
            }
        }

        DialogButtons {
            DialogButton(
                text = stringResource(Res.string.action_done),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PlaybackEngineDialog(
    selectedEngine: AndroidPlaybackEngine,
    onEngineSelected: (AndroidPlaybackEngine) -> Unit,
    onDismiss: () -> Unit,
) {
    val engineOrder = listOf(
        AndroidPlaybackEngine.ExoPlayer,
        AndroidPlaybackEngine.Libmpv,
        AndroidPlaybackEngine.Auto,
    )
    val descriptions = mapOf(
        AndroidPlaybackEngine.Auto to Res.string.settings_playback_engine_auto_description,
        AndroidPlaybackEngine.ExoPlayer to Res.string.settings_playback_engine_exoplayer_description,
        AndroidPlaybackEngine.Libmpv to Res.string.settings_playback_engine_libmpv_description,
    )

    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.settings_playback_engine),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            engineOrder.forEach { engine ->
                val isSelected = engine == selectedEngine
                DialogOption(
                    text = engine.label,
                    description = stringResource(descriptions.getValue(engine)),
                    selected = isSelected,
                    onClick = { onEngineSelected(engine) },
                )
            }
        }
    }
}

private fun XrStereoMode.labelRes() = when (this) {
    XrStereoMode.Auto -> Res.string.xr_stereo_mode_auto
    XrStereoMode.Mono -> Res.string.xr_stereo_mode_mono
    XrStereoMode.HalfSideBySide -> Res.string.xr_stereo_mode_hsbs
    XrStereoMode.FullSideBySide -> Res.string.xr_stereo_mode_fsbs
    XrStereoMode.HalfTopBottom -> Res.string.xr_stereo_mode_htb
    XrStereoMode.FullTopBottom -> Res.string.xr_stereo_mode_ftb
    XrStereoMode.MvHevc -> Res.string.xr_stereo_mode_mvhevc
}

private fun XrStereoMode.descRes() = when (this) {
    XrStereoMode.Auto -> Res.string.xr_stereo_mode_auto_desc
    XrStereoMode.Mono -> Res.string.xr_stereo_mode_mono_desc
    XrStereoMode.HalfSideBySide -> Res.string.xr_stereo_mode_hsbs_desc
    XrStereoMode.FullSideBySide -> Res.string.xr_stereo_mode_fsbs_desc
    XrStereoMode.HalfTopBottom -> Res.string.xr_stereo_mode_htb_desc
    XrStereoMode.FullTopBottom -> Res.string.xr_stereo_mode_ftb_desc
    XrStereoMode.MvHevc -> Res.string.xr_stereo_mode_mvhevc_desc
}

private fun XrTheaterEnvironmentMode.labelRes() = when (this) {
    XrTheaterEnvironmentMode.Passthrough -> Res.string.xr_theater_mode_passthrough
    XrTheaterEnvironmentMode.Dimmed -> Res.string.xr_theater_mode_dimmed
    XrTheaterEnvironmentMode.CinemaDark -> Res.string.xr_theater_mode_dark
}

private fun XrTheaterEnvironmentMode.descRes() = when (this) {
    XrTheaterEnvironmentMode.Passthrough -> Res.string.xr_theater_mode_passthrough_desc
    XrTheaterEnvironmentMode.Dimmed -> Res.string.xr_theater_mode_dimmed_desc
    XrTheaterEnvironmentMode.CinemaDark -> Res.string.xr_theater_mode_dark_desc
}

private fun XrScreenSizePreset.labelRes() = when (this) {
    XrScreenSizePreset.Compact -> Res.string.xr_screen_size_compact
    XrScreenSizePreset.Standard -> Res.string.xr_screen_size_standard
    XrScreenSizePreset.Cinema -> Res.string.xr_screen_size_cinema
    XrScreenSizePreset.Imax -> Res.string.xr_screen_size_imax
}

@Composable
private fun XrDefaultStereoDialog(
    selectedMode: XrStereoMode,
    onModeSelected: (XrStereoMode) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.xr_default_stereo_title),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            XrStereoMode.entries.forEach { mode ->
                DialogOption(
                    text = stringResource(mode.labelRes()),
                    description = stringResource(mode.descRes()),
                    selected = mode == selectedMode,
                    onClick = { onModeSelected(mode) },
                )
            }
        }
        DialogButtons {
            DialogButton(
                text = stringResource(Res.string.action_done),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun XrTheaterModeDialog(
    selectedMode: XrTheaterEnvironmentMode,
    onModeSelected: (XrTheaterEnvironmentMode) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.xr_theater_mode_title),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            XrTheaterEnvironmentMode.entries.forEach { mode ->
                DialogOption(
                    text = stringResource(mode.labelRes()),
                    description = stringResource(mode.descRes()),
                    selected = mode == selectedMode,
                    onClick = { onModeSelected(mode) },
                )
            }
        }
        DialogButtons {
            DialogButton(
                text = stringResource(Res.string.action_done),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun XrScreenSizeDialog(
    selectedPreset: XrScreenSizePreset,
    onPresetSelected: (XrScreenSizePreset) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.xr_screen_size_title),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            XrScreenSizePreset.entries.forEach { preset ->
                DialogOption(
                    text = stringResource(preset.labelRes()),
                    selected = preset == selectedPreset,
                    onClick = { onPresetSelected(preset) },
                )
            }
        }
        DialogButtons {
            DialogButton(
                text = stringResource(Res.string.action_done),
                onClick = onDismiss,
            )
        }
    }
}
