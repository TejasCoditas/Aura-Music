package com.auramusic.app.core.recommendations

import com.auramusic.app.domain.model.AuraTrack
import kotlin.math.ln
import kotlin.math.min

/** A track you actually listened to, with how often and when you last did. Built from the playback log. */
data class PlayedTrack(
    val track: AuraTrack,
    val plays: Int,
    val lastPlayedMs: Long
)

/**
 * Network-free discovery built purely from the on-device listening log, plus the policy that decides how
 * much generic (non-personal) content is still worth fetching as the taste profile matures.
 */
object LocalDiscovery {
    private const val DAY_MS = 86_400_000L

    /** Below this maturity the profile is too thin, so generic charts and default seeds still fill the pool. */
    const val COLD_START_MATURITY = 0.25f
    private const val MATURE_MATURITY = 0.75f

    /** How many generic chart tracks to mix into the home candidate pool. */
    fun genericChartBudget(maturity: Float): Int = when {
        maturity < COLD_START_MATURITY -> Int.MAX_VALUE
        maturity < MATURE_MATURITY -> 30
        else -> 10
    }

    /** Hardcoded default seed songs only make sense before we know anything about the user. */
    fun useDefaultSeeds(maturity: Float): Boolean = maturity < COLD_START_MATURITY

    /** Most-listened tracks first (recent listens break ties). No network needed. */
    fun topPlayed(played: List<PlayedTrack>, limit: Int): List<AuraTrack> = played
        .filter { isPlayable(it.track) }
        .sortedWith(compareByDescending<PlayedTrack> { it.plays }.thenByDescending { it.lastPlayedMs })
        .take(limit)
        .map { it.track }

    /**
     * Songs you love but haven't played in a while: favorites and repeat listens whose last play is at
     * least [minGapDays] ago and that are not in the visible recents. Capped at two songs per artist.
     */
    fun rediscover(
        played: List<PlayedTrack>,
        favorites: List<AuraTrack>,
        recentlyPlayed: List<AuraTrack>,
        nowMs: Long,
        minGapDays: Int = 14,
        limit: Int = 12
    ): List<AuraTrack> {
        val recentKeys = recentlyPlayed.mapTo(mutableSetOf()) { LocalRecommendationEngine.songIdentityKey(it) }
        val statsByKey = played.groupBy { LocalRecommendationEngine.songIdentityKey(it.track) }
            .mapValues { (_, rows) -> rows.sumOf { it.plays } to rows.maxOf { it.lastPlayedMs } }
        val favoriteKeys = favorites.mapTo(mutableSetOf()) { LocalRecommendationEngine.songIdentityKey(it) }

        val pool = LinkedHashMap<String, AuraTrack>()
        favorites.forEach { pool.putIfAbsent(LocalRecommendationEngine.songIdentityKey(it), it) }
        played.filter { it.plays >= 2 }
            .forEach { pool.putIfAbsent(LocalRecommendationEngine.songIdentityKey(it.track), it.track) }

        val scored = pool.entries.mapNotNull { (key, track) ->
            if (!isPlayable(track) || key in recentKeys) return@mapNotNull null
            val stats = statsByKey[key]
            val gapDays = if (stats == null) Long.MAX_VALUE else ((nowMs - stats.second) / DAY_MS)
            if (gapDays < minGapDays) return@mapNotNull null
            val plays = stats?.first ?: 0
            val staleness = min(gapDays, 90L) / 90f
            val score = ln(1f + plays) + (if (key in favoriteKeys) 2f else 0f) + staleness * 0.5f
            track to score
        }.sortedByDescending { it.second }

        val perArtist = mutableMapOf<String, Int>()
        val out = mutableListOf<AuraTrack>()
        for ((track, _) in scored) {
            if (out.size >= limit) break
            val lead = LocalRecommendationEngine.splitArtists(track.artist).firstOrNull().orEmpty()
            if ((perArtist[lead] ?: 0) >= 2) continue
            perArtist[lead] = (perArtist[lead] ?: 0) + 1
            out += track
        }
        return out
    }

    /**
     * Tracks to ask YouTube Music for "radio" (similar songs) from: your most-played songs, with a bonus
     * for favorites, one per artist so the radios cover different parts of your taste.
     */
    fun pickRadioSeeds(played: List<PlayedTrack>, favorites: List<AuraTrack>, count: Int = 3): List<AuraTrack> {
        val favoriteKeys = favorites.mapTo(mutableSetOf()) { LocalRecommendationEngine.songIdentityKey(it) }
        val seeds = mutableListOf<AuraTrack>()
        val usedArtists = mutableSetOf<String>()
        played.filter { isPlayable(it.track) }
            .sortedByDescending {
                it.plays + (if (LocalRecommendationEngine.songIdentityKey(it.track) in favoriteKeys) 3 else 0)
            }
            .forEach {
                if (seeds.size >= count) return@forEach
                val lead = LocalRecommendationEngine.splitArtists(it.track.artist).firstOrNull().orEmpty()
                if (usedArtists.add(lead)) seeds += it.track
            }
        if (seeds.size < count) {
            favorites.filter { isPlayable(it) }.forEach {
                if (seeds.size >= count) return@forEach
                val lead = LocalRecommendationEngine.splitArtists(it.artist).firstOrNull().orEmpty()
                if (usedArtists.add(lead)) seeds += it
            }
        }
        return seeds
    }

    private fun isPlayable(track: AuraTrack): Boolean =
        track.videoId.isNotBlank() && !track.videoId.startsWith("spotify_pending")
}
