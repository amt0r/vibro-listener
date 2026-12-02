package com.example.vibrolistner.core.alert

import android.service.notification.StatusBarNotification
import com.example.vibrolistner.core.data.MonitoringStateSource
import com.example.vibrolistner.core.domain.NotificationMatchUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes

@Singleton
class AlertCoordinator internal constructor(
    private val alertPlayer: AlertPlayer,
    private val matchUseCase: NotificationMatchUseCase,
    private val monitoringStateSource: MonitoringStateSource,
    private val audioStateProvider: AudioStateProvider,
    private val coordinatorScope: CoroutineScope,
    private val cycleIntervalMs: Long = DEFAULT_CYCLE_INTERVAL_MS,
) {
    @Inject
    constructor(
        alertPlayer: AlertPlayer,
        matchUseCase: NotificationMatchUseCase,
        monitoringStateSource: MonitoringStateSource,
        audioStateProvider: AudioStateProvider,
    ) : this(
        alertPlayer = alertPlayer,
        matchUseCase = matchUseCase,
        monitoringStateSource = monitoringStateSource,
        audioStateProvider = audioStateProvider,
        coordinatorScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        cycleIntervalMs = DEFAULT_CYCLE_INTERVAL_MS,
    )

    private val activeAlertKeys = ConcurrentHashMap.newKeySet<String>()
    private val evaluatingKeys = ConcurrentHashMap.newKeySet<String>()
    private val loopLock = Any()

    @Volatile
    private var loopJob: Job? = null

    @Volatile
    private var activeNotificationKeysProvider: (() -> Set<String>?)? = null

    /**
     * Registers a provider that returns the currently visible notification keys
     * in the system shade, or null if the listener is not currently connected.
     */
    fun setActiveNotificationKeysProvider(provider: (() -> Set<String>?)?) {
        activeNotificationKeysProvider = provider
    }

    /**
     * Evaluates a notification against the current keywords.
     * If eligible and matched, starts the coordinated hardware alert loop.
     */
    fun evaluateNotification(sbn: StatusBarNotification, keywords: List<String>) {
        if (!monitoringStateSource.isMonitoringEnabled.value) return
        if (keywords.isEmpty()) return
        if (!matchUseCase.isEligibleForAlert(sbn)) return

        val notificationKey = sbn.key
        if (activeAlertKeys.contains(notificationKey) || !evaluatingKeys.add(notificationKey)) {
            return
        }

        coordinatorScope.launch {
            try {
                val matched = matchUseCase(sbn, keywords)
                if (matched &&
                    evaluatingKeys.contains(notificationKey) &&
                    monitoringStateSource.isMonitoringEnabled.value &&
                    !audioStateProvider.isCallOrCommunicationActive()
                ) {
                    triggerAlertForKey(notificationKey)
                }
            } finally {
                evaluatingKeys.remove(notificationKey)
            }
        }
    }

    internal fun triggerAlertForKey(notificationKey: String) {
        if (!monitoringStateSource.isMonitoringEnabled.value) return
        activeAlertKeys.add(notificationKey)
        ensureAlertLoopRunning()
    }

    /**
     * Stops the alert for a specific notification.
     */
    fun stopAlertFor(notificationKey: String) {
        evaluatingKeys.remove(notificationKey)
        activeAlertKeys.remove(notificationKey)

        if (activeAlertKeys.isEmpty()) {
            stopAlertLoop()
        }
    }

    /**
     * Immediately stops all active alerts and clears pending evaluations.
     */
    fun cancelAllAlerts() {
        evaluatingKeys.clear()
        activeAlertKeys.clear()
        stopAlertLoop()
    }

    private fun ensureAlertLoopRunning() {
        synchronized(loopLock) {
            if (loopJob?.isActive == true) return

            loopJob = coordinatorScope.launch {
                try {
                    withTimeoutOrNull(MAX_ALERT_DURATION) {
                        while (isActive) {
                            if (!shouldContinueAlerting()) {
                                break
                            }
                            alertPlayer.triggerAlertCycle()
                            delay(cycleIntervalMs)
                        }
                    }
                } finally {
                    activeAlertKeys.clear()
                    alertPlayer.cancelAll()
                    synchronized(loopLock) {
                        loopJob = null
                    }
                }
            }
        }
    }

    /**
     * Verifies before each cycle that monitoring is enabled, no call is active,
     * and at least one triggering notification still exists in the system shade.
     */
    private fun shouldContinueAlerting(): Boolean {
        if (!monitoringStateSource.isMonitoringEnabled.value) {
            return false
        }
        if (audioStateProvider.isCallOrCommunicationActive()) {
            return false
        }

        val currentShadeKeys = activeNotificationKeysProvider?.invoke()
        if (currentShadeKeys != null) {
            activeAlertKeys.retainAll(currentShadeKeys)
        }

        return activeAlertKeys.isNotEmpty()
    }

    private fun stopAlertLoop() {
        synchronized(loopLock) {
            loopJob?.cancel()
            loopJob = null
        }
        alertPlayer.cancelAll()
    }

    private companion object {
        const val DEFAULT_CYCLE_INTERVAL_MS = 6_000L
        val MAX_ALERT_DURATION = 5.minutes
    }
}
