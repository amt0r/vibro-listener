package com.example.vibrolistner.core.di

import com.example.vibrolistner.core.alert.AlertManager
import com.example.vibrolistner.core.alert.AlertPlayer
import com.example.vibrolistner.core.alert.AudioStateProvider
import com.example.vibrolistner.core.data.MonitoringPreferencesRepository
import com.example.vibrolistner.core.data.MonitoringStateSource
import com.example.vibrolistner.core.system.SystemAudioStateProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VibrationModule {

    @Binds
    @Singleton
    abstract fun bindAlertPlayer(impl: AlertManager): AlertPlayer

    @Binds
    @Singleton
    abstract fun bindAudioStateProvider(impl: SystemAudioStateProvider): AudioStateProvider

    @Binds
    @Singleton
    abstract fun bindMonitoringStateSource(impl: MonitoringPreferencesRepository): MonitoringStateSource
}
