package com.auramusic.app.core.recommendations

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/** One logged listen, decoupled from Room so the profile code stays pure and unit-testable. */
data class ListeningEvent(
    val videoId: String,
    val artist: String,
    val genre: String,
    val album: String,
    val timestampMs: Long,
    /** 0..23, or -1 when unknown (e.g. migrated legacy counts). */
    val hourOfDay: Int,
    val durationPlayedMs: Long,
    val durationSeconds: Int,
    val completed: Boolean
)

/**
 * Per-device taste model built from the full playback log (not just the last few tracks).
 *
 * - Every listen is weighted by how much of the track was played (full listen > partial > early skip)
 *   and decays with age (half-life [HALF_LIFE_DAYS]), so recent habits dominate but long-term favorites
 *   still count.
 * - Early skips push the artist/genre down, not just the single track.
 * - Listens are also bucketed by time of day so the ranker can favor what you play in the morning vs. at night.
 * - Weights are log-compressed and confidence-scaled, so a handful of plays can't swamp favorites and
 *   a huge history can't drown everything else out.
 */
class TasteProfile private constructor(
    val artistWeights: Map<String, Float>,
    val genreWeights: Map<String, Float>,
    val albumWeights: Map<String, Float>,
    private val contextArtistWeights: Map<Int, Map<String, Float>>,
    private val contextGenreWeights: Map<Int, Map<String, Float>>,
    /** videoId -> number of listens in the last [OVERPLAY_WINDOW_MS]. */
    val recentPlayCounts: Map<String, Int>,
    val eventCount: Int
) {
    val isEmpty: Boolean get() = eventCount == 0

    /** 0..1: how much listening history backs this profile. Drives how much generic content is still fetched. */
    val maturity: Float get() = (eventCount / MATURE_EVENTS).coerceIn(0f, 1f)

    fun contextArtistWeight(bucket: Int, artist: String): Float = contextArtistWeights[bucket]?.get(artist) ?: 0f

    fun contextGenreWeight(bucket: Int, genre: String): Float = contextGenreWeights[bucket]?.get(genre) ?: 0f

    fun knowsArtist(artist: String): Boolean = artistWeights.containsKey(artist)

    fun topArtists(n: Int): List<String> = topKeys(artistWeights, n)

    fun topGenres(n: Int): List<String> = topKeys(genreWeights, n)

    private fun topKeys(weights: Map<String, Float>, n: Int): List<String> = weights.entries
        .filter { it.value > 0f }
        .sortedByDescending { it.value }
        .take(n)
        .map { it.key }

    companion object {
        const val HALF_LIFE_DAYS = 30.0
        const val OVERPLAY_WINDOW_MS = 48L * 60 * 60 * 1000
        private const val DAY_MS = 86_400_000.0
        private const val SKIP_THRESHOLD_MS = 30_000L
        private const val MIN_CONFIDENT_EVENTS = 25f
        private const val MATURE_EVENTS = 120f
        private const val MIN_CONTEXT_EVENTS = 5
        private const val CONFIDENT_CONTEXT_EVENTS = 20f

        val EMPTY = TasteProfile(
            emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), 0
        )

        /** morning 5-11, afternoon 12-16, evening 17-21, night 22-4. */
        fun timeBucket(hourOfDay: Int): Int = when (hourOfDay) {
            in 5..11 -> 0
            in 12..16 -> 1
            in 17..21 -> 2
            else -> 3
        }

        /**
         * How much one listen says about taste: +1 for a full listen, a fraction for a partial one,
         * and negative for an early skip.
         */
        internal fun eventSignal(event: ListeningEvent): Float {
            if (event.completed) return 1f
            val totalMs = event.durationSeconds.coerceAtLeast(1) * 1000f
            val ratio = (event.durationPlayedMs / totalMs).coerceIn(0f, 1f)
            return if (event.durationPlayedMs < SKIP_THRESHOLD_MS && ratio < 0.5f) {
                -0.6f
            } else {
                ratio.coerceAtLeast(0.2f)
            }
        }

        fun build(events: List<ListeningEvent>, nowMs: Long = System.currentTimeMillis()): TasteProfile {
            if (events.isEmpty()) return EMPTY

            val artistRaw = HashMap<String, Float>()
            val genreRaw = HashMap<String, Float>()
            val albumRaw = HashMap<String, Float>()
            val ctxArtistRaw = HashMap<Int, HashMap<String, Float>>()
            val ctxGenreRaw = HashMap<Int, HashMap<String, Float>>()
            val ctxCounts = HashMap<Int, Int>()
            val recentCounts = HashMap<String, Int>()
            var used = 0

            for (event in events) {
                val artists = LocalRecommendationEngine.splitArtists(event.artist)
                if (artists.isEmpty()) continue
                used++

                val signal = eventSignal(event)
                val ageMs = (nowMs - event.timestampMs).coerceAtLeast(0L)
                val decay = 0.5.pow(ageMs / DAY_MS / HALF_LIFE_DAYS).toFloat()
                val weight = signal * decay

                val genre = LocalRecommendationEngine.normalize(event.genre)
                val album = LocalRecommendationEngine.normalize(event.album)
                    .takeIf { it.isNotBlank() && it != "youtube music" }

                artists.forEach { artistRaw[it] = (artistRaw[it] ?: 0f) + weight }
                if (genre.isNotBlank()) genreRaw[genre] = (genreRaw[genre] ?: 0f) + weight
                if (album != null) albumRaw[album] = (albumRaw[album] ?: 0f) + weight

                if (event.hourOfDay in 0..23) {
                    val bucket = timeBucket(event.hourOfDay)
                    ctxCounts[bucket] = (ctxCounts[bucket] ?: 0) + 1
                    val bucketArtists = ctxArtistRaw.getOrPut(bucket) { HashMap() }
                    artists.forEach { bucketArtists[it] = (bucketArtists[it] ?: 0f) + weight }
                    if (genre.isNotBlank()) {
                        val bucketGenres = ctxGenreRaw.getOrPut(bucket) { HashMap() }
                        bucketGenres[genre] = (bucketGenres[genre] ?: 0f) + weight
                    }
                }

                if (signal > 0f && event.videoId.isNotBlank() && ageMs <= OVERPLAY_WINDOW_MS) {
                    recentCounts[event.videoId] = (recentCounts[event.videoId] ?: 0) + 1
                }
            }
            if (used == 0) return EMPTY

            val confidence = (used / MIN_CONFIDENT_EVENTS).coerceAtMost(1f)
            val ctxArtists = HashMap<Int, Map<String, Float>>()
            val ctxGenres = HashMap<Int, Map<String, Float>>()
            for ((bucket, count) in ctxCounts) {
                if (count < MIN_CONTEXT_EVENTS) continue
                val bucketConfidence = (count / CONFIDENT_CONTEXT_EVENTS).coerceAtMost(1f)
                ctxArtists[bucket] = compress(ctxArtistRaw[bucket].orEmpty(), 3f * bucketConfidence, -1.5f)
                ctxGenres[bucket] = compress(ctxGenreRaw[bucket].orEmpty(), 2f * bucketConfidence, -1f)
            }

            return TasteProfile(
                artistWeights = compress(artistRaw, 6f * confidence, -3f),
                genreWeights = compress(genreRaw, 4f * confidence, -2f),
                albumWeights = compress(albumRaw, 3f * confidence, -1f),
                contextArtistWeights = ctxArtists,
                contextGenreWeights = ctxGenres,
                recentPlayCounts = recentCounts,
                eventCount = used
            )
        }

        /** Log-compress so the strongest key maps to [top] and outliers can't dominate; clamp negatives at [floor]. */
        private fun compress(raw: Map<String, Float>, top: Float, floor: Float): Map<String, Float> {
            val reference = raw.values.maxOfOrNull { abs(it) } ?: return emptyMap()
            if (reference <= 0f || top <= 0f) return emptyMap()
            val scale = top / ln(1f + reference)
            val out = HashMap<String, Float>(raw.size)
            for ((key, value) in raw) {
                val compressed = ln(1f + abs(value)) * scale
                val signed = if (value < 0f) -compressed else compressed
                out[key] = signed.coerceAtLeast(floor)
            }
            return out
        }
    }
}
