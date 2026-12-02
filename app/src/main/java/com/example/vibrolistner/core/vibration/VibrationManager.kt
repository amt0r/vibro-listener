package com.example.vibrolistner.core.vibration

import android.content.Context
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages device vibration using Android 16's VibratorManager API.
 * Uses VibrationAttributes.USAGE_ALARM to bypass silent mode and DND restrictions.
 */
@Singleton
class VibrationManager @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val vibrator = (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager)
        .defaultVibrator

    private val alarmAttributes = VibrationAttributes.Builder()
        .setUsage(VibrationAttributes.USAGE_ALARM)
        .build()

    // Single 2000ms vibration pulse per alert cycle; repetition is controlled by AlertCoordinator.
    private val singlePulseEffect = VibrationEffect.createOneShot(
        2000L,
        VibrationEffect.DEFAULT_AMPLITUDE,
    )

    /**
     * Triggers a single vibration pulse using ALARM usage
     * to bypass silent mode restrictions.
     */
    fun vibrateOnce() {
        vibrator.vibrate(singlePulseEffect, alarmAttributes)
    }

    /**
     * Cancels any ongoing vibration.
     */
    fun cancel() {
        vibrator.cancel()
    }
}
