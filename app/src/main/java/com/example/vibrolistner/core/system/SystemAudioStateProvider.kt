package com.example.vibrolistner.core.system

import android.content.Context
import com.example.vibrolistner.core.alert.AudioStateProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemAudioStateProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : AudioStateProvider {
    override fun isCallOrCommunicationActive(): Boolean {
        return SystemStatusHelper.isCallOrCommunicationActive(context)
    }
}
