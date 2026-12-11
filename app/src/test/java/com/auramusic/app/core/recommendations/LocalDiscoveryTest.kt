package com.auramusic.app.core.recommendations

import com.auramusic.app.domain.model.AuraTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalDiscoveryTest {
    private val now = 1_800_000_000_000L
    private val dayMs = 86_400_000L

    private fun track(id: String, artist: String = "Artist $id", title: String = "Song $id") =
        AuraTrack(id = "yt_$id", videoId = id, title = title, artist = artist)

    private fun played(id: String, plays: Int, daysAgo: Int, artist: String = "Artist $id") =
        PlayedTrack(track(id, artist), plays, now - daysAgo * dayMs)

    @Test
    fun genericBudgetShrinksAsProfileMatures() {
        assertEquals(Int.MAX_VALUE, LocalDiscovery.genericChartBudget(0.1f))
        assertEquals(30, LocalDiscovery.genericChartBudget(0.5f))
        assertEquals(10, LocalDiscovery.genericChartBudget(0.9f))
        assertTrue(LocalDiscovery.useDefaultSeeds(0.1f))
        assertFalse(LocalDiscovery.useDefaultSeeds(0.5f))
    }

    @Test
    fun maturityGrowsWithListeningHistory() {
        fun event(i: Int) = ListeningEvent("v$i", "Artist", "Rock", "", 1L, 12, 200_000L, 210, true)
        assertEquals(0f, TasteProfile.EMPTY.maturity, 0.0001f)
        assertTrue(TasteProfile.build(List(10) { event(it) }, 1L).maturity < LocalDiscovery.COLD_START_MATURITY)
        assertEquals(1f, TasteProfile.build(List(200) { event(it) }, 1L).maturity, 0.0001f)
    }

    @Test
    fun topPlayedOrdersByPlaysThenRecency() {
        val result = LocalDiscovery.topPlayed(
            listOf(played("a", 3, 5), played("b", 9, 30), played("c", 3, 1)),
            limit = 2
        )
        assertEquals(listOf("b", "c"), result.map { it.videoId })
    }

    @Test
    fun rediscoverReturnsLovedSongsNotPlayedLately() {
        val stale = played("stale", plays = 8, daysAgo = 40)
        val fresh = played("fresh", plays = 8, daysAgo = 2)
        val once = played("once", plays = 1, daysAgo = 60)
        val result = LocalDiscovery.rediscover(
            played = listOf(stale, fresh, once),
            favorites = emptyList(),
            recentlyPlayed = emptyList(),
            nowMs = now
        )
        assertEquals(listOf("stale"), result.map { it.videoId })
    }

    @Test
    fun rediscoverIncludesNeverPlayedFavoritesButNotVisibleRecents() {
        val favNew = track("favNew")
        val favRecent = track("favRecent")
        val result = LocalDiscovery.rediscover(
            played = emptyList(),
            favorites = listOf(favNew, favRecent),
            recentlyPlayed = listOf(favRecent),
            nowMs = now
        )
        assertEquals(listOf("favNew"), result.map { it.videoId })
    }

    @Test
    fun rediscoverCapsTwoSongsPerArtist() {
        val rows = (1..5).map { played("s$it", plays = 10 - it, daysAgo = 30, artist = "Same Artist") }
        val result = LocalDiscovery.rediscover(rows, emptyList(), emptyList(), now)
        assertEquals(2, result.size)
    }

    @Test
    fun radioSeedsAreMostPlayedOnePerArtist() {
        val rows = listOf(
            played("a1", 20, 1, artist = "A"),
            played("a2", 18, 1, artist = "A"),
            played("b1", 10, 1, artist = "B"),
            played("c1", 5, 1, artist = "C"),
            played("d1", 1, 1, artist = "D")
        )
        val seeds = LocalDiscovery.pickRadioSeeds(rows, favorites = emptyList(), count = 3)
        assertEquals(listOf("a1", "b1", "c1"), seeds.map { it.videoId })
    }

    @Test
    fun radioSeedsFallBackToFavoritesWhenNothingPlayed() {
        val seeds = LocalDiscovery.pickRadioSeeds(emptyList(), listOf(track("f1"), track("f2")), count = 3)
        assertEquals(listOf("f1", "f2"), seeds.map { it.videoId })
    }
}
