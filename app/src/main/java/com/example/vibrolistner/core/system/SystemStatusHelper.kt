package com.example.vibrolistner.core.system

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.os.PowerManager
import android.provider.Settings
import com.example.vibrolistner.service.KeywordNotificationListenerService

/**
 * Provides system-level checks for permissions and audio/call state.
 */
object SystemStatusHelper {

    /** Checks if this app's NotificationListenerService is enabled in system settings. */
    fun isNotificationListenerEnabled(context: Context): Boolean {
        val componentName = ComponentName(context, KeywordNotificationListenerService::class.java)
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ) ?: return false
        return enabledListeners.contains(componentName.flattenToString())
    }

    /** Checks if the app is ignoring battery optimizations. */
    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Checks if the device is currently in a phone/VoIP call or ringing,
     * independent of language or specific calling app.
     */
    fun isCallOrCommunicationActive(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return when (audioManager.mode) {
            AudioManager.MODE_IN_CALL,
            AudioManager.MODE_IN_COMMUNICATION,
            AudioManager.MODE_RINGTONE -> true
            else -> false
        }
    }
}
