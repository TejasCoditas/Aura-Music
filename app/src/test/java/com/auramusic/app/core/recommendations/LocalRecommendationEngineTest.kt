package com.auramusic.app.core.recommendations

import com.auramusic.app.domain.model.AuraTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalRecommendationEngineTest {

    private fun track(
        videoId: String,
        title: String = "Track $videoId",
        artist: String = "Artist $videoId",
        album: String = "Album $videoId",
        genre: String = "Pop"
    ) = AuraTrack(
        id = "yt_$videoId",
        videoId = videoId,
        title = title,
        artist = artist,
        album = album,
        genre = genre
    )

    @Test
    fun rankTracks_emptyCandidatesReturnsEmptyList() {
        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = emptyList(),
            favorites = listOf(track("fav1")),
            recentlyPlayed = listOf(track("rec1")),
            interactionScores = mapOf("fav1" to 5f)
        )
        assertTrue(ranked.isEmpty())
    }

    @Test
    fun rankTracks_boostsFavoritesAndMatchingTaste() {
        val fav = track("fav", title = "Favorite Song", artist = "Daft Punk", album = "Discovery", genre = "Electronic")
        val sameArtist = track("sameArtist", title = "Another Track", artist = "Daft Punk", album = "Homework", genre = "Electronic")
        val unrelated = track("other", title = "Random Song", artist = "Unrelated Artist", album = "Other", genre = "Classical")

        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = listOf(unrelated, sameArtist, fav),
            favorites = listOf(fav),
            recentlyPlayed = emptyList(),
            interactionScores = emptyMap()
        )

        assertEquals(listOf("fav", "sameArtist", "other"), ranked.map { it.videoId })
    }

    @Test
    fun rankTracks_boostsCompletedPlaysAndPenalizesSkips() {
        val completed = track("completed", artist = "Artist A", genre = "Indie")
        val neutral = track("neutral", artist = "Artist B", genre = "Rock")
        val skipped = track("skipped", artist = "Artist C", genre = "Jazz")

        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = listOf(skipped, neutral, completed),
            favorites = emptyList(),
            recentlyPlayed = emptyList(),
            interactionScores = mapOf(
                "completed" to 6.5f,
                "skipped" to -6.5f
            )
        )

        assertEquals(listOf("completed", "neutral", "skipped"), ranked.map { it.videoId })
    }

    @Test
    fun rankTracks_penalizesTopFiveRecentlyPlayedRelativeToUnplayedSameTasteTrack() {
        val recent = track("recent1", title = "Old Favorite", artist = "Shared Artist", album = "Shared Album", genre = "Synthpop")
        val freshSameTaste = track("fresh1", title = "Fresh Track", artist = "Shared Artist", album = "Shared Album", genre = "Synthpop")

        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = listOf(recent, freshSameTaste),
            favorites = emptyList(),
            recentlyPlayed = listOf(recent),
            interactionScores = emptyMap()
        )

        assertEquals(listOf("fresh1", "recent1"), ranked.map { it.videoId })
    }

    @Test
    fun rankTracks_enforcesLeadArtistDiversityCapOfTwoWhenOtherCandidatesExist() {
        val fav = track("a1", title = "Hit One", artist = "Dominant Artist", genre = "Pop")
        val a2 = track("a2", title = "Hit Two", artist = "Dominant Artist", genre = "Pop")
        val a3 = track("a3", title = "Hit Three", artist = "Dominant Artist feat. Guest", genre = "Pop")
        val a4 = track("a4", title = "Hit Four", artist = "Dominant Artist", genre = "Pop")
        val b1 = track("b1", title = "Song B", artist = "Artist B", genre = "Rock")
        val c1 = track("c1", title = "Song C", artist = "Artist C", genre = "Jazz")
        val d1 = track("d1", title = "Song D", artist = "Artist D", genre = "Electronic")

        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = listOf(fav, a2, a3, a4, b1, c1, d1),
            favorites = listOf(fav),
            recentlyPlayed = emptyList(),
            interactionScores = mapOf("a2" to 5f, "a3" to 4f, "a4" to 3f),
            limit = 5
        )

        assertEquals(5, ranked.size)
        val dominantCount = ranked.count { it.artist.startsWith("Dominant Artist") }
        assertEquals(2, dominantCount)
        assertTrue(ranked.any { it.videoId == "b1" })
        assertTrue(ranked.any { it.videoId == "c1" })
        assertTrue(ranked.any { it.videoId == "d1" })
    }

    @Test
    fun rankTracks_fallsBackToFillLimitWhenFewerDiverseArtistsExist() {
        val candidates = listOf(
            track("1", title = "One", artist = "Solo Artist"),
            track("2", title = "Two", artist = "Solo Artist"),
            track("3", title = "Three", artist = "Solo Artist"),
            track("4", title = "Four", artist = "Solo Artist")
        )

        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = candidates,
            favorites = emptyList(),
            recentlyPlayed = emptyList(),
            interactionScores = emptyMap(),
            limit = 4
        )

        assertEquals(4, ranked.size)
        assertEquals(listOf("1", "2", "3", "4"), ranked.map { it.videoId })
    }

    @Test
    fun rankTracks_deduplicatesNormalizedSongs() {
        val clean = track("v1", title = "Midnight City", artist = "M83")
        val officialVideo = track("v2", title = "Midnight City (Official Music Video)", artist = "M83")
        val lyrics = track("v3", title = "Midnight City [Lyrics]", artist = "M83")
        val featuring = track("v4", title = "Midnight City (feat. Guest)", artist = "M83 & Someone")
        val otherSong = track("v5", title = "Wait", artist = "M83")

        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = listOf(clean, officialVideo, lyrics, featuring, otherSong),
            favorites = emptyList(),
            recentlyPlayed = emptyList(),
            interactionScores = emptyMap(),
            limit = 10
        )

        assertEquals(2, ranked.size)
        assertEquals("v1", ranked[0].videoId)
        assertEquals("v5", ranked[1].videoId)
    }

    @Test
    fun rankTracks_favorOfficialVideosPrefersOfficialOverCoverAndNightcore() {
        val cover = track("cov", title = "Starlight (Cover)", artist = "Band")
        val nightcore = track("nc", title = "Starlight (Nightcore)", artist = "DJ")
        val official = track("off", title = "Starlight (Official Music Video)", artist = "Original")

        val ranked = LocalRecommendationEngine.rankTracks(
            candidates = listOf(cover, nightcore, official),
            favorites = emptyList(),
            recentlyPlayed = emptyList(),
            interactionScores = emptyMap(),
            favorOfficialVideos = true
        )

        assertEquals("off", ranked.first().videoId)
    }

    @Test
    fun songIdentityKey_normalizesCommonDecorationsAndFallsBackWhenBlank() {
        val t1 = track("id1", title = "Blinding Lights", artist = "The Weeknd")
        val t2 = track("id2", title = "Blinding Lights (Official Audio) [4K]", artist = "The Weeknd feat. Rosalía")
        assertEquals(
            LocalRecommendationEngine.songIdentityKey(t1),
            LocalRecommendationEngine.songIdentityKey(t2)
        )

        val fallback = AuraTrack(id = "local_9", videoId = "vid_9", title = "!!!", artist = "")
        assertEquals("vid_9", LocalRecommendationEngine.songIdentityKey(fallback))

        val idFallback = AuraTrack(id = "local_10", videoId = "", title = "", artist = "")
        assertEquals("local_10", LocalRecommendationEngine.songIdentityKey(idFallback))
    }

    @Test
    fun categoryMatches_matchesBySplitArtistsOrNormalizedGenre() {
        val seed = listOf(
            track("s1", artist = "Taylor Swift feat. Bon Iver", genre = "Indie Folk")
        )
        val (artists, genres) = LocalRecommendationEngine.buildCategoryFilterContext(seed)

        assertTrue(
            LocalRecommendationEngine.categoryMatches(
                track("m1", artist = "Bon Iver", genre = "Alternative"),
                artists,
                genres
            )
        )
        assertTrue(
            LocalRecommendationEngine.categoryMatches(
                track("m2", artist = "Fleet Foxes", genre = "Indie-Folk"),
                seed
            )
        )
        assertFalse(
            LocalRecommendationEngine.categoryMatches(
                track("m3", artist = "Metallica", genre = "Heavy Metal"),
                seed
            )
        )
        assertFalse(LocalRecommendationEngine.categoryMatches(track("m4"), emptyList()))
    }

    // ---- History-aware ranking (TasteProfile) ----

    private val now = 1_800_000_000_000L
    private val dayMs = 86_400_000L

    private fun event(
        artist: String,
        videoId: String = "v_$artist",
        genre: String = "Rock",
        ageDays: Double = 0.0,
        hour: Int = 12,
        playedMs: Long = 210_000L,
        completed: Boolean = true
    ) = ListeningEvent(
        videoId = videoId,
        artist = artist,
        genre = genre,
        album = "",
        timestampMs = now - (ageDays * dayMs).toLong(),
        hourOfDay = hour,
        durationPlayedMs = playedMs,
        durationSeconds = 210,
        completed = completed
    )

    private fun rank(
        candidates: List<AuraTrack>,
        events: List<ListeningEvent>,
        limit: Int = 10,
        hour: Int = 12
    ) = LocalRecommendationEngine.rankTracks(
        candidates = candidates,
        favorites = emptyList(),
        recentlyPlayed = emptyList(),
        interactionScores = emptyMap(),
        limit = limit,
        profile = TasteProfile.build(events, now),
        hourOfDay = hour
    ).map { it.videoId }

    @Test
    fun tasteProfile_emptyHistoryLeavesRankingUnchanged() {
        val candidates = listOf(track("a", artist = "A"), track("b", artist = "B"))
        val plain = LocalRecommendationEngine.rankTracks(candidates, emptyList(), emptyList(), emptyMap())
        val withEmpty = LocalRecommendationEngine.rankTracks(
            candidates, emptyList(), emptyList(), emptyMap(), profile = TasteProfile.EMPTY
        )
        assertTrue(TasteProfile.EMPTY.isEmpty)
        assertEquals(plain.map { it.videoId }, withEmpty.map { it.videoId })
    }

    @Test
    fun tasteProfile_recentListeningOutweighsOldListening() {
        val oldFavorite = track("old", artist = "Old Artist")
        val newFavorite = track("new", artist = "New Artist")
        val events = List(10) { event("Old Artist", ageDays = 150.0) } +
            List(10) { event("New Artist", ageDays = 1.0) }

        assertEquals(listOf("new", "old"), rank(listOf(oldFavorite, newFavorite), events))
    }

    @Test
    fun tasteProfile_earlySkipsPushArtistDown() {
        val skipped = track("s", artist = "Skipped Artist")
        val neutral = track("n", artist = "Neutral Artist")
        val events = List(8) { event("Skipped Artist", playedMs = 8_000L, completed = false) }

        assertEquals(listOf("n", "s"), rank(listOf(skipped, neutral), events))
    }

    @Test
    fun tasteProfile_fullListensBeatPartialListens() {
        val full = track("full", artist = "Full Artist")
        val partial = track("part", artist = "Partial Artist")
        val events = List(10) { event("Full Artist") } +
            List(10) { event("Partial Artist", playedMs = 70_000L, completed = false) }

        assertEquals(listOf("full", "part"), rank(listOf(partial, full), events))
    }

    @Test
    fun tasteProfile_timeOfDayFavorsWhatYouPlayAtThatHour() {
        val morning = track("m", artist = "Morning Artist")
        val night = track("n", artist = "Night Artist")
        val events = List(10) { event("Morning Artist", hour = 8) } +
            List(10) { event("Night Artist", hour = 23) }

        assertEquals("m", rank(listOf(night, morning), events, hour = 8).first())
        assertEquals("n", rank(listOf(morning, night), events, hour = 23).first())
    }

    @Test
    fun tasteProfile_penalizesSongsOnHeavyRepeat() {
        val overplayed = track("over", artist = "Same Artist")
        val fresh = track("fresh", artist = "Same Artist")
        val events = List(5) { event("Same Artist", videoId = "over", ageDays = 0.1) }

        assertEquals(listOf("fresh", "over"), rank(listOf(overplayed, fresh), events))
    }

    @Test
    fun tasteProfile_reservesSlotForNewArtistInTopGenres() {
        val known = (1..8).map { track("k$it", artist = "Known $it", genre = "Rock") }
        val newcomer = track("u1", artist = "Newcomer", genre = "Rock")
        val offGenre = track("u2", artist = "Stranger", genre = "Jazz")
        val events = (1..8).flatMap { i -> List(4) { event("Known $i") } }

        val ranked = rank(known + newcomer + offGenre, events, limit = 5)

        assertEquals(5, ranked.size)
        assertTrue("new Rock artist should get a discovery slot", "u1" in ranked)
        assertFalse("off-genre unknown artist should not", "u2" in ranked)
    }

    @Test
    fun tasteProfile_fewEventsCarryLessWeightThanManyEvents() {
        val few = TasteProfile.build(listOf(event("Solo")), now)
        val many = TasteProfile.build(List(40) { event("Solo") }, now)

        assertTrue((few.artistWeights["solo"] ?: 0f) > 0f)
        assertTrue((many.artistWeights["solo"] ?: 0f) > (few.artistWeights["solo"] ?: 0f))
    }
}
