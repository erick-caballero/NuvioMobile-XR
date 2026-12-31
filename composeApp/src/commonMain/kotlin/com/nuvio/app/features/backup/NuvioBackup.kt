package com.nuvio.app.features.backup

import com.nuvio.app.core.sync.HOME_CATALOG_SHARED_SYNC_PLATFORM
import com.nuvio.app.core.sync.MOBILE_SYNC_PLATFORM
import com.nuvio.app.core.sync.SupabaseProviderCredential
import com.nuvio.app.features.addons.AddonRow
import com.nuvio.app.features.library.LibraryItem
import com.nuvio.app.features.library.sync.LibrarySyncItem
import com.nuvio.app.features.library.sync.toLibraryItem
import com.nuvio.app.features.profiles.NuvioProfile
import com.nuvio.app.features.watched.WatchedItem
import com.nuvio.app.features.watched.normalizeWatchedMarkedAtEpochMs
import com.nuvio.app.features.watching.sync.ProgressSyncRecord
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

/** What one profile of a Nuvio account holds, read from an exported file. */
internal data class NuvioBackupProfile(
    val profile: NuvioProfile,
    val addons: List<AddonRow> = emptyList(),
    val pluginUrls: List<String> = emptyList(),
    val library: List<LibraryItem> = emptyList(),
    val progress: List<ProgressSyncRecord> = emptyList(),
    val watched: List<WatchedItem> = emptyList(),
    val collections: JsonArray? = null,
    val homeCatalogs: JsonObject? = null,
    val mobileSettings: JsonObject? = null,
    /** Settings of Nuvio on a TV or on the web, which save under a different name than the phone app. */
    val tvSettings: JsonObject? = null,
    val credentials: List<SupabaseProviderCredential> = emptyList(),
)

internal data class NuvioBackup(val profiles: List<NuvioBackupProfile>) {
    val addonCount: Int get() = profiles.sumOf { it.addons.size }
    val libraryCount: Int get() = profiles.sumOf { it.library.size }
    val progressCount: Int get() = profiles.sumOf { it.progress.size }
    val watchedCount: Int get() = profiles.sumOf { it.watched.size }
    val hasSettings: Boolean get() = profiles.any { it.mobileSettings != null || it.tvSettings != null }
    val hasCredentials: Boolean get() = profiles.any { it.credentials.isNotEmpty() }
}

internal enum class NuvioBackupProblem { NotABackup, NewerVersion, Empty }

internal class NuvioBackupException(val problem: NuvioBackupProblem, cause: Throwable? = null) :
    Exception(problem.name, cause)

/**
 * Reads the two files a Nuvio account can be saved to:
 *
 * - `nuvio_account_backup`, Nuvio's own export with every profile. `nuvio-export` saves this one.
 * - The backup of the community Nuvio Account Manager, with one profile and no settings.
 *
 * A row this version can't read is left out, so one odd entry doesn't cost the rest of the account.
 */
internal object NuvioBackupParser {
    private const val FORMAT = "nuvio_account_backup"
    private const val SUPPORTED_VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    fun parse(text: String): NuvioBackup {
        val root = runCatching { json.parseToJsonElement(text.removePrefix("\uFEFF")) as JsonObject }
            .getOrElse { throw NuvioBackupException(NuvioBackupProblem.NotABackup, it) }
        val profiles = when {
            root.text("format") == FORMAT -> {
                if ((root.int("version") ?: SUPPORTED_VERSION) > SUPPORTED_VERSION) {
                    throw NuvioBackupException(NuvioBackupProblem.NewerVersion)
                }
                parseAccountBackup(root)
            }
            root["_meta"] is JsonObject -> listOf(parseAccountManagerBackup(root))
            else -> throw NuvioBackupException(NuvioBackupProblem.NotABackup)
        }
        val backup = NuvioBackup(profiles)
        if (profiles.all { it.isEmpty }) throw NuvioBackupException(NuvioBackupProblem.Empty)
        return backup
    }

    private fun parseAccountBackup(root: JsonObject): List<NuvioBackupProfile> {
        val data = root["data"] as? JsonObject ?: throw NuvioBackupException(NuvioBackupProblem.NotABackup)
        fun rows(name: String) = data.rows(name).groupBy { it.int("profile_id") ?: 1 }

        val addons = rows("addons")
        val plugins = rows("plugins")
        val library = rows("library_items")
        val progress = rows("watch_progress")
        val watched = rows("watched_items")
        val settings = rows("profile_settings_blobs")
        val homeCatalogs = rows("home_catalog_settings")
        val collections = rows("collections")
        val credentials = root.rows("provider_credentials").groupBy { it.int("profile_id") ?: 1 }

        val profiles = decodeRows<NuvioProfile>(data.rows("profiles"))
            .filter { it.profileIndex > 0 }
            .distinctBy(NuvioProfile::profileIndex)
            .sortedBy(NuvioProfile::profileIndex)
            // An account that never saved a profile still has data under the first one.
            .ifEmpty { listOf(NuvioProfile(profileIndex = 1)) }
        return profiles.map { profile ->
            val id = profile.profileIndex
            fun settingsOf(platform: String) = settings[id].orEmpty()
                .lastOrNull { it.text("platform") == platform }?.get("settings_json") as? JsonObject
            NuvioBackupProfile(
                profile = profile,
                addons = parseAddons(addons[id].orEmpty()),
                pluginUrls = parsePlugins(plugins[id].orEmpty()),
                library = parseLibrary(library[id].orEmpty()),
                progress = parseProgress(progress[id].orEmpty()),
                watched = parseWatched(watched[id].orEmpty()),
                collections = parseCollections(collections[id].orEmpty().lastOrNull()?.get("collections_json")),
                homeCatalogs = homeCatalogs[id].orEmpty()
                    .lastOrNull { it.text("platform") == HOME_CATALOG_SHARED_SYNC_PLATFORM }
                    ?.get("settings_json") as? JsonObject,
                mobileSettings = settingsOf(MOBILE_SYNC_PLATFORM),
                tvSettings = settingsOf(TV_SYNC_PLATFORM),
                credentials = decodeRows(credentials[id].orEmpty()),
            )
        }
    }

    private fun parseAccountManagerBackup(root: JsonObject): NuvioBackupProfile {
        val profileId = (root["_meta"] as JsonObject).int("profileId") ?: 1
        val profile = decodeRows<NuvioProfile>(root.rows("profiles"))
            .firstOrNull { it.profileIndex == profileId }
            ?: NuvioProfile(profileIndex = profileId)
        return NuvioBackupProfile(
            profile = profile,
            addons = parseAddons(root.rows("addons")),
            pluginUrls = parsePlugins(root.rows("plugins")),
            library = parseLibrary(root.rows("library")),
            progress = parseProgress(root.rows("watchProgress")),
            watched = parseWatched(root.rows("watchHistory")),
            collections = parseCollections(root["collections"]),
        )
    }

    private fun parseAddons(rows: List<JsonObject>): List<AddonRow> =
        decodeRows<AddonRow>(rows).filter { it.url.isNotBlank() }.sortedBy(AddonRow::sortOrder)

    private fun parsePlugins(rows: List<JsonObject>): List<String> =
        rows.sortedBy { it.int("sort_order") ?: 0 }.mapNotNull { it.text("url")?.takeIf(String::isNotBlank) }.distinct()

    private fun parseLibrary(rows: List<JsonObject>): List<LibraryItem> =
        decodeRows<LibrarySyncItem>(rows).filter { it.contentId.isNotBlank() }.map { it.toLibraryItem() }

    private fun parseProgress(rows: List<JsonObject>): List<ProgressSyncRecord> =
        decodeRows<ProgressRow>(rows).filter { it.contentId.isNotBlank() && it.videoId.isNotBlank() }.map {
            ProgressSyncRecord(
                contentId = it.contentId,
                contentType = it.contentType,
                videoId = it.videoId,
                season = it.season,
                episode = it.episode,
                position = it.position,
                duration = it.duration,
                lastWatched = it.lastWatched,
                progressKey = it.progressKey,
            )
        }

    private fun parseWatched(rows: List<JsonObject>): List<WatchedItem> =
        decodeRows<WatchedRow>(rows).filter { it.contentId.isNotBlank() }.map {
            WatchedItem(
                id = it.contentId,
                type = it.contentType,
                name = it.title,
                season = it.season,
                episode = it.episode,
                markedAtEpochMs = normalizeWatchedMarkedAtEpochMs(it.watchedAt),
            )
        }

    /** Older apps saved the list as text inside the JSON. */
    private fun parseCollections(element: JsonElement?): JsonArray? {
        val parsed = if (element is JsonPrimitive && element.isString) {
            runCatching { json.parseToJsonElement(element.content) }.getOrNull()
        } else {
            element
        }
        return (parsed as? JsonArray)?.takeIf { it.isNotEmpty() }
    }

    private inline fun <reified T> decodeRows(rows: List<JsonObject>): List<T> =
        rows.mapNotNull { row -> runCatching { json.decodeFromJsonElement<T>(row) }.getOrNull() }

    private fun JsonObject.rows(name: String): List<JsonObject> =
        (get(name) as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

    private fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(name: String): Int? = (get(name) as? JsonPrimitive)?.intOrNull

    private val NuvioBackupProfile.isEmpty: Boolean
        get() = addons.isEmpty() && pluginUrls.isEmpty() && library.isEmpty() && progress.isEmpty() &&
            watched.isEmpty() && collections == null && homeCatalogs == null && mobileSettings == null &&
            tvSettings == null && credentials.isEmpty()
}

private const val TV_SYNC_PLATFORM = "tv"

@Serializable
private data class ProgressRow(
    @SerialName("content_id") val contentId: String,
    @SerialName("content_type") val contentType: String,
    @SerialName("video_id") val videoId: String,
    val season: Int? = null,
    val episode: Int? = null,
    val position: Long = 0,
    val duration: Long = 0,
    @SerialName("last_watched") val lastWatched: Long = 0,
    @SerialName("progress_key") val progressKey: String = "",
)

@Serializable
private data class WatchedRow(
    @SerialName("content_id") val contentId: String,
    @SerialName("content_type") val contentType: String,
    val title: String = "",
    val season: Int? = null,
    val episode: Int? = null,
    @SerialName("watched_at") val watchedAt: Long = 0,
)
