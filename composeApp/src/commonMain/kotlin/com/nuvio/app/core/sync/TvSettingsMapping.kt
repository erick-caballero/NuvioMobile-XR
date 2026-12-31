package com.nuvio.app.core.sync

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull

/**
 * Picks the settings that Nuvio on a TV or on the web shares with this app out of [tvFeatures], the
 * `features` of its settings, and lays them over [mobileFeatures]. Both use the same value encoding
 * and mostly the same names. Settings that only one of them has, or that mean something else on a TV
 * (such as text sizes, made for a couch), are left as they are.
 */
internal fun overlayTvSettings(mobileFeatures: JsonObject, tvFeatures: JsonObject): JsonObject {
    val result = mobileFeatures.toMutableMap()
    sharedSettings.forEach { (feature, keys) ->
        val source = tvFeatures[feature] as? JsonObject ?: return@forEach
        val target = (result[feature] as? JsonObject).orEmpty().toMutableMap()
        keys.forEach { key ->
            val value = source[key.tvName] as? JsonObject ?: return@forEach
            key.convert(value)?.let { target[key.name] = it }
        }
        result[feature] = JsonObject(target)
    }
    return JsonObject(result)
}

/** Whether [tvFeatures] holds anything [overlayTvSettings] would carry over. */
internal fun hasSharedTvSettings(tvFeatures: JsonObject): Boolean =
    sharedSettings.any { (feature, keys) ->
        val source = tvFeatures[feature] as? JsonObject
        source != null && keys.any { it.tvName in source }
    }

private enum class SettingKind { Text, Flag, Number, Decimal, Set, Language }

private class SharedSetting(val name: String, val kind: SettingKind, val tvName: String = name) {
    fun convert(value: JsonObject): JsonObject? {
        val type = (value["type"] as? JsonPrimitive)?.contentOrNull
        return when (kind) {
            SettingKind.Text -> value.takeIf { type == "string" }
            SettingKind.Flag -> value.takeIf { type == "boolean" }
            SettingKind.Number -> value.takeIf { type == "int" }
            SettingKind.Set -> value.takeIf { type == "string_set" }
            // The web app saves 99.0 as a whole number.
            SettingKind.Decimal -> (value["value"] as? JsonPrimitive)?.floatOrNull
                ?.takeIf { type == "int" || type == "float" }?.let(::encodeSyncFloat)
            // "DEVICE" and "DEFAULT" on a TV are lower case here.
            SettingKind.Language -> (value["value"] as? JsonPrimitive)?.contentOrNull
                ?.takeIf { type == "string" && it.isNotBlank() }?.let { encodeSyncString(it.lowercase()) }
        }
    }
}

private fun flags(vararg names: String) = names.map { SharedSetting(it, SettingKind.Flag) }

private val sharedSettings: Map<String, List<SharedSetting>> = mapOf(
    "theme_settings" to listOf(
        SharedSetting("selected_theme", SettingKind.Text),
        SharedSetting("custom_theme_colors", SettingKind.Text),
        SharedSetting("amoled_enabled", SettingKind.Flag, tvName = "amoled_mode"),
    ),
    PROFILE_PLAYER_SETTINGS_FEATURE to flags(
        "show_player_loading_status",
        "pause_overlay_enabled",
        "subtitle_bold",
        "subtitle_outline_enabled",
        "subtitle_strip_sdh",
        "subtitle_use_forced_subtitles",
        "subtitle_show_only_preferred_languages",
        "stream_reuse_last_link_enabled",
        "stream_auto_play_fallback_on_failure",
        "stream_auto_play_next_episode_enabled",
        "stream_auto_play_next_episode_fallback_enabled",
        "stream_auto_play_reuse_binge_group",
        "preload_next_episode_sources",
        "skip_intro_enabled",
        "still_watching_enabled",
    ) + listOf(
        SharedSetting("show_loading_overlay", SettingKind.Flag, tvName = "loading_overlay_enabled"),
        SharedSetting("show_parental_guide", SettingKind.Flag, tvName = "parental_guide_enabled"),
        SharedSetting("preferred_audio_language", SettingKind.Language),
        SharedSetting("secondary_preferred_audio_language", SettingKind.Language),
        SharedSetting("preferred_subtitle_language", SettingKind.Language, tvName = "subtitle_preferred_language"),
        SharedSetting("secondary_preferred_subtitle_language", SettingKind.Language, tvName = "subtitle_secondary_language"),
        SharedSetting(
            "stream_auto_play_prefer_binge_group",
            SettingKind.Flag,
            tvName = "stream_auto_play_prefer_bingegroup_next_episode",
        ),
        SharedSetting("stream_reuse_last_link_cache_hours", SettingKind.Number),
        SharedSetting("stream_auto_play_fallback_max_sources", SettingKind.Number),
        SharedSetting("stream_auto_play_fallback_startup_timeout_seconds", SettingKind.Number),
        SharedSetting("stream_auto_play_timeout_seconds", SettingKind.Number),
        SharedSetting("still_watching_episode_threshold", SettingKind.Number),
        SharedSetting("stream_auto_play_mode", SettingKind.Text),
        SharedSetting("stream_auto_play_source", SettingKind.Text),
        SharedSetting("stream_auto_play_regex", SettingKind.Text),
        SharedSetting("stream_auto_play_selected_addons", SettingKind.Set),
        SharedSetting("stream_auto_play_selected_plugins", SettingKind.Set),
        SharedSetting("auto_skip_segment_types", SettingKind.Set),
        SharedSetting("next_episode_threshold_mode", SettingKind.Text),
        SharedSetting("next_episode_threshold_percent_v2", SettingKind.Decimal),
        SharedSetting("next_episode_threshold_minutes_before_end_v2", SettingKind.Decimal),
    ),
    PROFILE_TMDB_SETTINGS_FEATURE to flags(
        "tmdb_enabled",
        "tmdb_use_trailers",
        "tmdb_use_artwork",
        "tmdb_use_basic_info",
        "tmdb_use_details",
        "tmdb_use_credits",
        "tmdb_use_productions",
        "tmdb_use_networks",
        "tmdb_use_episodes",
        "tmdb_use_season_posters",
        "tmdb_use_more_like_this",
        "tmdb_use_collections",
    ) + SharedSetting("tmdb_language", SettingKind.Text),
    PROFILE_MDBLIST_SETTINGS_FEATURE to flags("mdblist_enabled", "mdblist_show_on_hero") +
        SharedSetting("mdblist_rating_order", SettingKind.Text),
    PROFILE_DEBRID_SETTINGS_FEATURE to flags("debrid_enabled", "debrid_format_server_results") + listOf(
        SharedSetting("debrid_stream_name_template", SettingKind.Text),
        SharedSetting("debrid_stream_description_template", SettingKind.Text),
    ),
)
