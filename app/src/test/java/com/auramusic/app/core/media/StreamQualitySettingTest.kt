package com.auramusic.app.core.media

import org.junit.Assert.assertEquals
import org.junit.Test

class StreamQualitySettingTest {

    @Test
    fun legacyPresets_mapOntoTheNewVocabulary() {
        assertEquals(StreamQualitySetting.AUTO, StreamQualitySetting.fromLegacyPreset("Auto"))
        assertEquals(StreamQualitySetting.AUTO, StreamQualitySetting.fromLegacyPreset(null))
        assertEquals(StreamQualitySetting.MAX, StreamQualitySetting.fromLegacyPreset("Max - best available"))
        assertEquals(StreamQualitySetting.HIGH, StreamQualitySetting.fromLegacyPreset("High Opus - 256kbps"))
        assertEquals(StreamQualitySetting.HIGH, StreamQualitySetting.fromLegacyPreset("High AAC - 256kbps"))
        assertEquals(StreamQualitySetting.MEDIUM, StreamQualitySetting.fromLegacyPreset("Medium - 128-160kbps"))
        assertEquals(StreamQualitySetting.LOW, StreamQualitySetting.fromLegacyPreset("Low - 66-96kbps"))
        assertEquals(StreamQualitySetting.DATA_SAVER, StreamQualitySetting.fromLegacyPreset("Data Saver - lowest available"))
    }

    @Test
    fun everyFixedSettingResolvesToAPresetTheResolverUnderstands() {
        // Round-trips through the legacy mapper, which mirrors the resolver's preset parsing.
        StreamQualitySetting.entries.filter { it != StreamQualitySetting.AUTO }.forEach {
            assertEquals(it, StreamQualitySetting.fromLegacyPreset(it.presetKey))
        }
    }

    @Test
    fun legacyAutoCaps_keepTheirMeaning() {
        assertEquals(StreamQualitySetting.AUTO, StreamQualitySetting.fromLegacyCap(StreamQualityTier.MAX))
        assertEquals(StreamQualitySetting.HIGH, StreamQualitySetting.fromLegacyCap(StreamQualityTier.HIGH))
        assertEquals(StreamQualitySetting.MEDIUM, StreamQualitySetting.fromLegacyCap(StreamQualityTier.NORMAL))
        assertEquals(StreamQualitySetting.LOW, StreamQualitySetting.fromLegacyCap(StreamQualityTier.LOW))
    }

    @Test
    fun fromName_fallsBackToDefault() {
        assertEquals(StreamQualitySetting.MEDIUM, StreamQualitySetting.fromName("medium", StreamQualitySetting.AUTO))
        assertEquals(StreamQualitySetting.AUTO, StreamQualitySetting.fromName("bogus", StreamQualitySetting.AUTO))
    }
}

class VideoQualitySettingTest {

    @Test
    fun legacyVideoPresets_mapOntoTheNewVocabulary() {
        assertEquals(VideoQualitySetting.AUTO, VideoQualitySetting.fromLegacyPreset("Auto (1080p)"))
        assertEquals(VideoQualitySetting.AUTO, VideoQualitySetting.fromLegacyPreset(null))
        assertEquals(VideoQualitySetting.P1080, VideoQualitySetting.fromLegacyPreset("1080p"))
        assertEquals(VideoQualitySetting.P720, VideoQualitySetting.fromLegacyPreset("720p"))
        assertEquals(VideoQualitySetting.P480, VideoQualitySetting.fromLegacyPreset("480p"))
        assertEquals(VideoQualitySetting.P360, VideoQualitySetting.fromLegacyPreset("360p"))
    }

    @Test
    fun auto_picksTheSharpestResolutionTheConnectionSustains() {
        assertEquals(VideoQualitySetting.P360, VideoQualitySetting.sustainable(0))
        assertEquals(VideoQualitySetting.P360, VideoQualitySetting.sustainable(1_000))
        assertEquals(VideoQualitySetting.P480, VideoQualitySetting.sustainable(2_000))
        assertEquals(VideoQualitySetting.P720, VideoQualitySetting.sustainable(4_000))
        assertEquals(VideoQualitySetting.P1080, VideoQualitySetting.sustainable(50_000))
    }

    @Test
    fun fixedSettingsExposeAPresetTheResolverParses() {
        VideoQualitySetting.fixed.forEach {
            assertEquals(it, VideoQualitySetting.fromLegacyPreset(it.presetKey))
        }
    }
}
