package com.nuvio.app.features.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtonStyle
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.nuvio
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The steps of a backup import. Shown above every screen, because the import itself leaves the sign-in screen. */
@Composable
internal fun NuvioBackupDialogs() {
    val state by NuvioBackupImporter.state.collectAsStateWithLifecycle()
    when (val current = state) {
        NuvioBackupImportState.Idle -> Unit
        is NuvioBackupImportState.Ready -> ConfirmDialog(current.backup)
        is NuvioBackupImportState.Importing -> DialogSurface(
            onDismissRequest = {},
            title = stringResource(Res.string.backup_importing_title),
            message = current.profileName,
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        ) {
            LinearProgressIndicator(
                progress = { if (current.steps == 0) 0f else (current.step - 0.5f).coerceAtLeast(0f) / current.steps },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.nuvio.colors.accent,
            )
        }
        is NuvioBackupImportState.Done -> DialogSurface(
            onDismissRequest = NuvioBackupImporter::dismiss,
            title = stringResource(Res.string.backup_done_title),
            message = doneMessage(current.result),
        ) { DoneButton() }
        is NuvioBackupImportState.Failed -> DialogSurface(
            onDismissRequest = NuvioBackupImporter::dismiss,
            title = stringResource(Res.string.backup_failed_title),
            message = stringResource(
                when (current.problem) {
                    NuvioBackupProblem.NotABackup -> Res.string.backup_failed_not_a_backup
                    NuvioBackupProblem.NewerVersion -> Res.string.backup_failed_newer
                    NuvioBackupProblem.Empty -> Res.string.backup_failed_empty
                    null -> Res.string.backup_failed_unknown
                },
            ),
        ) { DoneButton() }
    }
}

@Composable
private fun ConfirmDialog(backup: NuvioBackup) {
    DialogSurface(
        onDismissRequest = NuvioBackupImporter::dismiss,
        title = stringResource(Res.string.backup_confirm_title),
        message = stringResource(Res.string.backup_confirm_message),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = backup.profiles.joinToString { it.profile.name.ifBlank { "${it.profile.profileIndex}" } },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.nuvio.colors.textPrimary,
            )
            val counts = listOf(
                Res.string.backup_count_addons to backup.addonCount,
                Res.string.backup_count_library to backup.libraryCount,
                Res.string.backup_count_progress to backup.progressCount,
                Res.string.backup_count_watched to backup.watchedCount,
            ).filter { it.second > 0 }.map { (label, count) -> stringResource(label, count) }
            val extras = listOfNotNull(
                Res.string.backup_has_settings.takeIf { backup.hasSettings },
                Res.string.backup_has_credentials.takeIf { backup.hasCredentials },
            ).map { stringResource(it) }
            (counts + extras).forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.nuvio.colors.textSecondary,
                )
            }
        }
        DialogButtons {
            DialogButton(text = stringResource(Res.string.action_cancel), onClick = NuvioBackupImporter::dismiss)
            DialogButton(
                text = stringResource(Res.string.backup_import_action),
                style = DialogButtonStyle.Primary,
                onClick = NuvioBackupImporter::confirm,
            )
        }
    }
}

@Composable
private fun DoneButton() {
    DialogButtons {
        DialogButton(
            text = stringResource(Res.string.action_done),
            style = DialogButtonStyle.Primary,
            onClick = NuvioBackupImporter::dismiss,
        )
    }
}

@Composable
private fun doneMessage(result: NuvioBackupResult): String {
    val lines = mutableListOf(stringResource(Res.string.backup_done_message))
    if (result.failedPlugins > 0) lines += stringResource(Res.string.backup_done_plugins_failed, result.failedPlugins)
    if (result.failedParts.isNotEmpty()) {
        val parts = result.failedParts.map { stringResource(it.label) }.joinToString()
        lines += stringResource(Res.string.backup_done_parts_failed, parts)
    }
    return lines.joinToString("\n\n")
}

private val NuvioBackupPart.label: StringResource
    get() = when (this) {
        NuvioBackupPart.Addons -> Res.string.backup_part_addons
        NuvioBackupPart.Plugins -> Res.string.backup_part_plugins
        NuvioBackupPart.Settings -> Res.string.backup_part_settings
        NuvioBackupPart.Credentials -> Res.string.backup_part_credentials
        NuvioBackupPart.Library -> Res.string.backup_part_library
        NuvioBackupPart.Progress -> Res.string.backup_part_progress
        NuvioBackupPart.Watched -> Res.string.backup_part_watched
        NuvioBackupPart.Collections -> Res.string.backup_part_collections
        NuvioBackupPart.HomeCatalogs -> Res.string.backup_part_home
    }
