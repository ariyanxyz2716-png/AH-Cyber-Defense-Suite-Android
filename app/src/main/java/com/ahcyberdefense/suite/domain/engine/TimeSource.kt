package com.ahcyberdefense.suite.domain.engine

import android.os.SystemClock

/**
 * Monotonic clock abstraction so interval scheduling is immune to wall-clock jumps
 * and deterministic during unit testing.
 */
interface TimeSource {
    fun monotonicMillis(): Long
    fun wallClockMillis(): Long
}

object AndroidTimeSource : TimeSource {
    override fun monotonicMillis(): Long = SystemClock.elapsedRealtime()
    override fun wallClockMillis(): Long = System.currentTimeMillis()
}
