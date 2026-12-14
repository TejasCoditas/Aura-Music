package com.auramusic.app.core.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User-facing streaming quality levels. YouTube Music only serves lossy AAC/Opus audio, so the top
 * tier is "Max" (best stream the source offers) rather than a true lossless format.
 *
 * [presetKey] is the concrete audio preset the stream resolver understands (the same keys the manual
 * "Audio Quality" picker uses), so adaptive streams share the resolver and media caches with them.
 */
enum class StreamQualityTier(
    val label: String,
    val detail: String,
    val presetKey: String,
    /** Throughput (kbps) the connection should sustain to stream this tier without stalling (≈2–3x its bitrate). */
    val requiredKbps: Long
) {
    LOW("Low", "≈ 96 kbps · least data", "Low - 66-96kbps", 0L),
    // Labelled "Medium" to match the manual Audio Quality presets (the enum name stays NORMAL for saved prefs).
    NORMAL("Medium", "≈ 128–160 kbps · balanced", "Medium - 128-160kbps", 300L),
    HIGH("High", "≈ 256 kbps AAC · high fidelity", "High AAC - 256kbps", 520L),
    MAX("Max", "Best the source offers · most data", "Max - best available", 800L);

    fun coerceAtMost(cap: StreamQualityTier): StreamQualityTier = if (ordinal > cap.ordinal) cap else this

    companion object {
        fun fromName(name: String?, default: StreamQualityTier): StreamQualityTier =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
    }
}

/** The kind of connection streaming is currently happening over. */
enum class StreamNetworkKind(val label: String) {
    WIFI("Wi-Fi"),
    MOBILE("Mobile data"),
    OFFLINE("Offline")
}

/**
 * What the user picks per network type (Wi-Fi / mobile data). One vocabulary for everything:
 * [AUTO] adapts to the connection, every other value is used exactly as chosen.
 *
 * [presetKey] is the concrete preset the stream resolver understands; null for [AUTO], which takes
 * the adaptive tier's preset instead.
 */
enum class StreamQualitySetting(val label: String, val detail: String, val presetKey: String?) {
    AUTO("Auto", "Adapts to your connection", null),
    MAX("Max", "Best available · most data", "Max - best available"),
    HIGH("High", "≈ 256 kbps", "High AAC - 256kbps"),
    MEDIUM("Medium", "≈ 128–160 kbps", "Medium - 128-160kbps"),
    LOW("Low", "≈ 96 kbps", "Low - 66-96kbps"),
    DATA_SAVER("Data Saver", "Lowest available · least data", "Data Saver - lowest available");

    companion object {
        fun fromName(name: String?, default: StreamQualitySetting): StreamQualitySetting =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default

        /** Maps a pre-redesign "Audio Quality" preset string (and Auto's old caps) onto a setting. */
        fun fromLegacyPreset(preset: String?): StreamQualitySetting = when {
            preset == null || preset == "Auto" -> AUTO
            preset.startsWith("Max", ignoreCase = true) -> MAX
            preset.startsWith("Data Saver", ignoreCase = true) -> DATA_SAVER
            preset.contains("High", ignoreCase = true) -> HIGH
            preset.contains("Medium", ignoreCase = true) -> MEDIUM
            preset.contains("Low", ignoreCase = true) -> LOW
            else -> AUTO
        }

        /** An old Auto cap (the highest tier Auto may use) as a setting: no cap at all stays Auto. */
        fun fromLegacyCap(cap: StreamQualityTier): StreamQualitySetting = when (cap) {
            StreamQualityTier.MAX -> AUTO
            StreamQualityTier.HIGH -> HIGH
            StreamQualityTier.NORMAL -> MEDIUM
            StreamQualityTier.LOW -> LOW
        }
    }
}

/**
 * Video quality per network type, same idea as [StreamQualitySetting]: [AUTO] adapts to the
 * connection (never above 1080p), every other value is a fixed resolution cap.
 *
 * [requiredKbps] is the throughput Auto wants before it picks that resolution (≈ 1.5x its bitrate).
 */
enum class VideoQualitySetting(
    val label: String,
    val detail: String,
    val presetKey: String?,
    val requiredKbps: Long
) {
    AUTO("Auto", "Adapts to your connection", null, 0L),
    P1080("1080p", "Full HD · most data", "1080p", 6_000L),
    P720("720p", "HD", "720p", 3_000L),
    P480("480p", "Standard", "480p", 1_500L),
    P360("360p", "Least data", "360p", 0L);

    companion object {
        /** The resolutions Auto chooses between, lowest first. */
        val fixed: List<VideoQualitySetting> = listOf(P360, P480, P720, P1080)

        fun fromName(name: String?, default: VideoQualitySetting): VideoQualitySetting =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default

        /** Highest resolution a connection with [kbps] of throughput can keep up with. */
        fun sustainable(kbps: Long): VideoQualitySetting =
            fixed.lastOrNull { kbps >= it.requiredKbps } ?: P360

        /** Maps a pre-redesign "Video Quality" string ("Auto (1080p)", "720p", ...) onto a setting. */
        fun fromLegacyPreset(preset: String?): VideoQualitySetting = when {
            preset == null -> AUTO
            preset.startsWith("1080") -> P1080
            preset.startsWith("720") -> P720
            preset.startsWith("480") -> P480
            preset.startsWith("360") -> P360
            else -> AUTO
        }
    }
}

/**
 * Pure decision logic for Auto quality (no Android dependencies, time is injected so it is unit-testable).
 *
 * Rules that keep quality steady and playback smooth:
 *  - Never exceeds the user's cap for the active network type.
 *  - Downgrades only after throughput has stayed too low for [DOWNGRADE_HOLD_MS], or right away after a
 *    playback stall (rebuffer). Hysteresis: a tier is only abandoned below [DOWNGRADE_RATIO] of its requirement.
 *  - Upgrades one step at a time, only after throughput has comfortably ([UPGRADE_HEADROOM]) supported the
 *    next tier for [UPGRADE_HOLD_MS] with no recent stall.
 *  - Any change is followed by a [MIN_DWELL_MS] quiet period, so quality does not flap on stable networks.
 */
class AdaptiveQualityPolicy(initial: StreamQualityTier = StreamQualityTier.NORMAL) {

    var current: StreamQualityTier = initial
        private set

    private var lastChangeMs = Long.MIN_VALUE / 2
    private var lastStallMs = Long.MIN_VALUE / 2
    private var upgradeSinceMs = NONE
    private var downgradeSinceMs = NONE

    /** Highest tier (up to [cap]) whose requirement the given throughput meets; LOW if nothing else fits. */
    fun sustainable(cap: StreamQualityTier, throughputKbps: Long, headroom: Float = 1f): StreamQualityTier =
        StreamQualityTier.entries
            .filter { it.ordinal <= cap.ordinal && throughputKbps >= (it.requiredKbps * headroom).toLong() }
            .maxByOrNull { it.ordinal }
            ?: StreamQualityTier.LOW

    /** Re-seeds the policy (e.g. after the network type changed and old measurements no longer apply). */
    fun reset(tier: StreamQualityTier, nowMs: Long) {
        current = tier
        lastChangeMs = nowMs
        upgradeSinceMs = NONE
        downgradeSinceMs = NONE
    }

    /** Playback ran out of buffer: drop a step now and stay down for a while. */
    fun onStall(cap: StreamQualityTier, nowMs: Long): StreamQualityTier {
        lastStallMs = nowMs
        upgradeSinceMs = NONE
        downgradeSinceMs = NONE
        val lowered = StreamQualityTier.entries[(current.ordinal - 1).coerceAtLeast(0)].coerceAtMost(cap)
        if (lowered != current) change(lowered, nowMs)
        return current
    }

    /** Feeds the latest smoothed throughput (kbps) and returns the tier to use for upcoming tracks. */
    fun evaluate(cap: StreamQualityTier, throughputKbps: Long, nowMs: Long): StreamQualityTier {
        // The cap always wins immediately (user lowered it, or the network switched to one with a lower cap).
        if (current.ordinal > cap.ordinal) {
            change(cap, nowMs)
            return current
        }

        val keepsCurrent = throughputKbps >= (current.requiredKbps * DOWNGRADE_RATIO).toLong()
        if (!keepsCurrent) {
            if (downgradeSinceMs == NONE) downgradeSinceMs = nowMs
            upgradeSinceMs = NONE
            if (nowMs - downgradeSinceMs >= DOWNGRADE_HOLD_MS) {
                change(sustainable(cap, throughputKbps, DOWNGRADE_RATIO), nowMs)
            }
            return current
        }
        downgradeSinceMs = NONE

        val next = StreamQualityTier.entries.getOrNull(current.ordinal + 1)
        val canUpgrade = next != null &&
            next.ordinal <= cap.ordinal &&
            throughputKbps >= (next.requiredKbps * UPGRADE_HEADROOM).toLong() &&
            nowMs - lastStallMs >= STALL_PENALTY_MS
        if (!canUpgrade) {
            upgradeSinceMs = NONE
            return current
        }
        if (upgradeSinceMs == NONE) upgradeSinceMs = nowMs
        if (nowMs - upgradeSinceMs >= UPGRADE_HOLD_MS && nowMs - lastChangeMs >= MIN_DWELL_MS) {
            change(next!!, nowMs)
        }
        return current
    }

    private fun change(tier: StreamQualityTier, nowMs: Long) {
        if (tier == current) return
        current = tier
        lastChangeMs = nowMs
        upgradeSinceMs = NONE
        downgradeSinceMs = NONE
    }

    companion object {
        const val UPGRADE_HOLD_MS = 45_000L
        const val DOWNGRADE_HOLD_MS = 8_000L
        const val MIN_DWELL_MS = 30_000L
        const val STALL_PENALTY_MS = 120_000L
        const val UPGRADE_HEADROOM = 1.3f
        const val DOWNGRADE_RATIO = 0.7f
        private const val NONE = -1L
    }
}

/**
 * Tracks the active network and measured download throughput and exposes the tier Auto mode should
 * stream at, within the user's Wi-Fi / mobile-data limits.
 *
 * Quality is only ever read when a new track's stream is resolved (and then pinned for that track by
 * the player), so tier changes never interrupt or reload what is currently playing.
 */
@OptIn(UnstableApi::class)
object AdaptiveAudioQuality {
    private const val TAG = "AdaptiveAudioQuality"
    private const val MEASUREMENT_TTL_MS = 2 * 60_000L
    private const val EWMA_ALPHA = 0.3

    /** Auto itself has no ceiling: the user caps quality by choosing a fixed setting instead. */
    private val AUTO_CAP = StreamQualityTier.MAX

    /**
     * The requested-quality value callers pass around meaning "whatever the Wi-Fi / mobile-data setting
     * for the current connection says". Any other value is a concrete preset and is used unchanged.
     */
    const val FOLLOW_SETTINGS = "Auto"

    private val lock = Any()
    private val policy = AdaptiveQualityPolicy()

    private var connectivity: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var started = false

    private var wifiSetting = StreamQualitySetting.AUTO
    private var mobileSetting = StreamQualitySetting.AUTO
    private var wifiVideoSetting = VideoQualitySetting.AUTO
    private var mobileVideoSetting = VideoQualitySetting.AUTO

    private var networkKind = StreamNetworkKind.WIFI
    private var networkSeeded = false
    private var linkKbps = 0L
    private var measuredKbps = 0.0
    private var measuredAtMs = 0L

    private val _activeTier = MutableStateFlow(policy.current)
    /** The tier Auto mode would stream the next track at. */
    val activeTier: StateFlow<StreamQualityTier> = _activeTier.asStateFlow()

    private val _activeVideoQuality = MutableStateFlow(VideoQualitySetting.P720)
    /** The resolution Auto video would use for the next video (never [VideoQualitySetting.AUTO]). */
    val activeVideoQuality: StateFlow<VideoQualitySetting> = _activeVideoQuality.asStateFlow()

    private val _activeNetwork = MutableStateFlow(StreamNetworkKind.WIFI)
    val activeNetwork: StateFlow<StreamNetworkKind> = _activeNetwork.asStateFlow()

    private var meter: DefaultBandwidthMeter? = null

    /** Attach to the player's data source factory so real download throughput feeds Auto mode. */
    val transferListener: TransferListener? get() = meter

    /** Idempotent. Registers the network callback and bandwidth meter. */
    fun start(context: Context) {
        synchronized(lock) {
            if (started) return
            started = true
        }
        val app = context.applicationContext
        meter = DefaultBandwidthMeter.Builder(app).build().also { m ->
            m.addEventListener(Handler(Looper.getMainLooper())) { _, _, bitrateEstimate ->
                onThroughputSample(bitrateEstimate / 1000L)
            }
        }
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivity = cm
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                onNetworkChanged(classify(caps), caps.linkDownstreamBandwidthKbps.toLong())
            }

            override fun onLost(network: Network) {
                onNetworkChanged(StreamNetworkKind.OFFLINE, 0L)
            }
        }
        try {
            cm.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        } catch (e: Exception) {
            Log.w(TAG, "Network monitoring unavailable: ${e.message}")
        }
    }

    /** Applies the user's per-network quality settings. Safe to call repeatedly. */
    fun setSettings(wifi: StreamQualitySetting, mobile: StreamQualitySetting) {
        synchronized(lock) {
            wifiSetting = wifi
            mobileSetting = mobile
        }
    }

    /** Applies the user's per-network video quality settings. Safe to call repeatedly. */
    fun setVideoSettings(wifi: VideoQualitySetting, mobile: VideoQualitySetting) {
        synchronized(lock) {
            wifiVideoSetting = wifi
            mobileVideoSetting = mobile
        }
    }

    /** The video setting that applies on [kind]; offline follows Wi-Fi like audio does. */
    fun videoSettingFor(kind: StreamNetworkKind): VideoQualitySetting =
        synchronized(lock) { if (kind == StreamNetworkKind.MOBILE) mobileVideoSetting else wifiVideoSetting }

    /** Concrete video preset (e.g. "720p") to resolve a video with right now. */
    fun currentVideoPreset(): String =
        (videoSettingFor(networkKind).presetKey ?: _activeVideoQuality.value.presetKey).orEmpty()

    /** The setting that applies on [kind]; offline has nothing to stream, so it follows Wi-Fi. */
    fun settingFor(kind: StreamNetworkKind): StreamQualitySetting =
        synchronized(lock) { if (kind == StreamNetworkKind.MOBILE) mobileSetting else wifiSetting }

    /** Wi-Fi/Ethernet that is not metered counts as Wi-Fi; cellular and metered hotspots count as mobile data. */
    private fun classify(caps: NetworkCapabilities): StreamNetworkKind {
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> StreamNetworkKind.MOBILE
            metered -> StreamNetworkKind.MOBILE
            else -> StreamNetworkKind.WIFI
        }
    }

    private fun onNetworkChanged(kind: StreamNetworkKind, linkDownKbps: Long) {
        synchronized(lock) {
            // The very first callback must seed the tier too: before it, networkKind is only a placeholder,
            // so without this Auto started at the hard-coded NORMAL and needed minutes to climb to the cap.
            val kindChanged = kind != networkKind || !networkSeeded
            networkKind = kind
            linkKbps = linkDownKbps
            if (kind != StreamNetworkKind.OFFLINE && kindChanged) {
                networkSeeded = true
                // Old throughput measurements belonged to a different network; start over from the link estimate.
                measuredKbps = 0.0
                measuredAtMs = 0L
                val now = System.currentTimeMillis()
                policy.reset(policy.sustainable(AUTO_CAP, bestThroughputLocked(now)), now)
            }
            reevaluateLocked()
            _activeNetwork.value = kind
        }
    }

    private fun onThroughputSample(kbps: Long) {
        if (kbps <= 0L) return
        synchronized(lock) {
            val now = System.currentTimeMillis()
            measuredKbps = if (measuredKbps <= 0.0 || now - measuredAtMs > MEASUREMENT_TTL_MS) {
                kbps.toDouble()
            } else {
                EWMA_ALPHA * kbps + (1 - EWMA_ALPHA) * measuredKbps
            }
            measuredAtMs = now
            reevaluateLocked()
        }
    }

    /** Called by the player when playback stalls (buffer underrun) mid-track. */
    fun onPlaybackStall() {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            _activeTier.value = policy.onStall(AUTO_CAP, now)
        }
    }

    private fun bestThroughputLocked(now: Long): Long =
        if (measuredKbps > 0.0 && now - measuredAtMs <= MEASUREMENT_TTL_MS) measuredKbps.toLong()
        else if (linkKbps > 0L) linkKbps
        // Nothing known yet: assume a modest connection rather than the best or worst case.
        else StreamQualityTier.NORMAL.requiredKbps

    private fun reevaluateLocked() {
        if (networkKind == StreamNetworkKind.OFFLINE) return
        val now = System.currentTimeMillis()
        val throughput = bestThroughputLocked(now)
        _activeTier.value = policy.evaluate(AUTO_CAP, throughput, now)
        _activeVideoQuality.value = VideoQualitySetting.sustainable(throughput)
    }

    /**
     * Maps a requested quality to the concrete preset to resolve right now. [FOLLOW_SETTINGS] looks up
     * the setting for the current connection (Wi-Fi or mobile data) and, if that is Auto, the adaptive
     * tier; concrete presets are returned unchanged, so applying this twice is harmless.
     */
    fun resolvePreference(requested: String): String {
        if (requested != FOLLOW_SETTINGS) return requested
        return settingFor(networkKind).presetKey ?: _activeTier.value.presetKey
    }
}
