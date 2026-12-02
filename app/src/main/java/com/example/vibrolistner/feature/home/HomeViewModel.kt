package com.example.vibrolistner.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vibrolistner.core.alert.AlertCoordinator
import com.example.vibrolistner.core.data.KeywordRepository
import com.example.vibrolistner.core.data.MonitoringPreferencesRepository
import com.example.vibrolistner.core.database.KeywordEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val keywords: List<KeywordEntity> = emptyList(),
    val isMonitoringEnabled: Boolean = true,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val keywordRepository: KeywordRepository,
    private val monitoringPreferencesRepository: MonitoringPreferencesRepository,
    private val alertCoordinator: AlertCoordinator,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        keywordRepository.getAllKeywords(),
        monitoringPreferencesRepository.isMonitoringEnabled,
    ) { keywords, isMonitoringEnabled ->
        HomeUiState(
            keywords = keywords,
            isMonitoringEnabled = isMonitoringEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(
            isMonitoringEnabled = monitoringPreferencesRepository.isMonitoringEnabled.value,
        ),
    )

    fun setMonitoringEnabled(enabled: Boolean) {
        monitoringPreferencesRepository.setMonitoringEnabled(enabled)
        if (!enabled) {
            alertCoordinator.cancelAllAlerts()
        }
    }

    fun deleteKeyword(keyword: KeywordEntity) {
        viewModelScope.launch {
            keywordRepository.deleteKeyword(keyword)
        }
    }
}
