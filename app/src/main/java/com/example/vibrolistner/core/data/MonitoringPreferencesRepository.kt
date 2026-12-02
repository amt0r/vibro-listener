package com.example.vibrolistner.core.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Read-only source of whether background notification monitoring is enabled.
 */
interface MonitoringStateSource {
    val isMonitoringEnabled: StateFlow<Boolean>
}

/**
 * Persists and exposes whether background notification monitoring is enabled.
 */
@Singleton
class MonitoringPreferencesRepository @Inject constructor(
    @ApplicationContext context: Context,
) : MonitoringStateSource {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isMonitoringEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_MONITORING_ENABLED, true),
    )
    override val isMonitoringEnabled: StateFlow<Boolean> = _isMonitoringEnabled.asStateFlow()

    fun setMonitoringEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_MONITORING_ENABLED, enabled) }
        _isMonitoringEnabled.value = enabled
    }

    private companion object {
        const val PREFS_NAME = "vibro_listener_prefs"
        const val KEY_MONITORING_ENABLED = "monitoring_enabled"
    }
}
