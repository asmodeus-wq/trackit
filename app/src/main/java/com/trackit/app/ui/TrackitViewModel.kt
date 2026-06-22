package com.trackit.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trackit.app.core.sync.DriveSyncManager
import com.trackit.app.data.repository.PreferencesRepository
import com.trackit.app.data.repository.TrackitRepository
import com.trackit.app.domain.model.InsightSummary
import com.trackit.app.domain.model.TrackitEntry
import com.trackit.app.domain.model.TrackitPreferences
import com.trackit.app.domain.model.TrackitProject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackitUiState(
    val entries: List<TrackitEntry> = emptyList(),
    val projects: List<TrackitProject> = emptyList(),
    val insights: InsightSummary = InsightSummary(0, 0, 0, 0, 0, null, 0),
    val preferences: TrackitPreferences = TrackitPreferences(),
    val message: String? = null,
    val isBusy: Boolean = false
)

@HiltViewModel
class TrackitViewModel @Inject constructor(
    private val repository: TrackitRepository,
    private val preferencesRepository: PreferencesRepository,
    private val driveSyncManager: DriveSyncManager
) : ViewModel() {
    val uiState: StateFlow<TrackitUiState> = combine(
        repository.entries,
        repository.projects,
        repository.insights
    ) { entries, projects, insights ->
        TrackitUiState(entries = entries, projects = projects, insights = insights, preferences = preferencesRepository.snapshot())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrackitUiState())

    fun quickAdd(minutes: Int, projectId: String?) = viewModelScope.launch {
        repository.addQuickEntry(minutes, projectId)
    }

    fun addProject(name: String, area: String, goalMinutes: Int) = viewModelScope.launch {
        repository.saveProject(name, area, goalMinutes)
    }

    fun addReflection(body: String, area: String) = viewModelScope.launch {
        repository.saveReflection(body, area)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        preferencesRepository.update { it.copy(biometricEnabled = enabled) }
    }

    fun backup(email: String) = viewModelScope.launch {
        driveSyncManager.backupToDrive(email)
    }

    fun restore(email: String) = viewModelScope.launch {
        driveSyncManager.restoreFromDrive(email, replace = false)
    }

    fun disconnectDrive() {
        driveSyncManager.disconnect()
    }
}
