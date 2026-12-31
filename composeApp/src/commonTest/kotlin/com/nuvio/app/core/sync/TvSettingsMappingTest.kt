package com.nuvio.app.core.sync

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TvSettingsMappingTest {
    private fun features(vararg values: Pair<String, Map<String, JsonObject>>) =
        JsonObject(values.associate { (name, settings) -> name to JsonObject(settings) })

    @Test
    fun carriesSharedSettingsOverUnderTheirNamesHere() {
        val result = overlayTvSettings(
            mobileFeatures = buildJsonObject {},
            tvFeatures = features(
                "theme_settings" to mapOf("amoled_mode" to encodeSyncBoolean(true)),
                "player_settings" to mapOf(
                    "subtitle_preferred_language" to encodeSyncString("es"),
                    "preferred_audio_language" to encodeSyncString("DEVICE"),
                    "next_episode_threshold_percent_v2" to encodeSyncInt(98),
                ),
            ),
        )
        assertEquals(true, result.getValue("theme_settings").jsonObject.decodeSyncBoolean("amoled_enabled"))
        val player = result.getValue("player_settings").jsonObject
        assertEquals("es", player.decodeSyncString("preferred_subtitle_language"))
        assertEquals("device", player.decodeSyncString("preferred_audio_language"))
        assertEquals(98f, player.decodeSyncFloat("next_episode_threshold_percent_v2"))
    }

    @Test
    fun leavesEverythingElseAsItIs() {
        val mobile = features(
            "player_settings" to mapOf(
                "hold_to_speed_value" to encodeSyncFloat(2.5f),
                "subtitle_font_size_sp" to encodeSyncInt(20),
                "subtitle_text_color" to encodeSyncString("#FFFFFFFF"),
                "skip_intro_enabled" to encodeSyncBoolean(true),
            ),
        )
        val result = overlayTvSettings(
            mobile,
            features(
                "player_settings" to mapOf(
                    "subtitle_size" to encodeSyncInt(120),
                    // A number on a TV, text here.
                    "subtitle_text_color" to encodeSyncInt(-1),
                    "skip_intro_enabled" to encodeSyncBoolean(false),
                ),
                "layout_settings" to mapOf("search_discover_enabled" to encodeSyncBoolean(true)),
            ),
        )
        val player = result.getValue("player_settings").jsonObject
        assertEquals(2.5f, player.decodeSyncFloat("hold_to_speed_value"))
        assertEquals(20, player.decodeSyncInt("subtitle_font_size_sp"))
        assertEquals("#FFFFFFFF", player.decodeSyncString("subtitle_text_color"))
        assertEquals(false, player.decodeSyncBoolean("skip_intro_enabled"))
        assertNull(player["subtitle_size"])
        assertFalse("layout_settings" in result)
    }

    @Test
    fun knowsWhenThereIsNothingToCarryOver() {
        assertTrue(hasSharedTvSettings(features("tmdb_settings" to mapOf("tmdb_enabled" to encodeSyncBoolean(true)))))
        assertFalse(hasSharedTvSettings(features("layout_settings" to mapOf("x" to encodeSyncBoolean(true)))))
    }
}
