package com.example.vibrolistner.service

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.vibrolistner.core.alert.AlertCoordinator
import com.example.vibrolistner.core.data.KeywordRepository
import com.example.vibrolistner.core.data.MonitoringPreferencesRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

/**
 * Listens for system notifications and delegates them to the AlertCoordinator.
 * Acts purely as a framework boundary (Clean Architecture).
 */
class KeywordNotificationListenerService : NotificationListenerService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ServiceEntryPoint {
        fun keywordRepository(): KeywordRepository
        fun monitoringPreferencesRepository(): MonitoringPreferencesRepository
        fun alertCoordinator(): AlertCoordinator
    }

    private lateinit var repository: KeywordRepository
    private lateinit var monitoringPreferencesRepository: MonitoringPreferencesRepository
    private lateinit var alertCoordinator: AlertCoordinator

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var currentKeywords: List<String> = emptyList()

    @Volatile
    private var isMonitoringEnabled: Boolean = true

    @Volatile
    private var isListenerBound: Boolean = false

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            ServiceEntryPoint::class.java,
        )
        repository = entryPoint.keywordRepository()
        monitoringPreferencesRepository = entryPoint.monitoringPreferencesRepository()
        alertCoordinator = entryPoint.alertCoordinator()

        alertCoordinator.setActiveNotificationKeysProvider { getSafeActiveNotificationKeys() }

        serviceScope.launch {
            monitoringPreferencesRepository.isMonitoringEnabled
                .flatMapLatest { enabled ->
                    isMonitoringEnabled = enabled
                    if (enabled) {
                        repository.getAllKeywords()
                    } else {
                        currentKeywords = emptyList()
                        alertCoordinator.cancelAllAlerts()
                        emptyFlow()
                    }
                }
                .collectLatest { keywords ->
                    currentKeywords = keywords.map { it.keyword.lowercase() }
                }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isListenerBound = true
        if (!isMonitoringEnabled) return

        val keywords = currentKeywords
        if (keywords.isNotEmpty()) {
            try {
                activeNotifications?.forEach { sbn ->
                    alertCoordinator.evaluateNotification(sbn, keywords)
                }
            } catch (_: Exception) {
                // Ignore if system temporarily denies access during bind transition
            }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        isListenerBound = false
        requestRebind(ComponentName(this, KeywordNotificationListenerService::class.java))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isMonitoringEnabled) return
        alertCoordinator.evaluateNotification(sbn, currentKeywords)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (!isMonitoringEnabled) return
        alertCoordinator.stopAlertFor(sbn.key)
    }

    override fun onDestroy() {
        super.onDestroy()
        isListenerBound = false
        alertCoordinator.setActiveNotificationKeysProvider(null)
        serviceScope.cancel()
    }

    private fun getSafeActiveNotificationKeys(): Set<String>? {
        if (!isListenerBound) return null
        return try {
            activeNotifications?.map { it.key }?.toSet()
        } catch (_: Exception) {
            null
        }
    }
}
