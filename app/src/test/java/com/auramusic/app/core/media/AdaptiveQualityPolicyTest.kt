package com.auramusic.app.core.media

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveQualityPolicyTest {

    private val high = 10_000L // comfortably supports every tier
    private val s = 1_000L

    /** Runs the policy once per second for [seconds], returning the tier after the last tick. */
    private fun AdaptiveQualityPolicy.run(
        cap: StreamQualityTier,
        throughputKbps: Long,
        fromMs: Long,
        seconds: Int
    ): StreamQualityTier {
        var tier = current
        for (i in 0..seconds) tier = evaluate(cap, throughputKbps, fromMs + i * s)
        return tier
    }

    @Test
    fun sustainable_picksHighestTierTheConnectionSupports() {
        val p = AdaptiveQualityPolicy()
        assertEquals(StreamQualityTier.LOW, p.sustainable(StreamQualityTier.MAX, 50))
        assertEquals(StreamQualityTier.NORMAL, p.sustainable(StreamQualityTier.MAX, 400))
        assertEquals(StreamQualityTier.HIGH, p.sustainable(StreamQualityTier.MAX, 600))
        assertEquals(StreamQualityTier.MAX, p.sustainable(StreamQualityTier.MAX, 5_000))
    }

    @Test
    fun sustainable_neverExceedsCap() {
        val p = AdaptiveQualityPolicy()
        assertEquals(StreamQualityTier.NORMAL, p.sustainable(StreamQualityTier.NORMAL, 100_000))
        assertEquals(StreamQualityTier.LOW, p.sustainable(StreamQualityTier.LOW, 100_000))
    }

    @Test
    fun neverExceedsCap_evenOnAFastConnection() {
        val p = AdaptiveQualityPolicy(StreamQualityTier.NORMAL)
        assertEquals(StreamQualityTier.NORMAL, p.run(StreamQualityTier.NORMAL, high, 0, 600))
    }

    @Test
    fun loweringTheCapDropsImmediately() {
        val p = AdaptiveQualityPolicy()
        p.reset(StreamQualityTier.MAX, 0)
        assertEquals(StreamQualityTier.NORMAL, p.evaluate(StreamQualityTier.NORMAL, high, 1 * s))
    }

    @Test
    fun upgrade_requiresSustainedHeadroom_andMovesOneStepAtATime() {
        val p = AdaptiveQualityPolicy(StreamQualityTier.NORMAL)
        assertEquals(StreamQualityTier.NORMAL, p.evaluate(StreamQualityTier.MAX, high, 0))
        assertEquals(StreamQualityTier.NORMAL, p.evaluate(StreamQualityTier.MAX, high, 44 * s))
        assertEquals(StreamQualityTier.HIGH, p.evaluate(StreamQualityTier.MAX, high, 45 * s))
        // Needs another full hold before the next step.
        assertEquals(StreamQualityTier.HIGH, p.evaluate(StreamQualityTier.MAX, high, 46 * s))
        assertEquals(StreamQualityTier.HIGH, p.evaluate(StreamQualityTier.MAX, high, 90 * s))
        assertEquals(StreamQualityTier.MAX, p.evaluate(StreamQualityTier.MAX, high, 91 * s))
    }

    @Test
    fun noFlapping_whenThroughputHoversAroundAThreshold() {
        val p = AdaptiveQualityPolicy(StreamQualityTier.NORMAL)
        var t = 0L
        repeat(120) { i ->
            // Alternates between "slightly poor" and "just good enough for HIGH" every 5 s for 10 minutes.
            val kbps = if (i % 2 == 0) 250L else 600L
            repeat(5) { p.evaluate(StreamQualityTier.MAX, kbps, t); t += s }
            assertEquals(StreamQualityTier.NORMAL, p.current)
        }
    }

    @Test
    fun noUpgrade_ifTheGoodSpellIsInterruptedByADip() {
        val p = AdaptiveQualityPolicy(StreamQualityTier.NORMAL)
        p.run(StreamQualityTier.MAX, high, 0, 40)
        p.evaluate(StreamQualityTier.MAX, 250, 41 * s) // brief dip resets the upgrade timer
        assertEquals(StreamQualityTier.NORMAL, p.run(StreamQualityTier.MAX, high, 42 * s, 40))
    }

    @Test
    fun downgrade_afterSustainedLowThroughput() {
        val p = AdaptiveQualityPolicy()
        p.reset(StreamQualityTier.HIGH, 0)
        assertEquals(StreamQualityTier.HIGH, p.evaluate(StreamQualityTier.MAX, 250, 1 * s))
        assertEquals(StreamQualityTier.HIGH, p.evaluate(StreamQualityTier.MAX, 250, 8 * s))
        assertEquals(StreamQualityTier.NORMAL, p.evaluate(StreamQualityTier.MAX, 250, 9 * s))
    }

    @Test
    fun downgrade_canFallStraightToLow_whenTheConnectionIsVeryPoor() {
        val p = AdaptiveQualityPolicy()
        p.reset(StreamQualityTier.MAX, 0)
        p.evaluate(StreamQualityTier.MAX, 100, 1 * s)
        assertEquals(StreamQualityTier.LOW, p.evaluate(StreamQualityTier.MAX, 100, 10 * s))
    }

    @Test
    fun downgrade_ignoresATransientDip() {
        val p = AdaptiveQualityPolicy()
        p.reset(StreamQualityTier.HIGH, 0)
        p.run(StreamQualityTier.MAX, 150, 1 * s, 5) // < 8 s
        // Recovers well inside the 45 s upgrade hold, so it simply stays put (no downgrade happened).
        assertEquals(StreamQualityTier.HIGH, p.run(StreamQualityTier.MAX, high, 7 * s, 30))
    }

    @Test
    fun stall_dropsOneStepImmediately_andBlocksUpgradesForAWhile() {
        val p = AdaptiveQualityPolicy()
        p.reset(StreamQualityTier.MAX, 0)
        assertEquals(StreamQualityTier.HIGH, p.onStall(StreamQualityTier.MAX, 10 * s))
        // Even with great throughput, no upgrade inside the stall penalty window.
        assertEquals(StreamQualityTier.HIGH, p.run(StreamQualityTier.MAX, high, 11 * s, 118))
        // After the penalty plus a full hold, it climbs back.
        assertEquals(StreamQualityTier.MAX, p.run(StreamQualityTier.MAX, high, 130 * s, 60))
    }

    @Test
    fun stall_atLowestTierStaysAtLow() {
        val p = AdaptiveQualityPolicy()
        p.reset(StreamQualityTier.LOW, 0)
        assertEquals(StreamQualityTier.LOW, p.onStall(StreamQualityTier.MAX, 5 * s))
    }
}
