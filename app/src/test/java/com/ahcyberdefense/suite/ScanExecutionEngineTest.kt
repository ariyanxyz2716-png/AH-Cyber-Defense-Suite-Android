package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.domain.engine.ScanExecutionEngine
import com.ahcyberdefense.suite.domain.engine.TimeSource
import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeTimeSource(private val testScope: TestScope) : TimeSource {
    override fun monotonicMillis(): Long = testScope.testScheduler.currentTime
    override fun wallClockMillis(): Long = 1_700_000_000_000L + testScope.testScheduler.currentTime
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScanExecutionEngineTest {

    @Test
    fun start_executesImmediatelyAndRespectsInterval() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val ticks = mutableListOf<Long>()
        val engine = ScanExecutionEngine(
            timeSource = FakeTimeSource(this),
            dispatcher = dispatcher,
            onTick = { cycle, _ -> ticks.add(cycle) }
        )

        val result = engine.start("https://example.com", intervalSeconds = 15)
        assertTrue(result.isSuccess)
        runCurrent()
        assertEquals(listOf(1L), ticks)

        advanceTimeBy(14_999L)
        runCurrent()
        assertEquals(listOf(1L), ticks)

        advanceTimeBy(1L)
        runCurrent()
        assertEquals(listOf(1L, 2L), ticks)

        engine.stop()
        assertEquals(ExecutionStatus.IDLE, engine.state.value.status)
    }

    @Test
    fun duplicateStart_isRejected() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val engine = ScanExecutionEngine(
            timeSource = FakeTimeSource(this),
            dispatcher = dispatcher,
            onTick = { _, _ -> }
        )

        assertTrue(engine.start("https://example.com", 15).isSuccess)
        assertTrue(engine.start("https://example.com", 15).isFailure)
        engine.stop()
    }

    @Test
    fun pauseAndResume_freezesAndContinuesExecution() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var tickCount = 0
        val engine = ScanExecutionEngine(
            timeSource = FakeTimeSource(this),
            dispatcher = dispatcher,
            onTick = { _, _ -> tickCount++ }
        )

        engine.start("https://example.com", 15)
        runCurrent()
        assertEquals(1, tickCount)

        assertTrue(engine.pause().isSuccess)
        assertEquals(ExecutionStatus.PAUSED, engine.state.value.status)

        advanceTimeBy(20_000L)
        runCurrent()
        assertEquals(1, tickCount)

        assertTrue(engine.resume().isSuccess)
        assertEquals(ExecutionStatus.RUNNING, engine.state.value.status)

        advanceTimeBy(15_000L)
        runCurrent()
        assertEquals(2, tickCount)

        engine.stop()
    }

    @Test
    fun invalidInterval_isRejected() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val engine = ScanExecutionEngine(
            timeSource = FakeTimeSource(this),
            dispatcher = dispatcher,
            onTick = { _, _ -> }
        )

        assertTrue(engine.start("https://example.com", 0).isFailure)
        assertTrue(engine.start("https://example.com", 5).isFailure)
        assertTrue(engine.start("https://example.com", 10).isFailure)
        assertTrue(engine.start("https://example.com", 9_999).isFailure)
        assertEquals(ExecutionStatus.IDLE, engine.state.value.status)
    }

    @Test
    fun tickException_isContainedWithoutStoppingEngine() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var calls = 0
        val engine = ScanExecutionEngine(
            timeSource = FakeTimeSource(this),
            dispatcher = dispatcher,
            onTick = { _, _ ->
                calls++
                if (calls == 1) throw RuntimeException("Simulated network timeout")
            }
        )

        engine.start("https://example.com", 15)
        runCurrent()
        assertEquals(1, calls)
        assertNotNull(engine.state.value.lastErrorMessage)
        assertEquals(ExecutionStatus.RUNNING, engine.state.value.status)

        advanceTimeBy(15_000L)
        runCurrent()
        assertEquals(2, calls)
        assertEquals(ExecutionStatus.RUNNING, engine.state.value.status)

        engine.stop()
    }
}
