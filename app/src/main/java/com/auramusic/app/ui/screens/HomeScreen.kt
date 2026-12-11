package com.auramusic.app.ui.screens

import android.widget.Toast
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.auramusic.app.core.media.AuraPlayerManager
import com.auramusic.app.ui.components.AuraAddToPlaylistModal
import com.auramusic.app.ui.components.AuraCreatePlaylistModal
import com.auramusic.app.ui.components.AuraTrackOptionsModal
import com.auramusic.app.ui.components.auraShimmer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auramusic.app.domain.model.YtmMoodItem
import com.auramusic.app.domain.model.YtmMoodItemType
import com.auramusic.app.domain.model.YtmMoodShelf
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.auramusic.app.core.extractor.SimpMusicExtractorEngine
import com.auramusic.app.domain.model.AuraPalette
import com.auramusic.app.ui.components.AudioPlayingIndicator
import com.auramusic.app.domain.model.AuraPlaylist
import com.auramusic.app.domain.model.AuraTrack
import com.auramusic.app.domain.model.AuraChart
import com.auramusic.app.domain.model.ChartSupportedCountries
import com.auramusic.app.ui.components.AuraChartCountryPickerModal
import com.auramusic.app.ui.components.ChartSectionSkeleton
import com.auramusic.app.domain.model.MoodCategory
import com.auramusic.app.domain.model.YtmChartSection
import com.auramusic.app.domain.model.YtmCommunityPlaylist
import com.auramusic.app.domain.model.YtmMoodBrowseParams
import com.auramusic.app.domain.model.YtmTopArtist
import com.auramusic.app.ui.theme.AuraLilacButton
import com.auramusic.app.ui.theme.AuraLilacCard
import com.auramusic.app.ui.theme.AuraLilacDarkText
import com.auramusic.app.ui.theme.AuraNeonLime
import com.auramusic.app.ui.theme.LocalAuraColors
import com.auramusic.app.ui.theme.LocalLiquidGlassEnabled
import com.auramusic.app.ui.theme.SpotifyHeroCard
import com.auramusic.app.ui.theme.barBlurStyle
import com.auramusic.app.ui.theme.hazeBlurBar
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.util.Calendar

private val EaseOutCubic = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeScreen(
    chartSections: List<YtmChartSection>,
    moodCategories: List<MoodCategory>,
    isLoading: Boolean,
    palette: AuraPalette,
    favorites: List<AuraTrack>,
    downloads: List<AuraTrack>,
    downloadingIds: Set<String>,
    downloadProgressMap: Map<String, Float> = emptyMap(),
    currentPlayingId: String? = null,
    isPlaying: Boolean = false,
    recentlyPlayed: List<AuraTrack> = emptyList(),
    homeRecommendations: List<AuraTrack> = emptyList(),
    albumRecommendations: List<AuraTrack> = emptyList(),
    likedRecommendations: List<AuraTrack> = emptyList(),
    rediscoverTracks: List<AuraTrack> = emptyList(),
    userPlaylists: List<AuraPlaylist> = emptyList(),
    topArtists: List<YtmTopArtist> = emptyList(),
    communityPlaylists: List<YtmCommunityPlaylist> = emptyList(),
    musicVideos: List<AuraTrack> = emptyList(),
    activeCategory: String = "All",
    homeCategoryBackground: String? = null,
    categoryTracks: List<AuraTrack> = emptyList(),
    categoryShelves: List<YtmMoodShelf> = emptyList(),
    isCategoryLoading: Boolean = false,
    onPlayTrack: (AuraTrack, List<AuraTrack>) -> Unit,
    onPlayMusicVideo: (AuraTrack, List<AuraTrack>) -> Unit = { track, queue -> onPlayTrack(track, queue) },
    onPlayArtist: (YtmTopArtist) -> Unit = {},
    onOpenArtist: (YtmTopArtist) -> Unit = {},
    onPlayCommunityPlaylist: (YtmCommunityPlaylist) -> Unit = {},
    onOpenPlaylist: (YtmCommunityPlaylist) -> Unit = {},
    onOpenAlbum: (AuraTrack) -> Unit = {},
    onOpenUserPlaylist: (AuraPlaylist) -> Unit = {},
    onSelectCategory: (String) -> Unit = {},
    onPlayMood: (MoodCategory) -> Unit,
    onToggleFavorite: (AuraTrack) -> Unit,
    onDownloadTrack: (AuraTrack) -> Unit,
    onRefresh: () -> Unit,
    onOpenArtistByName: (String, String) -> Unit = { _, _ -> },
    onAddTrackToPlaylist: (String, AuraTrack) -> Unit = { _, _ -> },
    onCreatePlaylist: (String, String, String) -> Unit = { _, _, _ -> },
    chartData: AuraChart? = null,
    selectedChartCountry: String = "US",
    isChartLoading: Boolean = false,
    onSelectChartCountry: (String) -> Unit = {}
) {
    val auraColors = LocalAuraColors.current
    val context = LocalContext.current
    var selectedTrackForOptions by remember { mutableStateOf<AuraTrack?>(null) }
    var trackForAddToPlaylist by remember { mutableStateOf<AuraTrack?>(null) }
    var showCreatePlaylistModal by remember { mutableStateOf(false) }
    var showCountryPickerModal by remember { mutableStateOf(false) }
    var isPullRefreshing by remember { mutableStateOf(false) }
    val isAnyLoading = isLoading || isCategoryLoading
    LaunchedEffect(isAnyLoading) {
        if (!isAnyLoading) isPullRefreshing = false
    }

    val liveTopTracks = remember(chartSections) {
        chartSections.firstOrNull()?.tracks?.ifEmpty { SimpMusicExtractorEngine.DEFAULT_SEED_TRACKS }
            ?: SimpMusicExtractorEngine.DEFAULT_SEED_TRACKS
    }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 0..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val heroTrack = liveTopTracks.firstOrNull()
    val playlistTracks = liveTopTracks
    val personalizedHomeTracks = homeRecommendations.ifEmpty { playlistTracks }
    val shelfTrackIds = remember(categoryShelves) {
        categoryShelves.flatMap { shelf ->
            shelf.items.map { item ->
                item.track?.videoId ?: item.id.removePrefix("track_").removePrefix("yt_")
            }
        }.toSet()
    }
    val quickPickTracks = remember(activeCategory, categoryTracks, personalizedHomeTracks) {
        val source = if (activeCategory != "All") categoryTracks else personalizedHomeTracks
        val seen = mutableSetOf<String>()
        source.filter { track ->
            val key = com.auramusic.app.core.recommendations.LocalRecommendationEngine.songIdentityKey(track)
            seen.add(key)
        }.take(20)
    }
    val displayedTracks = remember(activeCategory, categoryTracks, shelfTrackIds, personalizedHomeTracks) {
        val base = if (activeCategory != "All") {
            categoryTracks.filterNot { shelfTrackIds.contains(it.videoId) }.ifEmpty { categoryTracks }
        } else personalizedHomeTracks
        val seen = mutableSetOf<String>()
        base.filter { track ->
            val key = com.auramusic.app.core.recommendations.LocalRecommendationEngine.songIdentityKey(track)
            seen.add(key)
        }
    }
    val visibleTopArtists = topArtists
    val visibleRecentlyPlayed = remember(recentlyPlayed) {
        val seen = mutableSetOf<String>()
        recentlyPlayed.filter { track ->
            val key = com.auramusic.app.core.recommendations.LocalRecommendationEngine.songIdentityKey(track)
            seen.add(key)
        }
    }
    val visibleUserPlaylists = userPlaylists
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val pageWidth = (screenWidth - 56.dp).coerceAtLeast(280.dp)
    var visibleTrackCount by remember(displayedTracks) { androidx.compose.runtime.mutableIntStateOf(20) }

    // Pulse animation for the LOSSLESS indicator dot
    val infiniteTransition = rememberInfiniteTransition(label = "losslessPulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    val listState = rememberLazyListState()
    val moodRowState = rememberLazyListState()
    val liquidGlassEnabled = LocalLiquidGlassEnabled.current
    val homeHazeState = rememberHazeState()

    LaunchedEffect(activeCategory) {
        val preloadUrl = YtmMoodBrowseParams.DEFAULT_BACKGROUNDS[activeCategory]
        if (preloadUrl != null) {
            coil.Coil.imageLoader(context).enqueue(
                ImageRequest.Builder(context).data(preloadUrl).build()
            )
        }
        val index = YtmMoodBrowseParams.ALL_MOODS.indexOf(activeCategory)
        if (index >= 0) {
            moodRowState.animateScrollToItem(index)
        } else if (activeCategory == "All") {
            moodRowState.animateScrollToItem(0)
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.animateScrollToItem(0)
            }
        }
    }

    // Keep background dark (null) while skeleton UI is rendering; reveal mood background simultaneously with ready content
    val moodBgUrl = if (activeCategory != "All" && !isCategoryLoading) {
        YtmMoodBrowseParams.DEFAULT_BACKGROUNDS[activeCategory] ?: homeCategoryBackground
    } else null
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val greetingHeightDp = 36.dp
    val greetingSpacingDp = 8.dp
    val moodPillsHeightDp = 42.dp
    val headerBottomPaddingDp = 10.dp

    val collapseRangeDp = greetingHeightDp + greetingSpacingDp // 44.dp
    val uncollapsedHeaderHeight = statusBarTop + greetingHeightDp + greetingSpacingDp + moodPillsHeightDp + headerBottomPaddingDp
    val collapsedHeaderHeight = statusBarTop + moodPillsHeightDp + headerBottomPaddingDp

    val uncollapsedHeaderHeightPx = with(LocalDensity.current) { uncollapsedHeaderHeight.toPx() }
    val collapseRangePx = with(LocalDensity.current) { collapseRangeDp.toPx() }
    val darkenDistancePx = with(LocalDensity.current) { (collapseRangeDp * 1.4f).toPx() }

    val scrollOffsetPx by remember {
        derivedStateOf {
            val firstIndex = listState.firstVisibleItemIndex
            val firstOffset = listState.firstVisibleItemScrollOffset
            if (firstIndex == 0) {
                firstOffset.toFloat()
            } else {
                uncollapsedHeaderHeightPx + (firstIndex * 350f) + firstOffset.toFloat()
            }
        }
    }
    val collapseProgress by remember {
        derivedStateOf {
            (scrollOffsetPx / collapseRangePx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
    }
    // Keep sticky header 100% transparent while greeting is scrolling up so it never overlays or cuts the greeting text
    val darkFraction by remember {
        derivedStateOf {
            ((scrollOffsetPx - collapseRangePx * 0.70f) / darkenDistancePx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
    }
    val currentHeaderHeight = uncollapsedHeaderHeight - (collapseRangeDp * collapseProgress)

    PullToRefreshBox(
        isRefreshing = isPullRefreshing,
        onRefresh = {
            isPullRefreshing = true
            onRefresh()
        },
        modifier = Modifier
            .fillMaxSize()
            .background(auraColors.background)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Root YouTube Music Mood Category Background Backdrop Image (extends under Android status bar)
            Crossfade(
                targetState = moodBgUrl,
                animationSpec = tween(durationMillis = 380, easing = EaseOutCubic),
                label = "rootMoodBgCrossfade"
            ) { targetUrl ->
                if (targetUrl != null) {
                    val moodAtmosphereFilter = remember {
                        ColorFilter.colorMatrix(
                            ColorMatrix().apply {
                                // Subtle night/sunset exposure curve in Dark Mode so no mood background is ever bright
                                setToScale(0.62f, 0.60f, 0.68f, 1f)
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(580.dp)
                            .graphicsLayer {
                                translationY = -scrollOffsetPx
                            }
                    ) {
                        val moodImageRequest = remember(targetUrl) {
                            ImageRequest.Builder(context)
                                .data(targetUrl)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = moodImageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            colorFilter = if (auraColors.isDark) moodAtmosphereFilter else null,
                            modifier = Modifier.fillMaxSize()
                        )
                        // 2. Vertical Gradient scrim blending cleanly into auraColors.background
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (auraColors.isDark) {
                                        Brush.verticalGradient(
                                            0.00f to Color.Transparent,
                                            0.56f to Color.Transparent,
                                            0.72f to auraColors.background.copy(alpha = 0.48f),
                                            0.88f to auraColors.background.copy(alpha = 0.88f),
                                            0.97f to auraColors.background,
                                            1.00f to auraColors.background
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            0.00f to auraColors.background.copy(alpha = 0.56f),
                                            0.48f to auraColors.background.copy(alpha = 0.78f),
                                            0.82f to auraColors.background.copy(alpha = 0.96f),
                                            1.00f to auraColors.background
                                        )
                                    }
                                )
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (liquidGlassEnabled) Modifier.hazeSource(homeHazeState) else Modifier),
                contentPadding = PaddingValues(bottom = 140.dp)
            ) {
                // Top spacer matching the uncollapsed header height
                item(key = "home_sticky_header_spacer") {
                    Spacer(modifier = Modifier.height(uncollapsedHeaderHeight))
                }

                if (activeCategory == "All") {
                // Quick picks: four compact rows per horizontal page, matching YouTube Music's shelf.
                if (quickPickTracks.isNotEmpty() || (activeCategory != "All" && isCategoryLoading)) {
                    item(key = "quick_picks_shelf") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 26.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AnimatedContent(
                                    targetState = if (activeCategory == "All") "Quick picks" else "$activeCategory picks",
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(260, easing = EaseOutCubic)) togetherWith
                                        fadeOut(animationSpec = tween(180, easing = EaseOutCubic))
                                    },
                                    label = "quickPicksTitle"
                                ) { titleText ->
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = auraColors.textPrimary
                                    )
                                }
                                HomePlayAllButton {
                                    quickPickTracks.firstOrNull()?.let { onPlayTrack(it, quickPickTracks) }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Crossfade(
                                targetState = Triple(isCategoryLoading, activeCategory, quickPickTracks),
                                animationSpec = tween(durationMillis = 320, easing = EaseOutCubic),
                                label = "quickPicksContentTransition"
                            ) { (loading, _, tracksForState) ->
                                if (loading && tracksForState.isEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        repeat(4) { com.auramusic.app.ui.components.TrackItemSkeleton() }
                                    }
                                } else {
                                val quickPickPages = remember(tracksForState) { tracksForState.chunked(4) }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(quickPickPages, key = { page -> page.firstOrNull()?.videoId ?: page.hashCode() }) { page ->
                                        Column(
                                            modifier = Modifier.width(pageWidth),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            page.forEach { track ->
                                                val isCurrent = currentPlayingId == track.videoId
                                                val isTrackPlaying = isCurrent && isPlaying
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(68.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(60.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(auraColors.surfaceCard)
                                                            .clickable { onPlayTrack(track, quickPickTracks) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        AsyncImage(
                                                            model = track.highResArtworkUrl,
                                                            contentDescription = track.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        if (isTrackPlaying) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(Color.Black.copy(alpha = 0.55f)),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                AudioPlayingIndicator(
                                                                    modifier = Modifier.fillMaxSize(0.70f),
                                                                    color = AuraNeonLime
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .padding(start = 14.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .clickable { onPlayTrack(track, quickPickTracks) }
                                                            .padding(vertical = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = track.title,
                                                            color = if (isCurrent) auraColors.accent else auraColors.textPrimary,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        val albumLabel = track.album.takeIf {
                                                            it.isNotBlank() && !it.equals("YouTube Music", ignoreCase = true)
                                                        }
                                                        Text(
                                                            text = if (albumLabel != null) "${track.artist}  •  $albumLabel" else track.artist,
                                                            color = auraColors.textSecondary,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { selectedTrackForOptions = track },
                                                        modifier = Modifier.size(42.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.MoreVert,
                                                            contentDescription = "Options for ${track.title}",
                                                            tint = auraColors.textSecondary,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // Wide 16:9 video cards in a horizontal shelf, with a partial next card as a swipe cue.
        if (musicVideos.isNotEmpty() || isLoading || isCategoryLoading) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 26.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedContent(
                            targetState = if (activeCategory == "All") "Music videos for you" else "$activeCategory videos",
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220, easing = EaseOutCubic)) togetherWith
                                fadeOut(animationSpec = tween(160, easing = EaseOutCubic))
                            },
                            label = "musicVideosTitle"
                        ) { titleText ->
                            Text(
                                text = titleText,
                                color = auraColors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 23.sp
                            )
                        }
                        if (musicVideos.isNotEmpty()) {
                            HomePlayAllButton {
                                onPlayMusicVideo(musicVideos.first(), musicVideos)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Crossfade(
                        targetState = Triple(isCategoryLoading, activeCategory, musicVideos),
                        animationSpec = tween(durationMillis = 320, easing = EaseOutCubic),
                        label = "videosCategoryTransition"
                    ) { (loading, _, videosForState) ->
                        if (loading && videosForState.isEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(2) {
                                    Box(
                                        Modifier
                                            .width(pageWidth)
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .auraShimmer()
                                    )
                                }
                            }
                        } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(videosForState, key = { "home_video_${it.videoId}" }) { video ->
                                Box(
                                    modifier = Modifier
                                        .width(pageWidth)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(auraColors.surfaceCard)
                                        .clickable { onPlayMusicVideo(video, videosForState) }
                                ) {
                                    AsyncImage(
                                        model = video.highResArtworkUrl,
                                        contentDescription = "Play ${video.title}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(76.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                                )
                                            )
                                    )
                                    Text(
                                        text = video.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 14.dp, end = 54.dp, bottom = 11.dp)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.54f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                            .size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play ${video.title}",
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (likedRecommendations.isNotEmpty()) {
            item(key = "liked_recommendations_shelf") {
                Box(modifier = Modifier.animateItem(fadeInSpec = tween(300, easing = EaseOutCubic), fadeOutSpec = tween(200, easing = EaseOutCubic), placementSpec = tween(300, easing = EaseOutCubic))) {
                    HomeRecommendationShelf(
                        title = if (activeCategory == "All") "Liked songs for you" else "$activeCategory from your likes",
                        tracks = likedRecommendations,
                        currentPlayingId = currentPlayingId,
                        isPlaying = isPlaying,
                        onPlayTrack = onPlayTrack,
                        keyPrefix = "liked_pick"
                    )
                }
            }
        }


        if (activeCategory == "All" && rediscoverTracks.isNotEmpty()) {
            item(key = "rediscover_shelf") {
                Box(modifier = Modifier.animateItem(fadeInSpec = tween(300, easing = EaseOutCubic), fadeOutSpec = tween(200, easing = EaseOutCubic), placementSpec = tween(300, easing = EaseOutCubic))) {
                    HomeRecommendationShelf(
                        title = "Rediscover",
                        tracks = rediscoverTracks,
                        currentPlayingId = currentPlayingId,
                        isPlaying = isPlaying,
                        onPlayTrack = onPlayTrack,
                        keyPrefix = "rediscover"
                    )
                }
            }
        }

        // 4b. Recently Played Carousel (Real dynamically tracked history)
        if (visibleRecentlyPlayed.isNotEmpty()) {
            item(key = "recently_played_shelf") {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp).animateItem(fadeInSpec = tween(300, easing = EaseOutCubic), fadeOutSpec = tween(200, easing = EaseOutCubic), placementSpec = tween(300, easing = EaseOutCubic))) {
                    Text(
                        text = "Recently Played",
                        style = MaterialTheme.typography.headlineMedium,
                        color = auraColors.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(visibleRecentlyPlayed.take(15), key = { "recent_${it.videoId.ifBlank { it.id }}_${com.auramusic.app.core.recommendations.LocalRecommendationEngine.songIdentityKey(it)}" }) { track ->
                            val isTrackCurrent = currentPlayingId == track.videoId
                            Column(
                                modifier = Modifier
                                    .width(125.dp)
                                    .clickable { onPlayTrack(track, visibleRecentlyPlayed) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(125.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(auraColors.surfaceCard)
                                ) {
                                    AsyncImage(
                                        model = track.highResArtworkUrl,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isTrackCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isPlaying) {
                                                AudioPlayingIndicator(
                                                    modifier = Modifier.fillMaxSize(0.60f),
                                                    color = AuraNeonLime
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = track.title,
                                    color = if (isTrackCurrent) auraColors.accent else auraColors.textPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = track.artist,
                                    color = auraColors.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4c. Your Playlists Carousel (User & Imported Spotify Playlists)
        if (visibleUserPlaylists.isNotEmpty()) {
            item(key = "user_playlists_shelf") {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp).animateItem(fadeInSpec = tween(300, easing = EaseOutCubic), fadeOutSpec = tween(200, easing = EaseOutCubic), placementSpec = tween(300, easing = EaseOutCubic))) {
                    Text(
                        text = "Your Playlists",
                        style = MaterialTheme.typography.headlineMedium,
                        color = auraColors.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (visibleUserPlaylists.size >= 4) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleUserPlaylists.chunked(2).forEach { rowPlaylists ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowPlaylists.forEach { pl ->
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(68.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(auraColors.surfaceCard)
                                                .clickable { onOpenUserPlaylist(pl) }
                                                .padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            com.auramusic.app.ui.components.AuraPlaylistCover(
                                                coverUrl = pl.coverUrl,
                                                tracks = pl.tracks,
                                                modifier = Modifier.size(68.dp),
                                                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(start = 9.dp)
                                            ) {
                                                Text(
                                                    text = pl.name,
                                                    color = auraColors.textPrimary,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${pl.tracks.size} songs",
                                                    color = auraColors.textSecondary,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (rowPlaylists.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(visibleUserPlaylists, key = { "pl_${it.id}" }) { pl ->
                                Column(
                                    modifier = Modifier
                                        .width(125.dp)
                                        .clickable { onOpenUserPlaylist(pl) }
                                ) {
                                    com.auramusic.app.ui.components.AuraPlaylistCover(
                                        coverUrl = pl.coverUrl,
                                        tracks = pl.tracks,
                                        modifier = Modifier.size(125.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = pl.name,
                                        color = auraColors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${pl.tracks.size} songs",
                                        color = auraColors.textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (albumRecommendations.isNotEmpty() || (activeCategory != "All" && isCategoryLoading)) {
            item(key = "albums_shelf") {
                Box(modifier = Modifier.animateItem(fadeInSpec = tween(300, easing = EaseOutCubic), fadeOutSpec = tween(200, easing = EaseOutCubic), placementSpec = tween(300, easing = EaseOutCubic))) {
                    Crossfade(
                        targetState = Triple(isCategoryLoading, activeCategory, albumRecommendations),
                        animationSpec = tween(durationMillis = 320, easing = EaseOutCubic),
                        label = "albumsCategoryTransition"
                    ) { (loading, cat, albumsForState) ->
                        if (albumsForState.isEmpty() && loading) {
                            Column(Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
                                Text(
                                    text = "$cat albums",
                                    color = auraColors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 21.sp,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                                Spacer(Modifier.height(14.dp))
                                com.auramusic.app.ui.components.AlbumCarouselSkeleton()
                            }
                        } else {
                            HomeRecommendationShelf(
                                title = if (cat == "All") "Albums for you" else "$cat albums",
                                tracks = albumsForState,
                                currentPlayingId = currentPlayingId,
                                isPlaying = isPlaying,
                                onPlayTrack = onPlayTrack,
                                onOpenAlbum = onOpenAlbum,
                                titleForTrack = { track ->
                                    track.title.takeIf { it.isNotBlank() && !it.equals("YouTube Music", true) }
                                        ?: track.album
                                },
                                keyPrefix = "album_pick"
                            )
                        }
                    }
                }
            }
        }

        // 5. Section: Category Filter Tracks (shown when a category pill like Workout or Relax is active)
        if (activeCategory != "All" && (!isCategoryLoading && displayedTracks.isNotEmpty())) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$activeCategory Tracks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = auraColors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            val currentBatch = displayedTracks.take(visibleTrackCount)
            items(currentBatch, key = { it.videoId }) { track ->
                val isFav = favorites.any { it.videoId == track.videoId }
                val isDown = downloads.any { it.videoId == track.videoId && it.isDownloaded }
                val isDownloading = downloadingIds.contains(track.videoId)
                val isCurrent = currentPlayingId == track.videoId

                SpotifyTrackRowItem(
                    track = track,
                    isCurrent = isCurrent,
                    isFavorite = isFav,
                    isDownloaded = isDown,
                    isDownloading = isDownloading,
                    downloadProgress = downloadProgressMap[track.videoId],
                    isPlaying = isPlaying,
                    onClick = { onPlayTrack(track, displayedTracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onDownload = { onDownloadTrack(track) },
                    onOptionsClick = { selectedTrackForOptions = track }
                )
            }

            // Pagination "See More" Button
            if (visibleTrackCount < displayedTracks.size) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = auraColors.pillInactiveBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .clickable {
                                    visibleTrackCount = (visibleTrackCount + 20).coerceAtMost(displayedTracks.size)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "See More",
                                    tint = auraColors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "See More (${displayedTracks.size - visibleTrackCount} more tracks)",
                                    color = auraColors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Bottom Chart Section (YouTube Music Charts with Country Selector, Video charts, Genres, Top artists, and Podcasts)
        if (activeCategory == "All") {
            item(key = "home_charts_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, bottom = 28.dp)
                ) {
                    // Header: Subtitle + Title + Country Dropdown Button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = "WHAT IS BEST CHOICE TODAY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = auraColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Chart",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp
                            ),
                            color = auraColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Country Dropdown Pill Button
                        val countryName = remember(selectedChartCountry) {
                            ChartSupportedCountries.getCountryName(selectedChartCountry)
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = auraColors.pillInactiveBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { showCountryPickerModal = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = countryName,
                                    color = auraColors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = "Select country",
                                    tint = auraColors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Crossfade(
                        targetState = isChartLoading,
                        animationSpec = tween(durationMillis = 250, easing = EaseOutCubic),
                        label = "chartLoadingCrossfade"
                    ) { loading ->
                        if (loading) {
                            ChartSectionSkeleton()
                        } else if (chartData != null) {
                            val chart = chartData
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // 1. Video charts, Genres, etc. (Playlists)
                                chart.playlists.forEach { section ->
                                    Text(
                                        text = section.title,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        ),
                                        color = auraColors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.padding(bottom = 14.dp)
                                    ) {
                                        items(section.items, key = { "${section.title}_${it.id}" }) { playlist ->
                                            Column(
                                                modifier = Modifier
                                                    .width(155.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onOpenPlaylist(playlist) }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(155.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(auraColors.surfaceCard)
                                                ) {
                                                    AsyncImage(
                                                        model = playlist.highResArtworkUrl,
                                                        contentDescription = playlist.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = playlist.title,
                                                    color = auraColors.textPrimary,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = playlist.author.ifBlank { "Chart • YouTube Charts" },
                                                    color = auraColors.textSecondary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                // 2. Top Artists (Ranked 1, 2, 3...)
                                if (chart.topArtists.isNotEmpty()) {
                                    Text(
                                        text = "Top artists",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        ),
                                        color = auraColors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                    )
                                    val configuration = LocalConfiguration.current
                                    val columnWidth = remember(configuration.screenWidthDp) {
                                        (configuration.screenWidthDp - 40).coerceAtMost(320).dp
                                    }
                                    LazyHorizontalGrid(
                                        rows = GridCells.Fixed(3),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(234.dp)
                                            .padding(bottom = 14.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(chart.topArtists, key = { "chart_artist_${it.id}_${it.rank}" }) { artist ->
                                            Row(
                                                modifier = Modifier
                                                    .width(columnWidth)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        onOpenArtist(
                                                            YtmTopArtist(
                                                                id = artist.id,
                                                                name = artist.name,
                                                                subscribers = artist.subscribers,
                                                                avatarUrl = artist.avatarUrl
                                                            )
                                                        )
                                                    }
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = artist.rank,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 22.sp
                                                    ),
                                                    color = auraColors.textPrimary,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.width(36.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                AsyncImage(
                                                    model = artist.highResAvatarUrl,
                                                    contentDescription = artist.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(56.dp)
                                                        .clip(CircleShape)
                                                        .background(auraColors.surfaceCard)
                                                )
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = artist.name,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = auraColors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = artist.subscribers,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = auraColors.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 3. Weekly top podcast shows (Ranked 1, 2, 3...)
                                chart.podcasts?.let { podcasts ->
                                    if (podcasts.shows.isNotEmpty()) {
                                        Text(
                                            text = podcasts.title,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 20.sp
                                            ),
                                            color = auraColors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                        )
                                        val configuration = LocalConfiguration.current
                                        val columnWidth = remember(configuration.screenWidthDp) {
                                            (configuration.screenWidthDp - 40).coerceAtMost(320).dp
                                        }
                                        LazyHorizontalGrid(
                                            rows = GridCells.Fixed(3),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(234.dp)
                                                .padding(bottom = 14.dp),
                                            contentPadding = PaddingValues(horizontal = 20.dp),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(podcasts.shows, key = { "chart_podcast_${it.id}_${it.rank}" }) { show ->
                                                Row(
                                                    modifier = Modifier
                                                        .width(columnWidth)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            onOpenPlaylist(
                                                                YtmCommunityPlaylist(
                                                                    id = show.id,
                                                                    title = show.name,
                                                                    author = show.subscribers,
                                                                    trackCount = "",
                                                                    artworkUrl = show.avatarUrl
                                                                )
                                                            )
                                                        }
                                                        .padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = show.rank,
                                                        style = MaterialTheme.typography.titleLarge.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 22.sp
                                                        ),
                                                        color = auraColors.textPrimary,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.width(36.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    AsyncImage(
                                                        model = show.highResAvatarUrl,
                                                        contentDescription = show.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(56.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(auraColors.surfaceCard)
                                                    )
                                                    Spacer(modifier = Modifier.width(14.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = show.name,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = auraColors.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(3.dp))
                                                        Text(
                                                            text = show.subscribers,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = auraColors.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        } else {
            // Upgraded Mood Category Dynamic Shelves (YouTube Music InnerTube Browse)
            if (isCategoryLoading && categoryShelves.isEmpty() && categoryTracks.isEmpty()) {
                item(key = "mood_loading_skeleton_quick") {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                        Box(
                            modifier = Modifier
                                .width(160.dp)
                                .height(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .auraShimmer()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        repeat(4) {
                            com.auramusic.app.ui.components.TrackItemSkeleton()
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
                item(key = "mood_loading_skeleton_shelf") {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                        Box(
                            modifier = Modifier
                                .width(180.dp)
                                .height(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .auraShimmer()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(132.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .auraShimmer()
                                )
                            }
                        }
                    }
                }
            } else {
                if (categoryShelves.isNotEmpty()) {
                    categoryShelves.forEachIndexed { index, shelf ->
                        if (shelf.items.isNotEmpty()) {
                            item(key = "mood_shelf_${index}_${shelf.title}") {
                                MoodCarouselShelf(
                                    shelf = shelf,
                                    pageWidth = pageWidth,
                                    currentPlayingId = currentPlayingId,
                                    isPlaying = isPlaying,
                                    onPlayTrack = onPlayTrack,
                                    onPlayMusicVideo = onPlayMusicVideo,
                                    onOpenPlaylist = onOpenPlaylist,
                                    onOpenAlbum = onOpenAlbum,
                                    onOptionsClick = { selectedTrackForOptions = it }
                                )
                            }
                        }
                    }
                } else if (quickPickTracks.isNotEmpty()) {
                    item(key = "mood_fallback_quick_picks") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 26.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$activeCategory picks",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = auraColors.textPrimary
                                )
                                HomePlayAllButton {
                                    quickPickTracks.firstOrNull()?.let { onPlayTrack(it, quickPickTracks) }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            val quickPickPages = remember(quickPickTracks) { quickPickTracks.chunked(4) }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(quickPickPages, key = { page -> page.firstOrNull()?.videoId ?: page.hashCode() }) { page ->
                                    Column(
                                        modifier = Modifier.width(pageWidth),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        page.forEach { track ->
                                            val isCurrent = currentPlayingId == track.videoId
                                            val isTrackPlaying = isCurrent && isPlaying
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(68.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(60.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(auraColors.surfaceCard)
                                                        .clickable { onPlayTrack(track, quickPickTracks) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    AsyncImage(
                                                        model = track.highResArtworkUrl,
                                                        contentDescription = track.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    if (isTrackPlaying) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(Color.Black.copy(alpha = 0.55f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            AudioPlayingIndicator(
                                                                modifier = Modifier.fillMaxSize(0.70f),
                                                                color = AuraNeonLime
                                                            )
                                                        }
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(start = 14.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .clickable { onPlayTrack(track, quickPickTracks) }
                                                        .padding(vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = track.title,
                                                        color = if (isCurrent) auraColors.accent else auraColors.textPrimary,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = track.artist,
                                                        color = auraColors.textSecondary,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { selectedTrackForOptions = track },
                                                    modifier = Modifier.size(42.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "Options for ${track.title}",
                                                        tint = auraColors.textSecondary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (likedRecommendations.isNotEmpty()) {
                    item(key = "mood_liked_shelf") {
                        HomeRecommendationShelf(
                            title = "From your library & likes",
                            tracks = likedRecommendations,
                            currentPlayingId = currentPlayingId,
                            isPlaying = isPlaying,
                            onPlayTrack = onPlayTrack,
                            keyPrefix = "mood_liked"
                        )
                    }
                }

                if (displayedTracks.isNotEmpty()) {
                    item(key = "mood_tracks_heading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$activeCategory Tracks",
                                style = MaterialTheme.typography.headlineMedium,
                                color = auraColors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    val currentBatch = displayedTracks.take(visibleTrackCount)
                    items(currentBatch, key = { "mood_trk_${it.videoId}" }) { track ->
                        val isFav = favorites.any { it.videoId == track.videoId }
                        val isDown = downloads.any { it.videoId == track.videoId && it.isDownloaded }
                        val isDownloading = downloadingIds.contains(track.videoId)
                        val isCurrent = currentPlayingId == track.videoId

                        SpotifyTrackRowItem(
                            track = track,
                            isCurrent = isCurrent,
                            isFavorite = isFav,
                            isDownloaded = isDown,
                            isDownloading = isDownloading,
                            downloadProgress = downloadProgressMap[track.videoId],
                            isPlaying = isPlaying,
                            onClick = { onPlayTrack(track, displayedTracks) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onDownload = { onDownloadTrack(track) },
                            onOptionsClick = { selectedTrackForOptions = track }
                        )
                    }

                    if (visibleTrackCount < displayedTracks.size) {
                        item(key = "mood_see_more_btn") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = auraColors.pillInactiveBg,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable {
                                            visibleTrackCount = (visibleTrackCount + 20).coerceAtMost(displayedTracks.size)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "See More",
                                            tint = auraColors.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "See More (${displayedTracks.size - visibleTrackCount} more tracks)",
                                            color = auraColors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 3. Unified Top Header (Pinned at Alignment.TopCenter)
        // Keeps a single persistent LazyRow instance across "All" and tapped categories for seamless transitions.
        // When no category is tapped ("All"), greeting and pills scroll away with the list and only the dark Android status bar stays sticky.
        // When a category is tapped, greeting collapses upward while mood pills stay pinned below the status bar and darken to solid black.
        val isAllCategory = activeCategory == "All"
        val headerBgAlpha by animateFloatAsState(
            targetValue = if (isAllCategory) 0f else darkFraction,
            animationSpec = tween(durationMillis = 260, easing = EaseOutCubic),
            label = "headerBgAlpha"
        )
        val effectiveHeaderHeight = if (isAllCategory) {
            (uncollapsedHeaderHeight - with(LocalDensity.current) { scrollOffsetPx.toDp() }).coerceAtLeast(0.dp)
        } else {
            currentHeaderHeight
        }

        if (effectiveHeaderHeight > 0.dp) {
            val headerChromeModifier = if (liquidGlassEnabled && !isAllCategory && darkFraction > 0.05f) {
                Modifier.hazeBlurBar(
                    state = homeHazeState,
                    style = barBlurStyle(auraColors.background, tintAlpha = (0.48f * darkFraction).coerceIn(0.08f, 0.52f))
                )
            } else {
                Modifier.background(auraColors.background.copy(alpha = headerBgAlpha))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(effectiveHeaderHeight)
                    .then(headerChromeModifier)
                    .scrollable(state = listState, orientation = Orientation.Vertical)
            ) {
                // Greeting text: full unclipped height, smoothly scrolls up into transparent status bar
                val greetingTranslationY = if (isAllCategory) -scrollOffsetPx else (-collapseProgress * collapseRangePx)
                val greetingAlpha = if (isAllCategory) {
                    (1f - (scrollOffsetPx / uncollapsedHeaderHeightPx.coerceAtLeast(1f)) * 1.4f).coerceIn(0f, 1f)
                } else {
                    (1f - collapseProgress * 1.15f).coerceIn(0f, 1f)
                }
                if (greetingAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = statusBarTop, start = 20.dp, end = 20.dp)
                            .graphicsLayer {
                                translationY = greetingTranslationY
                                alpha = greetingAlpha
                            }
                    ) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineLarge,
                            color = auraColors.textPrimary
                        )
                    }
                }

                // Mood category pills: in "All", scrolls away with the list; when tapped, pins at statusBarTop
                val pillsTopPadding = if (isAllCategory) {
                    statusBarTop + collapseRangeDp
                } else {
                    statusBarTop + (collapseRangeDp * (1f - collapseProgress))
                }
                val pillsTranslationY = if (isAllCategory) -scrollOffsetPx else 0f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = pillsTopPadding)
                        .height(moodPillsHeightDp)
                        .graphicsLayer {
                            translationY = pillsTranslationY
                        }
                ) {
                    LazyRow(
                        state = moodRowState,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(YtmMoodBrowseParams.ALL_MOODS) { filter ->
                            AuraMoodCategoryPill(
                                filter = filter,
                                isSelected = activeCategory == filter,
                                isLoading = isCategoryLoading && (activeCategory == filter),
                                hasMoodBackground = moodBgUrl != null,
                                isHeaderDark = isAllCategory || (moodBgUrl == null) || (darkFraction > 0.30f),
                                onClick = { onSelectCategory(filter) }
                            )
                        }
                    }
                }
            }
        }

        // Android status bar sticky header when no category is tapped ("All")
        if (isAllCategory) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop)
                    .then(
                        if (liquidGlassEnabled) {
                            Modifier.hazeBlurBar(
                                state = homeHazeState,
                                style = barBlurStyle(auraColors.background, tintAlpha = 0.42f)
                            )
                        } else {
                            Modifier.background(auraColors.background)
                        }
                    )
            )
        }
        }
    }

    // Track Options Modal (Play Next, Add to Queue, Liked Songs, Add to Playlist, Go to Artist)
    selectedTrackForOptions?.let { modalTrack ->
        AuraTrackOptionsModal(
            track = modalTrack,
            isFavorite = favorites.any { it.videoId == modalTrack.videoId },
            onDismiss = { selectedTrackForOptions = null },
            onPlayNext = {
                AuraPlayerManager.playNext(modalTrack)
                Toast.makeText(context, "Playing next: ${modalTrack.title}", Toast.LENGTH_SHORT).show()
                selectedTrackForOptions = null
            },
            onAddToQueue = {
                AuraPlayerManager.enqueueTrack(modalTrack)
                Toast.makeText(context, "Added to queue: ${modalTrack.title}", Toast.LENGTH_SHORT).show()
                selectedTrackForOptions = null
            },
            onToggleFavorite = {
                val wasFav = favorites.any { it.videoId == modalTrack.videoId }
                onToggleFavorite(modalTrack)
                val msg = if (wasFav) "Removed from Liked Songs" else "Added to Liked Songs"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                selectedTrackForOptions = null
            },
            onAddToPlaylist = {
                val t = modalTrack
                selectedTrackForOptions = null
                trackForAddToPlaylist = t
            },
            onGoToArtist = {
                selectedTrackForOptions = null
                onOpenArtistByName(modalTrack.artist, modalTrack.title)
            }
        )
    }

    // Modal: Add Song to Playlist
    trackForAddToPlaylist?.let { trackToAdd ->
        AuraAddToPlaylistModal(
            track = trackToAdd,
            playlists = userPlaylists,
            onDismiss = { trackForAddToPlaylist = null },
            onSelectPlaylist = { targetPl ->
                onAddTrackToPlaylist(targetPl.id, trackToAdd)
                trackForAddToPlaylist = null
                Toast.makeText(context, "Added '${trackToAdd.title}' to '${targetPl.name}'", Toast.LENGTH_SHORT).show()
            },
            onCreateNewPlaylist = {
                trackForAddToPlaylist = null
                showCreatePlaylistModal = true
            }
        )
    }

    // Modal: Create Playlist on the fly
    if (showCreatePlaylistModal) {
        AuraCreatePlaylistModal(
            onDismiss = { showCreatePlaylistModal = false },
            onCreate = { title, desc, coverUri ->
                showCreatePlaylistModal = false
                onCreatePlaylist(title, desc, coverUri)
                Toast.makeText(context, "Created playlist: $title", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Modal: Select Chart Region / Country
    if (showCountryPickerModal) {
        AuraChartCountryPickerModal(
            currentCountryCode = selectedChartCountry,
            onDismiss = { showCountryPickerModal = false },
            onSelectCountry = { code ->
                showCountryPickerModal = false
                onSelectChartCountry(code)
            }
        )
    }
}

/**
 * 2x3 Quick Access Grid Card (Matching Spotify / Aura Music design)
 */
@Composable
private fun QuickAccessCard(
    track: AuraTrack,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val auraColors = LocalAuraColors.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = auraColors.surfaceCard,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = track.highResArtworkUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
            )

            Text(
                text = track.title,
                color = auraColors.textPrimary,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )

            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(auraColors.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = auraColors.onAccent,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/**
 * Editorial Featured Release Hero Card (PARADISE)
 */
@Composable
private fun FeaturedReleaseHeroCard(
    track: AuraTrack,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit
) {
    val auraColors = LocalAuraColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SpotifyHeroCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Main Top Row: Square Artwork + Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = track.highResArtworkUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(108.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FEATURED RELEASE",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuraLilacButton
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = AuraLilacDarkText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${track.artist} • ${track.genre}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF3E3952),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // Fidelity spec: Ultra HD • 320 KBPS
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Audio Quality",
                            tint = AuraLilacButton,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ultra HD • 320 KBPS",
                            color = AuraLilacButton,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom Actions Row: Checkmark, Download, Three Dots + Play Button FAB
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                            contentDescription = "In Library",
                            tint = if (isFavorite) AuraLilacButton else Color(0xFF3E3952),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowCircleDown,
                            contentDescription = "Download for offline",
                            tint = if (isDownloaded) AuraLilacButton else Color(0xFF3E3952),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = { },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            tint = Color(0xFF3E3952),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Signature Large Play Action Button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(auraColors.accent)
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = auraColors.onAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

/**
 * Pastel Lilac "Discover weekly" Curated & Trending Hero Card (Screen 1)
 */
@Composable
private fun DiscoverWeeklyHeroCard(
    track: AuraTrack?,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AuraLilacCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(165.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .padding(start = 20.dp, top = 18.dp, bottom = 18.dp, end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Discover weekly",
                        color = AuraLilacDarkText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "The original slow instrumental best playlists.",
                        color = Color(0xFF3E3952),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AuraLilacButton)
                            .clickable(onClick = onPlay),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = AuraLilacDarkText,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(onClick = onDownload, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Download",
                            tint = AuraLilacDarkText,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(onClick = { }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More",
                            tint = AuraLilacDarkText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Right side artwork / model portrait
            AsyncImage(
                model = track?.highResArtworkUrl
                    ?: "https://images.unsplash.com/photo-1516280440614-37939bbacd81?w=400&auto=format&fit=crop&q=80",
                contentDescription = "Discover Weekly Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
            )
        }
    }
}

/**
 * Modern Encore tracklist row item with 16dp rounded artwork and circular play button (Screens 1 & 3)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpotifyTrackRowItem(
    track: AuraTrack,
    isCurrent: Boolean,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float? = null,
    isPlaying: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onOptionsClick: (() -> Unit)? = null
) {
    val auraColors = LocalAuraColors.current
    val isTrackPlaying = isCurrent && isPlaying
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { onOptionsClick?.invoke() }
            )
            .padding(horizontal = 20.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(auraColors.surfaceCard),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = track.highResArtworkUrl.ifBlank { "https://i.ytimg.com/vi/${track.videoId}/hqdefault.jpg" },
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isTrackPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    AudioPlayingIndicator(
                        modifier = Modifier.fillMaxSize(0.70f),
                        color = AuraNeonLime
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) auraColors.accent else auraColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (isDownloading) {
                val rawProgress = (downloadProgress ?: 0f).coerceIn(0f, 1f)
                val isQueued = rawProgress <= 0f
                val animatedProgress by animateFloatAsState(
                    targetValue = rawProgress,
                    animationSpec = tween(
                        durationMillis = if (isQueued) 0 else 160,
                        easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
                    ),
                    label = "trackDownloadProgress"
                )
                val pct = ((animatedProgress * 100).toInt()).coerceIn(1, 100)
                Text(
                    text = if (isQueued) "Queued" else "Downloading • $pct%",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isQueued) auraColors.textSecondary else auraColors.accent,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { if (isQueued) 0f else animatedProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = auraColors.accent,
                    trackColor = auraColors.divider
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDownloaded) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "Downloaded",
                            tint = auraColors.textSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = "By ${track.artist} • ${track.durationSeconds / 60}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = auraColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
            onClick = { onOptionsClick?.invoke() },
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options for ${track.title}",
                tint = auraColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun HomePlayAllButton(onClick: () -> Unit) {
    val auraColors = LocalAuraColors.current
    Text(
        text = "Play all",
        color = auraColors.textPrimary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 8.dp)
    )
}

fun formatDuration(seconds: Int): String {
    val mins = (seconds / 60).coerceAtLeast(0)
    val secs = (seconds % 60).coerceAtLeast(0)
    return "%d:%02d".format(mins, secs)
}

@Composable
internal fun MoodCarouselShelf(
    shelf: YtmMoodShelf,
    pageWidth: Dp,
    currentPlayingId: String?,
    isPlaying: Boolean,
    onPlayTrack: (AuraTrack, List<AuraTrack>) -> Unit,
    onPlayMusicVideo: (AuraTrack, List<AuraTrack>) -> Unit,
    onOpenPlaylist: (YtmCommunityPlaylist) -> Unit,
    onOpenAlbum: (AuraTrack) -> Unit,
    onOptionsClick: (AuraTrack) -> Unit
) {
    if (shelf.items.isEmpty()) return
    val auraColors = LocalAuraColors.current

    val shelfTracks = remember(shelf.items) {
        shelf.items.map { item ->
            item.track ?: AuraTrack(
                id = item.id,
                videoId = item.id.removePrefix("track_").removePrefix("yt_"),
                title = item.title,
                artist = item.subtitle,
                artworkUrl = item.artworkUrl
            )
        }
    }

    val isVideoShelf = shelf.items.firstOrNull()?.type == YtmMoodItemType.VIDEO
    val isPlaylistShelf = shelf.items.firstOrNull()?.type == YtmMoodItemType.PLAYLIST
    val isAlbumShelf = shelf.items.firstOrNull()?.type == YtmMoodItemType.ALBUM
    val is4Row = shelf.is4RowGrid || (shelf.items.size >= 8 && shelf.items.all { it.type == YtmMoodItemType.TRACK })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 26.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                if (!shelf.subtitle.isNullOrBlank()) {
                    Text(
                        text = shelf.subtitle.uppercase(),
                        color = auraColors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = shelf.title,
                    color = auraColors.textPrimary,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (is4Row || (!isVideoShelf && !isPlaylistShelf && !isAlbumShelf)) {
                HomePlayAllButton {
                    shelfTracks.firstOrNull()?.let { onPlayTrack(it, shelfTracks) }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (is4Row) {
            val pages = remember(shelf.items) { shelf.items.chunked(4) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pages, key = { page -> page.firstOrNull()?.id ?: page.hashCode() }) { page ->
                    Column(
                        modifier = Modifier.width(pageWidth),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        page.forEach { item ->
                            val track = item.track ?: AuraTrack(
                                id = item.id,
                                videoId = item.id.removePrefix("track_").removePrefix("yt_"),
                                title = item.title,
                                artist = item.subtitle,
                                artworkUrl = item.artworkUrl
                            )
                            val isCurrent = currentPlayingId == item.id
                            val isTrackPlaying = isCurrent && isPlaying
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(68.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(auraColors.surfaceCard)
                                        .clickable { onPlayTrack(track, shelfTracks) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = track.highResArtworkUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isTrackPlaying) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AudioPlayingIndicator(
                                                modifier = Modifier.fillMaxSize(0.70f),
                                                color = AuraNeonLime
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onPlayTrack(track, shelfTracks) }
                                        .padding(vertical = 5.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        color = if (isCurrent) auraColors.accent else auraColors.textPrimary,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        color = auraColors.textSecondary,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onOptionsClick(track) },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Options for ${item.title}",
                                        tint = auraColors.textSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (isVideoShelf) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(shelf.items, key = { "mood_vid_${it.id}" }) { item ->
                    val track = item.track ?: AuraTrack(
                        id = item.id,
                        videoId = item.id.removePrefix("yt_"),
                        title = item.title,
                        artist = item.subtitle,
                        artworkUrl = item.artworkUrl
                    )
                    val isCurrent = currentPlayingId == item.id
                    Column(
                        modifier = Modifier
                            .width(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPlayMusicVideo(track, shelfTracks) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(146.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(auraColors.surfaceCard)
                        ) {
                            AsyncImage(
                                model = track.highResArtworkUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.title,
                            color = if (isCurrent) auraColors.accent else auraColors.textPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                color = auraColors.textSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shelf.items, key = { "mood_item_${it.id}" }) { item ->
                    val isCurrent = currentPlayingId == item.id
                    Column(
                        modifier = Modifier
                            .width(132.dp)
                            .clickable {
                                when (item.type) {
                                    YtmMoodItemType.PLAYLIST -> {
                                        val playlist = item.playlist ?: YtmCommunityPlaylist(
                                            id = item.id.removePrefix("pl_").removePrefix("pod_"),
                                            title = item.title,
                                            author = item.subtitle,
                                            artworkUrl = item.artworkUrl,
                                            trackCount = ""
                                        )
                                        onOpenPlaylist(playlist)
                                    }
                                    YtmMoodItemType.ALBUM -> {
                                        val albumTrack = item.track ?: AuraTrack(
                                            id = item.id.removePrefix("album_").removePrefix("yt_album_"),
                                            videoId = item.id.removePrefix("album_").removePrefix("yt_album_"),
                                            title = item.title,
                                            artist = item.subtitle,
                                            album = item.title,
                                            artworkUrl = item.artworkUrl
                                        )
                                        onOpenAlbum(albumTrack)
                                    }
                                    YtmMoodItemType.VIDEO -> {
                                        val track = item.track ?: AuraTrack(
                                            id = item.id,
                                            videoId = item.id.removePrefix("yt_"),
                                            title = item.title,
                                            artist = item.subtitle,
                                            artworkUrl = item.artworkUrl
                                        )
                                        onPlayMusicVideo(track, shelfTracks)
                                    }
                                    else -> {
                                        if (isPlaylistShelf) {
                                            val playlist = item.playlist ?: YtmCommunityPlaylist(
                                                id = item.id.removePrefix("pl_").removePrefix("pod_"),
                                                title = item.title,
                                                author = item.subtitle,
                                                artworkUrl = item.artworkUrl,
                                                trackCount = ""
                                            )
                                            onOpenPlaylist(playlist)
                                        } else if (isAlbumShelf) {
                                            val albumTrack = item.track ?: AuraTrack(
                                                id = item.id.removePrefix("album_").removePrefix("yt_album_"),
                                                videoId = item.id.removePrefix("album_").removePrefix("yt_album_"),
                                                title = item.title,
                                                artist = item.subtitle,
                                                album = item.title,
                                                artworkUrl = item.artworkUrl
                                            )
                                            onOpenAlbum(albumTrack)
                                        } else {
                                            val track = item.track ?: AuraTrack(
                                                id = item.id,
                                                videoId = item.id.removePrefix("track_").removePrefix("yt_"),
                                                title = item.title,
                                                artist = item.subtitle,
                                                artworkUrl = item.artworkUrl
                                            )
                                            onPlayTrack(track, shelfTracks)
                                        }
                                    }
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(auraColors.surfaceCard)
                        ) {
                            AsyncImage(
                                model = item.artworkUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = item.title,
                            color = if (isCurrent) auraColors.accent else auraColors.textPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                color = auraColors.textSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeRecommendationShelf(
    title: String,
    tracks: List<AuraTrack>,
    currentPlayingId: String?,
    isPlaying: Boolean,
    onPlayTrack: (AuraTrack, List<AuraTrack>) -> Unit,
    onOpenAlbum: ((AuraTrack) -> Unit)? = null,
    titleForTrack: (AuraTrack) -> String = { it.title },
    keyPrefix: String
) {
    if (tracks.isEmpty()) return
    val auraColors = LocalAuraColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = auraColors.textPrimary,
                style = MaterialTheme.typography.headlineMedium
            )
            if (onOpenAlbum == null) {
                HomePlayAllButton { tracks.firstOrNull()?.let { onPlayTrack(it, tracks) } }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tracks, key = { "${keyPrefix}_${it.videoId}" }) { track ->
                val isCurrent = currentPlayingId == track.videoId
                Column(
                    modifier = Modifier
                        .width(132.dp)
                        .clickable {
                            if (onOpenAlbum != null) {
                                onOpenAlbum(track)
                            } else {
                                onPlayTrack(track, tracks)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(auraColors.surfaceCard)
                    ) {
                        AsyncImage(
                            model = track.highResArtworkUrl,
                            contentDescription = titleForTrack(track),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isCurrent) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = titleForTrack(track),
                        color = if (isCurrent) auraColors.accent else auraColors.textPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        color = auraColors.textSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AuraMoodCategoryPill(
    filter: String,
    isSelected: Boolean,
    isLoading: Boolean,
    hasMoodBackground: Boolean,
    isHeaderDark: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 150, easing = EaseOutCubic),
        label = "pillPressScale"
    )

    val auraColors = LocalAuraColors.current
    val isGlass = LocalLiquidGlassEnabled.current
    val unselectedFill = when {
        isGlass && auraColors.isDark -> Color.White.copy(alpha = if (isHeaderDark) 0.12f else 0.14f)
        isGlass -> auraColors.pillInactiveBg.copy(alpha = 0.85f)
        isHeaderDark -> auraColors.pillInactiveBg
        hasMoodBackground && auraColors.isDark -> Color.Black.copy(alpha = 0.45f)
        else -> auraColors.pillInactiveBg
    }

    val pillBgColor by animateColorAsState(
        targetValue = if (isSelected) auraColors.accent else unselectedFill,
        animationSpec = tween(durationMillis = 240, easing = EaseOutCubic),
        label = "pillBgColor"
    )
    val unselectedText = if (auraColors.isDark && hasMoodBackground && !isHeaderDark) {
        Color.White
    } else {
        auraColors.pillInactiveText
    }
    val pillTextColor by animateColorAsState(
        targetValue = if (isSelected) auraColors.onAccent else unselectedText,
        animationSpec = tween(durationMillis = 240, easing = EaseOutCubic),
        label = "pillTextColor"
    )

    // SimpMusic Infinite rotating sweep border when loading and selected:
    val showLoadingBorder = isSelected && isLoading
    val borderAlpha by animateFloatAsState(
        targetValue = if (showLoadingBorder) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = EaseOutCubic),
        label = "borderAlpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "PillBorderRotation")
    val rotationDegrees by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "PillBorderDegrees"
    )

    val borderBrush = remember(auraColors.accent, auraColors.textPrimary) {
        Brush.sweepGradient(
            listOf(
                Color.Transparent,
                auraColors.accent,
                auraColors.textPrimary,
                auraColors.accent,
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .drawBehind {
                if (borderAlpha > 0.01f) {
                    rotate(rotationDegrees) {
                        drawCircle(
                            brush = borderBrush,
                            radius = size.maxDimension / 2f,
                            alpha = borderAlpha,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            .background(pillBgColor, CircleShape)
            .then(
                if (isGlass && !isSelected && auraColors.isDark) {
                    Modifier.border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.06f)
                            )
                        ),
                        shape = CircleShape
                    )
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = filter,
                color = pillTextColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}
