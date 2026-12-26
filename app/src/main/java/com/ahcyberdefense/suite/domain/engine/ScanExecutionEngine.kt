package com.ahcyberdefense.suite.domain.engine

import com.ahcyberdefense.suite.domain.model.AppSettings
import com.ahcyberdefense.suite.domain.model.ExecutionEngineState
import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized, deterministic coroutine-based execution engine.
 *
 * Guarantees:
 * - Accurate seconds-based scheduling using monotonic elapsed time.
 * - Zero uncontrolled loops; strict cancellation handling.
 * - Mutex-protected state transitions preventing duplicate jobs or overlapping ticks.
 * - Pause and resume without drifting or duplicating jobs.
 * - Live interval updates synchronized with the active loop.
 * - Safe exception containment so runtime errors never crash the app.
 */
class ScanExecutionEngine(
    private val timeSource: TimeSource = AndroidTimeSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val onTick: suspend (cycle: Long, target: String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val stateMutex = Mutex()
    private val tickInProgress = AtomicBoolean(false)

    private var runnerJob: Job? = null
    private var pausedRemainingMs: Long = 0L

    private val _state = MutableStateFlow(ExecutionEngineState())
    val state: StateFlow<ExecutionEngineState> = _state.asStateFlow()

    suspend fun start(target: String, intervalSeconds: Int): Result<Unit> = stateMutex.withLock {
        if (!AppSettings.isValidInterval(intervalSeconds)) {
            val msg = "Invalid interval (${intervalSeconds}s). Allowed range: " +
                "${AppSettings.MIN_INTERVAL_SECONDS}–${AppSettings.MAX_INTERVAL_SECONDS}s."
            _state.update { it.copy(lastErrorMessage = msg, lastActionFeedback = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }

        if (runnerJob?.isActive == true) {
            return Result.failure(IllegalStateException("Execution engine is already active."))
        }

        val cleanTarget = target.trim()
        pausedRemainingMs = 0L
        _state.update {
            it.copy(
                status = ExecutionStatus.RUNNING,
                intervalSeconds = intervalSeconds,
                activeTarget = cleanTarget,
                cycleCount = 0L,
                remainingMsToNextTick = 0L,
                lastErrorMessage = null,
                isOperationInFlight = false,
                lastActionFeedback = "Started monitoring (${intervalSeconds}s interval)"
            )
        }

        runnerJob = launchRunnerLoop(initialDelayMs = 0L, target = cleanTarget)
        Result.success(Unit)
    }

    suspend fun pause(): Result<Unit> = stateMutex.withLock {
        val current = _state.value
        if (current.status != ExecutionStatus.RUNNING) {
            return Result.failure(IllegalStateException("Cannot pause while status is ${current.status.label}."))
        }

        pausedRemainingMs = current.remainingMsToNextTick.coerceAtLeast(1_000L)
        runnerJob?.cancel()
        runnerJob = null

        _state.update {
            it.copy(
                status = ExecutionStatus.PAUSED,
                remainingMsToNextTick = pausedRemainingMs,
                lastActionFeedback = "Paused at cycle #${it.cycleCount}"
            )
        }
        Result.success(Unit)
    }

    suspend fun resume(): Result<Unit> = stateMutex.withLock {
        val current = _state.value
        if (current.status != ExecutionStatus.PAUSED) {
            return Result.failure(IllegalStateException("Cannot resume while status is ${current.status.label}."))
        }
        if (runnerJob?.isActive == true) {
            return Result.failure(IllegalStateException("Runner job already active."))
        }

        val resumeDelay = pausedRemainingMs.coerceIn(0L, current.intervalSeconds * 1000L)
        _state.update {
            it.copy(
                status = ExecutionStatus.RUNNING,
                lastErrorMessage = null,
                lastActionFeedback = "Resumed (${current.intervalSeconds}s interval)"
            )
        }

        runnerJob = launchRunnerLoop(initialDelayMs = resumeDelay, target = current.activeTarget)
        Result.success(Unit)
    }

    suspend fun stop(reason: String = "Stopped by user"): Result<Unit> = stateMutex.withLock {
        val jobToCancel = runnerJob
        runnerJob = null
        pausedRemainingMs = 0L

        if (jobToCancel != null) {
            _state.update { it.copy(status = ExecutionStatus.STOPPING, isOperationInFlight = true) }
            jobToCancel.cancel()
            jobToCancel.join()
        }

        _state.update {
            it.copy(
                status = ExecutionStatus.IDLE,
                remainingMsToNextTick = 0L,
                isOperationInFlight = false,
                lastActionFeedback = reason
            )
        }
        Result.success(Unit)
    }

    suspend fun updateInterval(newIntervalSeconds: Int): Result<Unit> = stateMutex.withLock {
        if (!AppSettings.isValidInterval(newIntervalSeconds)) {
            val msg = "Interval must be between ${AppSettings.MIN_INTERVAL_SECONDS} and " +
                "${AppSettings.MAX_INTERVAL_SECONDS} seconds."
            _state.update { it.copy(lastErrorMessage = msg, lastActionFeedback = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }

        _state.update {
            it.copy(
                intervalSeconds = newIntervalSeconds,
                remainingMsToNextTick = it.remainingMsToNextTick.coerceAtMost(newIntervalSeconds * 1000L),
                lastActionFeedback = "Interval synced to ${newIntervalSeconds}s"
            )
        }
        Result.success(Unit)
    }

    private fun launchRunnerLoop(initialDelayMs: Long, target: String): Job = scope.launch {
        try {
            if (initialDelayMs > 0L) {
                waitWithCountdown(initialDelayMs)
            }

            while (isActive && _state.value.status == ExecutionStatus.RUNNING) {
                val intervalMs = _state.value.intervalSeconds.coerceAtLeast(AppSettings.MIN_INTERVAL_SECONDS) * 1000L
                val cycleStartMono = timeSource.monotonicMillis()

                if (tickInProgress.compareAndSet(false, true)) {
                    val nextCycle = _state.value.cycleCount + 1L
                    try {
                        onTick(nextCycle, target)
                        val durationMs = (timeSource.monotonicMillis() - cycleStartMono).coerceAtLeast(0L)
                        _state.update {
                            it.copy(
                                cycleCount = nextCycle,
                                lastExecutionEpochMs = timeSource.wallClockMillis(),
                                lastCycleDurationMs = durationMs,
                                lastErrorMessage = null
                            )
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (ex: Exception) {
                        val durationMs = (timeSource.monotonicMillis() - cycleStartMono).coerceAtLeast(0L)
                        _state.update {
                            it.copy(
                                cycleCount = nextCycle,
                                lastExecutionEpochMs = timeSource.wallClockMillis(),
                                lastCycleDurationMs = durationMs,
                                lastErrorMessage = ex.message ?: "Execution cycle error"
                            )
                        }
                    } finally {
                        tickInProgress.set(false)
                    }
                }

                // Compensate for execution duration using monotonic clock to prevent drift
                val elapsedMs = (timeSource.monotonicMillis() - cycleStartMono).coerceAtLeast(0L)
                val sleepMs = (intervalMs - elapsedMs).coerceAtLeast(250L)
                waitWithCountdown(sleepMs)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            _state.update {
                it.copy(
                    status = ExecutionStatus.ERROR,
                    lastErrorMessage = ex.message ?: "Engine encountered an unexpected error.",
                    isOperationInFlight = false
                )
            }
        }
    }

    private suspend fun waitWithCountdown(totalWaitMs: Long) {
        val targetMono = timeSource.monotonicMillis() + totalWaitMs
        while (true) {
            val remaining = targetMono - timeSource.monotonicMillis()
            if (remaining <= 0L) {
                _state.update { it.copy(remainingMsToNextTick = 0L) }
                break
            }
            _state.update { it.copy(remainingMsToNextTick = remaining) }
            val step = remaining.coerceAtMost(250L)
            delay(step)
        }
    }
}
