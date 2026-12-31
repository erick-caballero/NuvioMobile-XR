package com.nuvio.app.features.backup

import androidx.startup.AppInitializer
import com.nuvio.app.core.auth.AuthRepository
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.auth.AuthStorage
import com.nuvio.app.core.auth.isAnonymous
import com.nuvio.app.core.network.ServerConfigurationStorage
import com.nuvio.app.core.poster.CustomPosterUrlStorage
import com.nuvio.app.core.storage.LocalAccountDataCleaner
import com.nuvio.app.core.storage.PlatformLocalAccountDataCleaner
import com.nuvio.app.core.sync.SyncClientIdentityStorage
import com.nuvio.app.core.ui.CardDepthStyleStorage
import com.nuvio.app.core.ui.PosterCardStyleStorage
import com.nuvio.app.features.addons.AddonHttpClientProvider
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.addons.AddonStorage
import com.nuvio.app.features.calendar.CalendarStorage
import com.nuvio.app.features.collection.CollectionMobileSettingsStorage
import com.nuvio.app.features.collection.CollectionRepository
import com.nuvio.app.features.collection.CollectionStorage
import com.nuvio.app.features.debrid.DebridSettingsStorage
import com.nuvio.app.features.details.MetaScreenSettingsStorage
import com.nuvio.app.features.details.SeasonViewModeStorage
import com.nuvio.app.features.downloads.DownloadsLiveStatusPlatform
import com.nuvio.app.features.downloads.DownloadsPlatformDownloader
import com.nuvio.app.features.downloads.DownloadsStorage
import com.nuvio.app.features.home.HomeCatalogSettingsRepository
import com.nuvio.app.features.home.HomeCatalogSettingsStorage
import com.nuvio.app.features.library.LibraryDisplaySettingsStorage
import com.nuvio.app.features.library.LibraryRepository
import com.nuvio.app.features.library.LibraryStorage
import com.nuvio.app.features.mdblist.MdbListSettingsStorage
import com.nuvio.app.features.mdblist.PlatformMdbListAuthPersistence
import com.nuvio.app.features.mdblist.PlatformMdbListSyncStorage
import com.nuvio.app.features.membership.MemberAssetStorage
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationPlatform
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsStorage
import com.nuvio.app.features.p2p.P2pSettingsStorage
import com.nuvio.app.features.player.ExternalPlayerPlatform
import com.nuvio.app.features.player.PlayerSettingsRepository
import com.nuvio.app.features.player.PlayerSettingsStorage
import com.nuvio.app.features.player.PlayerTrackPreferenceStorage
import com.nuvio.app.features.player.SubtitleFileCache
import com.nuvio.app.features.plugins.PluginStorage
import com.nuvio.app.features.profiles.AvatarStorage
import com.nuvio.app.features.profiles.ProfilePinCacheStorage
import com.nuvio.app.features.profiles.ProfileRepository
import com.nuvio.app.features.profiles.ProfileStorage
import com.nuvio.app.features.search.DiscoverSelectionStorage
import com.nuvio.app.features.search.SearchHistoryStorage
import com.nuvio.app.features.servers.ServerStorage
import com.nuvio.app.features.settings.ThemeSettingsRepository
import com.nuvio.app.features.settings.ThemeSettingsStorage
import com.nuvio.app.features.shuffle.EpisodeShuffleStorage
import com.nuvio.app.features.simkl.SimklAuthStorage
import com.nuvio.app.features.simkl.SimklSyncStorage
import com.nuvio.app.features.streams.BingeGroupCacheStorage
import com.nuvio.app.features.streams.StreamBadgeSettingsStorage
import com.nuvio.app.features.streams.StreamLinkCacheStorage
import com.nuvio.app.features.tmdb.TmdbSettingsRepository
import com.nuvio.app.features.tmdb.TmdbSettingsStorage
import com.nuvio.app.features.trakt.TraktAuthStorage
import com.nuvio.app.features.trakt.TraktCommentsStorage
import com.nuvio.app.features.trakt.TraktLibraryStorage
import com.nuvio.app.features.trakt.TraktSettingsStorage
import com.nuvio.app.features.trakt.TraktSyncStorage
import com.nuvio.app.features.usenet.UsenetPlatform
import com.nuvio.app.features.watched.WatchedRepository
import com.nuvio.app.features.watched.WatchedStorage
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentStorage
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesStorage
import com.nuvio.app.features.watchprogress.ResumePromptStorage
import com.nuvio.app.features.watchprogress.WatchProgressRepository
import com.nuvio.app.features.watchprogress.WatchProgressStorage
import com.russhwolf.settings.SettingsInitializer
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Imports the file `nuvio-export/test.mjs` gets out of both exporters. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class NuvioBackupImportTest {
    private val accountBackup = File("../testFixtures/nuvio-backup.json").readText()

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        AppInitializer.getInstance(context).initializeComponent(SettingsInitializer::class.java)
        // The same as MainActivity: anything left out would silently not be saved.
        ThemeSettingsStorage.initialize(context)
        SyncClientIdentityStorage.initialize(context)
        AddonStorage.initialize(context)
        AuthStorage.initialize(context)
        ServerConfigurationStorage.initialize(context)
        LibraryStorage.initialize(context)
        WatchedStorage.initialize(context)
        MetaScreenSettingsStorage.initialize(context)
        EpisodeShuffleStorage.initialize(context)
        HomeCatalogSettingsStorage.initialize(context)
        PlayerSettingsStorage.initialize(context)
        PlayerTrackPreferenceStorage.initialize(context)
        P2pSettingsStorage.initialize(context)
        ProfileStorage.initialize(context)
        AvatarStorage.initialize(context)
        ProfilePinCacheStorage.initialize(context)
        MemberAssetStorage.initialize(context)
        DiscoverSelectionStorage.initialize(context)
        SearchHistoryStorage.initialize(context)
        SeasonViewModeStorage.initialize(context)
        PosterCardStyleStorage.initialize(context)
        CustomPosterUrlStorage.initialize(context)
        CardDepthStyleStorage.initialize(context)
        DebridSettingsStorage.initialize(context)
        TmdbSettingsStorage.initialize(context)
        MdbListSettingsStorage.initialize(context)
        TraktAuthStorage.initialize(context)
        TraktCommentsStorage.initialize(context)
        TraktLibraryStorage.initialize(context)
        TraktSettingsStorage.initialize(context)
        TraktSyncStorage.initialize(context)
        ServerStorage.initialize(context)
        PlatformMdbListSyncStorage.initialize(context)
        SimklAuthStorage.initialize(context)
        SimklSyncStorage.initialize(context)
        LibraryDisplaySettingsStorage.initialize(context)
        ContinueWatchingPreferencesStorage.initialize(context)
        ResumePromptStorage.initialize(context)
        ContinueWatchingEnrichmentStorage.initialize(context)
        EpisodeReleaseNotificationsStorage.initialize(context)
        CalendarStorage.initialize(context)
        WatchProgressStorage.initialize(context)
        StreamLinkCacheStorage.initialize(context)
        StreamBadgeSettingsStorage.initialize(context)
        BingeGroupCacheStorage.initialize(context)
        PluginStorage.initialize(context)
        CollectionMobileSettingsStorage.initialize(context)
        CollectionStorage.initialize(context)
        DownloadsStorage.initialize(context)
        PlatformMdbListAuthPersistence.initialize(context)
        PlatformLocalAccountDataCleaner.initialize(context)
        AddonHttpClientProvider.initialize(context)
        UsenetPlatform.initialize(context)
        DownloadsPlatformDownloader.initialize(context)
        DownloadsLiveStatusPlatform.initialize(context)
        EpisodeReleaseNotificationPlatform.initialize(context)
        ExternalPlayerPlatform.initialize(context)
        SubtitleFileCache.initialize(context)
        LocalAccountDataCleaner.wipe()
    }

    @Test
    fun readsNuviosOwnExport() {
        val backup = NuvioBackupParser.parse(accountBackup)
        assertEquals(listOf(1, 3), backup.profiles.map { it.profile.profileIndex })
        val first = backup.profiles.first()
        assertEquals(listOf("http://127.0.0.1:9/first/manifest.json", "http://127.0.0.1:9/second"), first.addons.map { it.url })
        assertEquals(listOf("tt0111161"), first.library.map { it.id })
        assertEquals(2, first.progress.size)
        assertEquals(1_740_000_000_000, first.watched.single().markedAtEpochMs)
        // An empty list of genres is null in the export.
        assertEquals(listOf("tt0114709"), backup.profiles.last().library.map { it.id })
        assertFalse(backup.hasCredentials)
    }

    @Test
    fun readsTheAccountManagersBackup() {
        val backup = NuvioBackupParser.parse(
            """
            {"_meta":{"exportedAt":"2026-12-30T20:15:00Z","exportedBy":"me@example.test","profileId":2,"version":"1.0","tool":"Nuvio Account Manager"},
             "profiles":[{"id":"a","profile_index":1,"name":"One"},{"id":"b","profile_index":2,"name":"Two","avatar_color_hex":"#E53935"}],
             "addons":[{"id":"x","user_id":"u","profile_id":2,"url":"https://a.example/manifest.json","name":"A","enabled":true,"sort_order":0}],
             "plugins":[{"url":"https://p.example/manifest.json","name":null,"enabled":true,"sort_order":0,"repo_type":null}],
             "collections":[],
             "watchProgress":[{"content_id":"tt1","content_type":"movie","video_id":"tt1","position":5,"duration":10,"last_watched":1761000000000,"progress_key":"tt1"}],
             "watchHistory":[{"content_id":"tt2","content_type":"movie","title":"Two","watched_at":1740000000000}],
             "library":[{"content_id":"tt3","content_type":"movie","name":"Three","added_at":1760000000000},{"broken":true}]}
            """,
        )
        val profile = backup.profiles.single()
        assertEquals("Two", profile.profile.name)
        assertEquals(1, profile.addons.size)
        assertEquals(listOf("https://p.example/manifest.json"), profile.pluginUrls)
        assertEquals(listOf("tt3"), profile.library.map { it.id }, "an unreadable row doesn't cost the others")
        assertEquals(1, profile.progress.size)
        assertEquals(1, profile.watched.size)
    }

    @Test
    fun explainsWhatIsWrongWithAFile() {
        fun problem(text: String) = assertFailsWith<NuvioBackupException> { NuvioBackupParser.parse(text) }.problem
        assertEquals(NuvioBackupProblem.NotABackup, problem("not json"))
        assertEquals(NuvioBackupProblem.NotABackup, problem("[]"))
        assertEquals(NuvioBackupProblem.NotABackup, problem("""{"hello":1}"""))
        assertEquals(NuvioBackupProblem.NewerVersion, problem("""{"format":"nuvio_account_backup","version":2,"data":{}}"""))
        assertEquals(NuvioBackupProblem.Empty, problem("""{"format":"nuvio_account_backup","version":1,"data":{}}"""))
    }

    @Test
    fun bringsTheAccountIntoLocalModeWithoutAServer(): Unit = runBlocking {
        val withKeys = accountBackup.trimEnd().dropLast(1) +
            ""","provider_credentials":[{"profile_id":1,"provider":"tmdb","credential_json":{"api_key":"tmdb-key"}}]}"""
        assertTrue(NuvioBackupImporter.isAvailable(AuthState.Unauthenticated))

        val result = NuvioBackupImporter.import(NuvioBackupParser.parse(withKeys))

        assertEquals(emptySet(), result.failedParts)
        assertEquals(2, result.profiles)
        assertTrue(AuthRepository.state.value.isAnonymous)
        assertEquals(listOf("Living room", "Kids"), ProfileRepository.state.value.profiles.map { it.name })
        assertEquals(1, ProfileRepository.activeProfileId)

        fun assertFirstProfile() {
            assertEquals("OCEAN", ThemeSettingsRepository.selectedTheme.value.name)
            PlayerSettingsRepository.ensureLoaded()
            assertEquals(2.5f, PlayerSettingsRepository.uiState.value.holdToSpeedValue)
            assertFalse(PlayerSettingsRepository.uiState.value.skipIntroEnabled)
            assertEquals("tmdb-key", TmdbSettingsRepository.snapshot().apiKey)
            AddonRepository.initialize()
            assertEquals(
                listOf("http://127.0.0.1:9/first/manifest.json" to true, "http://127.0.0.1:9/second/manifest.json" to false),
                AddonRepository.uiState.value.addons.map { it.manifestUrl to it.enabled },
            )
            LibraryRepository.ensureLoaded()
            assertEquals(1_760_000_000_000, LibraryRepository.savedItem("tt0111161")?.savedAtEpochMs)
            WatchProgressRepository.ensureLoaded()
            assertEquals(600_000, WatchProgressRepository.progressForVideo("tt0903747:1:2", "tt0903747", 1, 2)?.lastPositionMs)
            WatchedRepository.ensureLoaded()
            assertTrue(WatchedRepository.isWatched("tt0903747", "series", 1, 1))
            assertEquals(1_740_000_000_000, WatchedRepository.uiState.value.items.single().markedAtEpochMs)
            CollectionRepository.initialize()
            assertEquals(listOf("Weekend"), CollectionRepository.collections.value.map { it.title })
            assertTrue(HomeCatalogSettingsRepository.snapshot().hideUnreleasedContent)
        }
        assertFirstProfile()

        // The second profile only has settings from the web app.
        ProfileRepository.selectProfile(3)
        assertEquals("EMERALD", ThemeSettingsRepository.selectedTheme.value.name)
        PlayerSettingsRepository.ensureLoaded()
        assertEquals("es", PlayerSettingsRepository.uiState.value.preferredSubtitleLanguage)
        assertEquals("device", PlayerSettingsRepository.uiState.value.preferredAudioLanguage)
        assertEquals(98f, PlayerSettingsRepository.uiState.value.nextEpisodeThresholdPercent)
        LibraryRepository.ensureLoaded()
        assertEquals(null, LibraryRepository.savedItem("tt0111161"), "profiles stay separate")
        assertTrue(LibraryRepository.isSaved("tt0114709"))

        // Everything was saved, and importing twice changes nothing.
        ProfileRepository.selectProfile(1)
        assertFirstProfile()
        NuvioBackupImporter.import(NuvioBackupParser.parse(withKeys))
        assertFirstProfile()
    }
}
