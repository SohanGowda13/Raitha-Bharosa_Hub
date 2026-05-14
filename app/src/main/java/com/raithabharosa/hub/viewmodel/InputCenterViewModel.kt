package com.raithabharosa.hub.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raithabharosa.hub.data.AppContainer
import com.raithabharosa.hub.data.model.calculateSowingInsight
import com.raithabharosa.hub.data.repository.FirebaseSyncRepository
import com.raithabharosa.hub.data.repository.SoilRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InputCenterUiState(
    val nitrogen: Int = 50,
    val phosphorus: Int = 40,
    val potassium: Int = 60,
    val moistureLevel: Int? = null,
    val isSaving: Boolean = false,
    val lastSavedAt: Long? = null,
)

class InputCenterViewModel(
    private val soilRepository: SoilRepository,
    private val firebaseSyncRepository: FirebaseSyncRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(InputCenterUiState())
    val uiState: StateFlow<InputCenterUiState> = _uiState.asStateFlow()
    private var draftSyncJob: Job? = null

    fun updateNitrogen(value: Int) {
        _uiState.update { it.copy(nitrogen = value) }
        scheduleDraftSync()
    }

    fun updatePhosphorus(value: Int) {
        _uiState.update { it.copy(phosphorus = value) }
        scheduleDraftSync()
    }

    fun updatePotassium(value: Int) {
        _uiState.update { it.copy(potassium = value) }
        scheduleDraftSync()
    }

    fun readFieldMoisture() {
        val reading = soilRepository.generateCurrentStatus()
        _uiState.update { it.copy(moistureLevel = reading.moistureLevel) }
        scheduleDraftSync()
    }

    fun saveLog() {
        val state = uiState.value
        val moisture = state.moistureLevel ?: soilRepository.generateCurrentStatus().moistureLevel

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            soilRepository.saveManualLog(
                moistureLevel = moisture,
                nitrogen = state.nitrogen,
                phosphorus = state.phosphorus,
                potassium = state.potassium,
            )
            pushFieldDataToFirebase(
                moisture = moisture,
                nitrogen = state.nitrogen,
                phosphorus = state.phosphorus,
                potassium = state.potassium,
            )
            _uiState.update {
                it.copy(
                    isSaving = false,
                    moistureLevel = moisture,
                    lastSavedAt = System.currentTimeMillis(),
                )
            }
        }
    }

    private fun scheduleDraftSync() {
        draftSyncJob?.cancel()
        draftSyncJob = viewModelScope.launch {
            delay(350)
            val state = uiState.value
            val moisture = state.moistureLevel ?: 0
            pushFieldDataToFirebase(
                moisture = moisture,
                nitrogen = state.nitrogen,
                phosphorus = state.phosphorus,
                potassium = state.potassium,
            )
        }
    }

    private suspend fun pushFieldDataToFirebase(
        moisture: Int,
        nitrogen: Int,
        phosphorus: Int,
        potassium: Int,
    ) {
        val sowingIndex = calculateSowingInsight(
            moistureLevel = moisture.takeIf { it > 0 } ?: 27,
            humidity = 68,
        ).score
        firebaseSyncRepository.updateSoilData(
            moisture = moisture.toFloat(),
            npk = mapOf(
                "nitrogen" to nitrogen,
                "phosphorus" to phosphorus,
                "potassium" to potassium,
            ),
            sowingIndex = sowingIndex,
        )
    }

    companion object {
        fun factory(appContainer: AppContainer) = viewModelFactory {
            initializer {
                InputCenterViewModel(
                    soilRepository = appContainer.soilRepository,
                    firebaseSyncRepository = appContainer.firebaseSyncRepository,
                )
            }
        }
    }
}
