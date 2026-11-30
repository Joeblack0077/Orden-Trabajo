package com.example.util

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors user inactivity across the entire application while a session is active.
 * Automatically triggers session logout after 3 minutes (180,000 ms) without user interaction.
 */
object InactivityMonitor {
    const val INACTIVITY_TIMEOUT_MS: Long = 3L * 60L * 1000L // 3 minutos
    const val WARNING_THRESHOLD_MS: Long = 15L * 1000L       // Aviso en los últimos 15 segundos

    @Volatile
    private var lastInteractionMs: Long = 0L

    private val _remainingSeconds = MutableStateFlow((INACTIVITY_TIMEOUT_MS / 1000L).toInt())
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    fun reset(nowMs: Long = defaultClock()) {
        lastInteractionMs = nowMs
        _remainingSeconds.value = (INACTIVITY_TIMEOUT_MS / 1000L).toInt()
    }

    fun recordInteraction(nowMs: Long = defaultClock()) {
        lastInteractionMs = nowMs
        _remainingSeconds.value = (INACTIVITY_TIMEOUT_MS / 1000L).toInt()
    }

    fun elapsedMs(nowMs: Long = defaultClock()): Long {
        if (lastInteractionMs == 0L) {
            lastInteractionMs = nowMs
            return 0L
        }
        return (nowMs - lastInteractionMs).coerceAtLeast(0L)
    }

    fun remainingMs(nowMs: Long = defaultClock()): Long {
        val rem = (INACTIVITY_TIMEOUT_MS - elapsedMs(nowMs)).coerceAtLeast(0L)
        _remainingSeconds.value = ((rem + 999L) / 1000L).toInt()
        return rem
    }

    fun isWarningActive(nowMs: Long = defaultClock()): Boolean {
        val rem = remainingMs(nowMs)
        return rem in 1L..WARNING_THRESHOLD_MS
    }

    fun isExpired(nowMs: Long = defaultClock()): Boolean {
        return elapsedMs(nowMs) >= INACTIVITY_TIMEOUT_MS
    }

    private fun defaultClock(): Long = try {
        SystemClock.elapsedRealtime()
    } catch (_: Throwable) {
        // Fallback for pure JVM unit tests where Android SystemClock isn't mocked
        System.currentTimeMillis()
    }
}
