package com.example.vibrolistner.core.alert

import com.example.vibrolistner.core.data.MonitoringStateSource
import com.example.vibrolistner.core.domain.NotificationMatchUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class AlertCoordinatorTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `loop stops before next cycle when notification disappears from shade`() {
        val player = FakeAlertPlayer()
        val monitoring = FakeMonitoringStateSource(true)
        val audioState = FakeAudioStateProvider(false)
        val shadeKeys = mutableSetOf("notif-1")

        val coordinator = AlertCoordinator(
            alertPlayer = player,
            matchUseCase = NotificationMatchUseCase(),
            monitoringStateSource = monitoring,
            audioStateProvider = audioState,
            coordinatorScope = scope,
            cycleIntervalMs = 30L,
        )
        coordinator.setActiveNotificationKeysProvider { shadeKeys.toSet() }

        coordinator.triggerAlertForKey("notif-1")
        Thread.sleep(50L)
        val cyclesWhilePresent = player.cycleCount.get()
        assertTrue("Expected at least 1 cycle, got $cyclesWhilePresent", cyclesWhilePresent >= 1)

        // Remove notification from shade without calling stopAlertFor
        shadeKeys.clear()
        Thread.sleep(80L)
        val cyclesAfterRemoval = player.cycleCount.get()

        Thread.sleep(60L)
        assertEquals(cyclesAfterRemoval, player.cycleCount.get())
        assertTrue("Expected cancelAll to be called", player.cancelCount.get() >= 1)
    }

    @Test
    fun `cancelAllAlerts stops active loop immediately`() {
        val player = FakeAlertPlayer()
        val monitoring = FakeMonitoringStateSource(true)
        val audioState = FakeAudioStateProvider(false)

        val coordinator = AlertCoordinator(
            alertPlayer = player,
            matchUseCase = NotificationMatchUseCase(),
            monitoringStateSource = monitoring,
            audioStateProvider = audioState,
            coordinatorScope = scope,
            cycleIntervalMs = 30L,
        )
        coordinator.setActiveNotificationKeysProvider { setOf("notif-1") }

        coordinator.triggerAlertForKey("notif-1")
        Thread.sleep(45L)
        assertTrue(player.cycleCount.get() >= 1)

        monitoring.setEnabled(false)
        coordinator.cancelAllAlerts()
        val countAtCancel = player.cycleCount.get()

        Thread.sleep(80L)
        assertEquals(countAtCancel, player.cycleCount.get())
        assertTrue(player.cancelCount.get() >= 1)
    }

    @Test
    fun `loop stops when call becomes active`() {
        val player = FakeAlertPlayer()
        val monitoring = FakeMonitoringStateSource(true)
        val audioState = FakeAudioStateProvider(false)

        val coordinator = AlertCoordinator(
            alertPlayer = player,
            matchUseCase = NotificationMatchUseCase(),
            monitoringStateSource = monitoring,
            audioStateProvider = audioState,
            coordinatorScope = scope,
            cycleIntervalMs = 30L,
        )
        coordinator.setActiveNotificationKeysProvider { setOf("notif-1") }

        coordinator.triggerAlertForKey("notif-1")
        Thread.sleep(45L)
        assertTrue(player.cycleCount.get() >= 1)

        audioState.callActive = true
        Thread.sleep(80L)
        val countAfterCall = player.cycleCount.get()

        Thread.sleep(60L)
        assertEquals(countAfterCall, player.cycleCount.get())
        assertTrue(player.cancelCount.get() >= 1)
    }

    private class FakeAlertPlayer : AlertPlayer {
        val cycleCount = AtomicInteger(0)
        val cancelCount = AtomicInteger(0)

        override fun triggerAlertCycle() {
            cycleCount.incrementAndGet()
        }

        override fun cancelAll() {
            cancelCount.incrementAndGet()
        }
    }

    private class FakeMonitoringStateSource(initial: Boolean) : MonitoringStateSource {
        private val state = MutableStateFlow(initial)
        override val isMonitoringEnabled: StateFlow<Boolean> = state

        fun setEnabled(enabled: Boolean) {
            state.value = enabled
        }
    }

    private class FakeAudioStateProvider(
        @Volatile var callActive: Boolean,
    ) : AudioStateProvider {
        override fun isCallOrCommunicationActive(): Boolean = callActive
    }
}
