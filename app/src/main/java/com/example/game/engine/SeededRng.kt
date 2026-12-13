package com.example.game.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Isolated deterministic SplitMix64 PRNG strictly for gameplay logic
 * (deck shuffles, patron spawns, traits, contracts).
 * Never used for UI animations or visual particle jitter.
 */
class SeededRng private constructor(
    val seed: Long,
    private var state: Long,
    var callCount: Long
) {
    companion object {
        fun fromSeed(seed: Long): SeededRng = SeededRng(seed, seed, 0L)

        fun restore(seed: Long, callCount: Long): SeededRng {
            val rng = fromSeed(seed)
            repeat(callCount.toInt().coerceAtLeast(0)) {
                rng.nextRaw()
            }
            return rng
        }
    }

    private fun nextRaw(): Long {
        callCount++
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        val raw = nextRaw() ushr 1
        return (raw % bound.toLong()).toInt()
    }

    fun nextInt(fromInclusive: Int, untilExclusive: Int): Int {
        require(untilExclusive > fromInclusive) { "invalid range" }
        return fromInclusive + nextInt(untilExclusive - fromInclusive)
    }

    fun nextFloat(): Float {
        return ((nextRaw() ushr 40).toDouble() / (1L shl 24).toDouble()).toFloat()
    }

    fun <T> pick(items: List<T>): T {
        require(items.isNotEmpty()) { "cannot pick from empty list" }
        return items[nextInt(items.size)]
    }

    fun <T> shuffled(items: List<T>): List<T> {
        val list = items.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
        return list
    }
}

object DailySeedUtil {
    fun todayDateString(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(nowMs))
    }

    fun seedForDate(dateString: String): Long {
        var h = 0x517cc1b727220a95L
        for (ch in dateString) {
            h = (h xor ch.code.toLong()) * 0x100000001b3L
        }
        return if (h == 0L) 0x1337C0DEL else h
    }
}
