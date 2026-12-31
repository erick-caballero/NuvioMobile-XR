package com.nuvio.app.features.backup

import co.touchlab.kermit.Logger
import com.nuvio.app.core.auth.AuthRepository
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.auth.isAnonymous
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.core.sync.ProfileSettingsSync
import com.nuvio.app.core.sync.ProviderCredentialSync
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.collection.CollectionRepository
import com.nuvio.app.features.home.HomeCatalogSettingsRepository
import com.nuvio.app.features.home.SyncHomeCatalogPayload
import com.nuvio.app.features.library.LibraryRepository
import com.nuvio.app.features.plugins.AddPluginRepositoryResult
import com.nuvio.app.features.plugins.PluginRepository
import com.nuvio.app.features.profiles.MAX_PROFILES
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.watched.WatchedRepository
import com.nuvio.app.features.watchprogress.WatchProgressRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.profile_label_number
import org.jetbrains.compose.resources.getString

internal enum class NuvioBackupPart { Addons, Plugins, Settings, Credentials, Library, Progress, Watched, Collections, HomeCatalogs }

internal data class NuvioBackupResult(
    val profiles: Int,
    val failedParts: Set<NuvioBackupPart>,
    val failedPlugins: Int,
)

internal sealed interface NuvioBackupImportState {
    data object Idle : NuvioBackupImportState
    data class Ready(val backup: NuvioBackup) : NuvioBackupImportState
    data class Importing(val profileName: String, val step: Int, val steps: Int) : NuvioBackupImportState
    data class Done(val result: NuvioBackupResult) : NuvioBackupImportState
    data class Failed(val problem: NuvioBackupProblem?) : NuvioBackupImportState
}

/**
 * Brings the contents of an exported Nuvio account into the local, account-free mode of this device.
 *
 * Nothing here talks to Nuvio's servers: a build that may not use them can still take over an account
 * from a file. It lives outside the screens because it signs in as a guest first, which replaces the
 * sign-in screen the import was started from.
 */
internal object NuvioBackupImporter {
    private val log = Logger.withTag("NuvioBackupImporter")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow<NuvioBackupImportState>(NuvioBackupImportState.Idle)
    val state: StateFlow<NuvioBackupImportState> = _state.asStateFlow()

    /** An account on a server is filled by that server. Importing over it would overwrite its data. */
    fun isAvailable(authState: AuthState): Boolean =
        authState is AuthState.Unauthenticated || authState.isAnonymous

    fun load(file: Result<String>) {
        if (_state.value is NuvioBackupImportState.Importing) return
        scope.launch {
            _state.value = file.mapCatching(NuvioBackupParser::parse).fold(
                onSuccess = { NuvioBackupImportState.Ready(it) },
                onFailure = { error ->
                    log.w(error) { "Could not read the backup" }
                    NuvioBackupImportState.Failed((error as? NuvioBackupException)?.problem)
                },
            )
        }
    }

    fun dismiss() {
        if (_state.value is NuvioBackupImportState.Importing) return
        _state.value = NuvioBackupImportState.Idle
    }

    fun confirm() {
        val ready = _state.value as? NuvioBackupImportState.Ready ?: return
        if (!isAvailable(AuthRepository.state.value)) return
        _state.value = NuvioBackupImportState.Importing(profileName = "", step = 0, steps = ready.backup.profiles.size)
        scope.launch {
            _state.value = try {
                NuvioBackupImportState.Done(import(ready.backup))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                log.e(error) { "Import failed" }
                NuvioBackupImportState.Failed(null)
            }
        }
    }

    internal suspend fun import(backup: NuvioBackup): NuvioBackupResult {
        if (!AuthRepository.state.value.isAnonymous) AuthRepository.signInAnonymously()
        val previousProfile = ProfileRepository.state.value.activeProfile?.profileIndex
        val imported = backup.profiles.filter { it.profile.profileIndex in 1..MAX_PROFILES }.map { entry ->
            if (entry.profile.name.isNotBlank()) {
                entry
            } else {
                val name = getString(Res.string.profile_label_number, entry.profile.profileIndex)
                entry.copy(profile = entry.profile.copy(name = name))
            }
        }
        ProfileRepository.importLocalProfiles(imported.map(NuvioBackupProfile::profile))

        val failed = mutableSetOf<NuvioBackupPart>()
        var failedPlugins = 0
        imported.forEachIndexed { index, entry ->
            _state.value = NuvioBackupImportState.Importing(entry.profile.name, index + 1, imported.size)
            // Every repository works on the active profile.
            selectProfile(entry.profile.profileIndex)
            failedPlugins += importProfile(entry, failed)
        }

        val restored = ProfileRepository.state.value.profiles.map { it.profileIndex }
        (previousProfile?.takeIf { it in restored } ?: restored.firstOrNull())?.let { selectProfile(it) }
        return NuvioBackupResult(profiles = imported.size, failedParts = failed, failedPlugins = failedPlugins)
    }

    /** Switching a profile also applies its theme and language, which belong to the main thread. */
    private suspend fun selectProfile(profileIndex: Int) = withContext(Dispatchers.Main.immediate) {
        ProfileRepository.selectProfile(profileIndex)
    }

    private suspend fun importProfile(entry: NuvioBackupProfile, failed: MutableSet<NuvioBackupPart>): Int {
        suspend fun part(part: NuvioBackupPart, block: suspend () -> Unit) {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                log.e(error) { "Could not import $part of profile ${entry.profile.profileIndex}" }
                failed += part
            }
        }

        var failedPlugins = 0
        // Settings come first: they decide which source the library and the history belong to.
        part(NuvioBackupPart.Settings) {
            if (entry.mobileSettings != null || entry.tvSettings != null) {
                ProfileSettingsSync.importSettings(entry.mobileSettings, entry.tvSettings)
            }
        }
        part(NuvioBackupPart.Credentials) { ProviderCredentialSync.importCredentials(entry.credentials) }
        part(NuvioBackupPart.Addons) {
            if (entry.addons.isNotEmpty()) AddonRepository.importRows(entry.addons)
        }
        part(NuvioBackupPart.Library) { LibraryRepository.importItems(entry.library) }
        part(NuvioBackupPart.Progress) { WatchProgressRepository.importProgress(entry.progress) }
        part(NuvioBackupPart.Watched) { WatchedRepository.importItems(entry.watched) }
        part(NuvioBackupPart.Collections) {
            entry.collections?.let { CollectionRepository.importFromJson(it.toString()).getOrThrow() }
        }
        part(NuvioBackupPart.HomeCatalogs) {
            entry.homeCatalogs?.let { settings ->
                val payload = json.decodeFromJsonElement(SyncHomeCatalogPayload.serializer(), settings)
                HomeCatalogSettingsRepository.applyFromRemote(payload)
            }
        }
        part(NuvioBackupPart.Plugins) {
            if (AppFeaturePolicy.pluginsEnabled) {
                PluginRepository.initialize()
                val installed = PluginRepository.uiState.value.repositories.map { it.manifestUrl }.toSet()
                failedPlugins = entry.pluginUrls.filterNot(installed::contains).count { url ->
                    PluginRepository.addRepository(url) is AddPluginRepositoryResult.Error
                }
            }
        }
        return failedPlugins
    }
}
