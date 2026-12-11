package com.auramusic.app.core.recommendations

import com.auramusic.app.domain.model.AuraTrack
import java.util.Calendar

/** Lightweight per-device ranking. It needs no account, model download, or recommendation server. */
object LocalRecommendationEngine {
    fun rankTracks(
        candidates: List<AuraTrack>,
        favorites: List<AuraTrack>,
        recentlyPlayed: List<AuraTrack>,
        interactionScores: Map<String, Float>,
        limit: Int = 40,
        favorOfficialVideos: Boolean = false,
        profile: TasteProfile? = null,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): List<AuraTrack> {
        if (candidates.isEmpty()) return emptyList()
        val activeProfile = profile?.takeUnless { it.isEmpty }
        val timeBucket = TasteProfile.timeBucket(hourOfDay)

        val artistWeights = mutableMapOf<String, Float>()
        val genreWeights = mutableMapOf<String, Float>()
        val albumWeights = mutableMapOf<String, Float>()
        favorites.forEach { addTaste(it, 5f, artistWeights, genreWeights, albumWeights) }
        recentlyPlayed.forEachIndexed { index, track ->
            val recencyWeight = (2.8f - index * 0.075f).coerceAtLeast(0.45f)
            val engagementWeight = ((interactionScores[track.videoId] ?: 0f) * 0.22f).coerceIn(-1.4f, 1.8f)
            addTaste(
                track,
                (recencyWeight + engagementWeight).coerceAtLeast(0.15f),
                artistWeights,
                genreWeights,
                albumWeights
            )
        }
        val likedIds = favorites.mapTo(mutableSetOf()) { it.videoId }
        val recentIds = recentlyPlayed.take(5).mapTo(mutableSetOf()) { it.videoId }

        val scored = candidates
            .distinctBy { songIdentityKey(it) }
            .mapIndexed { index, track ->
                var score = index * -0.001f
                splitArtists(track.artist).forEach { artist -> score += artistWeights[artist] ?: 0f }
                score += (genreWeights[normalize(track.genre)] ?: 0f) * 0.65f
                score += (albumWeights[normalize(track.album)] ?: 0f) * 0.35f
                score += interactionScores[track.videoId] ?: 0f
                if (track.videoId in likedIds) score += 12f
                if (track.videoId in recentIds) score -= 1.4f
                if (favorOfficialVideos) score += videoQualityScore(track.title)
                if (activeProfile != null) score += historyScore(track, activeProfile, timeBucket)
                ScoredTrack(track, score)
            }.sortedByDescending { it.score }

        // Keep the shelf from becoming a row of near-identical artists, and never duplicate songs.
        val selected = mutableListOf<ScoredTrack>()
        val selectedKeys = mutableSetOf<String>()
        val artistCounts = mutableMapOf<String, Int>()
        scored.forEach { item ->
            if (selected.size >= limit) return@forEach
            val songKey = songIdentityKey(item.track)
            if (songKey in selectedKeys) return@forEach

            val leadArtist = splitArtists(item.track.artist).firstOrNull().orEmpty()
            if ((artistCounts[leadArtist] ?: 0) < 2) {
                selected += item
                selectedKeys += songKey
                artistCounts[leadArtist] = (artistCounts[leadArtist] ?: 0) + 1
            }
        }
        if (selected.size < limit) {
            scored.forEach { item ->
                if (selected.size >= limit) return@forEach
                val songKey = songIdentityKey(item.track)
                if (songKey !in selectedKeys) {
                    selected += item
                    selectedKeys += songKey
                }
            }
        }
        val base = selected.take(limit)
        val result = if (activeProfile != null) {
            withDiscoverySlots(base, scored, selectedKeys, activeProfile, artistWeights.keys, limit)
        } else {
            base
        }
        return result.map { it.track }
    }

    /**
     * Taste learned from the full listening log: long-term artist/genre/album affinity (time-decayed,
     * skip-aware), what you tend to play at this time of day, and a penalty for songs on heavy repeat.
     */
    private fun historyScore(track: AuraTrack, profile: TasteProfile, timeBucket: Int): Float {
        var score = 0f
        val genre = normalize(track.genre)
        splitArtists(track.artist).forEach { artist ->
            score += profile.artistWeights[artist] ?: 0f
            score += profile.contextArtistWeight(timeBucket, artist)
        }
        score += (profile.genreWeights[genre] ?: 0f) * 0.5f
        score += profile.contextGenreWeight(timeBucket, genre)
        score += (profile.albumWeights[normalize(track.album)] ?: 0f) * 0.3f
        val recentPlays = profile.recentPlayCounts[track.videoId] ?: 0
        if (recentPlays >= 2) score -= ((recentPlays - 1) * 0.8f).coerceAtMost(3.5f)
        return score
    }

    /**
     * Reserve roughly 20% of the shelf for artists you have not heard yet whose genre matches your top
     * genres, so the feed does not collapse into a filter bubble. Discovery picks are spread through the
     * shelf instead of being pushed to the bottom.
     */
    private fun withDiscoverySlots(
        base: List<ScoredTrack>,
        scored: List<ScoredTrack>,
        selectedKeys: Set<String>,
        profile: TasteProfile,
        recentOrFavoriteArtists: Set<String>,
        limit: Int
    ): List<ScoredTrack> {
        val slots = if (limit >= 5) (limit * 0.2f).toInt().coerceAtLeast(1) else 0
        if (slots == 0) return base

        val topGenres = profile.topGenres(5).toSet()
        if (topGenres.isEmpty()) return base
        fun isDiscovery(item: ScoredTrack): Boolean {
            val lead = splitArtists(item.track.artist).firstOrNull() ?: return false
            return !profile.knowsArtist(lead) && lead !in recentOrFavoriteArtists &&
                normalize(item.track.genre) in topGenres
        }

        val inShelf = base.filter(::isDiscovery)
        if (inShelf.size >= slots) return base

        val shelfArtists = base.mapNotNullTo(mutableSetOf()) { splitArtists(it.track.artist).firstOrNull() }
        val extras = scored
            .filter { songIdentityKey(it.track) !in selectedKeys && isDiscovery(it) }
            .distinctBy { splitArtists(it.track.artist).firstOrNull() }
            .filter { splitArtists(it.track.artist).firstOrNull() !in shelfArtists }
            .take(slots - inShelf.size)
        if (extras.isEmpty()) return base

        val discovery = inShelf + extras
        val regular = base.filterNot(::isDiscovery).take((limit - discovery.size).coerceAtLeast(0))
        val out = regular.toMutableList()
        discovery.forEachIndexed { i, item -> out.add((3 + 5 * i).coerceAtMost(out.size), item) }
        return out.take(limit)
    }

    fun songIdentityKey(track: AuraTrack): String {
        val leadArtist = splitArtists(track.artist).firstOrNull().orEmpty()
        val cleanTitle = track.title.lowercase()
            .replace(Regex("(?i)\\s*[\\[\\(]?(?:official\\s+)?(?:music\\s+)?(?:video|audio|visualizer|lyric video|lyrics|hd|4k|remastered)[\\]\\)]?"), "")
            .replace(Regex("(?i)\\s*[\\[\\(](?:feat\\.?|ft\\.?|with)\\s+[^\\)\\]]+[\\]\\)]"), "")
            .replace(Regex("[^\\p{L}\\p{N}]"), "")
            .trim()
        return if (leadArtist.isNotBlank() && cleanTitle.isNotBlank()) {
            "${leadArtist}_${cleanTitle}"
        } else {
            track.videoId.ifBlank { track.id }
        }
    }

    fun buildCategoryFilterContext(categoryCandidates: List<AuraTrack>): Pair<Set<String>, Set<String>> {
        if (categoryCandidates.isEmpty()) return emptySet<String>() to emptySet<String>()
        val relatedArtists = categoryCandidates.flatMap { splitArtists(it.artist) }.toSet()
        val relatedGenres = categoryCandidates.map { normalize(it.genre) }.filter(String::isNotBlank).toSet()
        return relatedArtists to relatedGenres
    }

    fun categoryMatches(track: AuraTrack, relatedArtists: Set<String>, relatedGenres: Set<String>): Boolean {
        if (relatedArtists.isEmpty() && relatedGenres.isEmpty()) return false
        return splitArtists(track.artist).any { it in relatedArtists } || normalize(track.genre) in relatedGenres
    }

    fun categoryMatches(track: AuraTrack, categoryCandidates: List<AuraTrack>): Boolean {
        if (categoryCandidates.isEmpty()) return false
        val (relatedArtists, relatedGenres) = buildCategoryFilterContext(categoryCandidates)
        return categoryMatches(track, relatedArtists, relatedGenres)
    }

    private fun addTaste(
        track: AuraTrack,
        weight: Float,
        artistWeights: MutableMap<String, Float>,
        genreWeights: MutableMap<String, Float>,
        albumWeights: MutableMap<String, Float>
    ) {
        splitArtists(track.artist).forEach { artist -> artistWeights[artist] = (artistWeights[artist] ?: 0f) + weight }
        normalize(track.genre).takeIf(String::isNotBlank)?.let { genre ->
            genreWeights[genre] = (genreWeights[genre] ?: 0f) + weight
        }
        normalize(track.album).takeIf { it.isNotBlank() && it != "youtube music" }?.let { album ->
            albumWeights[album] = (albumWeights[album] ?: 0f) + weight
        }
    }

    private fun videoQualityScore(title: String): Float {
        val value = title.lowercase()
        var score = if ("official" in value) 1.8f else 0f
        if ("official music video" in value || "official video" in value) score += 2.4f
        if (listOf("cover", "karaoke", "reaction", "nightcore", "slowed", "lyrics", "fanmade").any { it in value }) {
            score -= 6f
        }
        return score
    }

    internal fun splitArtists(value: String): List<String> = value
        .lowercase()
        .split(Regex("\\s*(?:,|;|/|&|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bx\\b|\\bwith\\b)\\s*"))
        .map(::normalize)
        .filter(String::isNotBlank)

    internal fun normalize(value: String): String = value.lowercase()
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private data class ScoredTrack(val track: AuraTrack, val score: Float)
}
