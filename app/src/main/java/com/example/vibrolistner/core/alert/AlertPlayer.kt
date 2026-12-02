package com.example.vibrolistner.core.alert

/**
 * Abstraction for hardware alert playback (sound, vibration, screen wake).
 */
interface AlertPlayer {
    fun triggerAlertCycle()
    fun cancelAll()
}

/**
 * Abstraction for checking whether the device is currently in a call or voice communication.
 */
interface AudioStateProvider {
    fun isCallOrCommunicationActive(): Boolean
}
