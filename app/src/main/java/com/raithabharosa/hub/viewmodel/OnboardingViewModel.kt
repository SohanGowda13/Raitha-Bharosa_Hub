package com.raithabharosa.hub.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.raithabharosa.hub.data.AppContainer
import com.raithabharosa.hub.data.local.FarmerProfile
import com.raithabharosa.hub.data.repository.FirebaseSyncRepository
import com.raithabharosa.hub.data.repository.FarmerRepository
import com.raithabharosa.hub.ui.util.CropCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val farmerName: String = "",
    val selectedCrop: String = CropCatalog.SUGARCANE,
    val selectedLanguageTag: String = "en",
    val isSaving: Boolean = false,
    val showValidationError: Boolean = false,
    val showLoginError: Boolean = false,
) {
    val canContinue: Boolean
        get() = farmerName.isNotBlank()
}

class OnboardingViewModel(
    private val farmerRepository: FarmerRepository,
    private val firebaseSyncRepository: FirebaseSyncRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun updateFarmerName(name: String) {
        _uiState.update {
            it.copy(
                farmerName = name,
                showValidationError = false,
                showLoginError = false,
            )
        }
    }

    fun updateSelectedCrop(crop: String) {
        _uiState.update { it.copy(selectedCrop = crop) }
    }

    fun updateSelectedLanguage(languageTag: String) {
        _uiState.update { it.copy(selectedLanguageTag = languageTag) }
    }

    fun saveProfile() {
        val state = uiState.value
        if (!state.canContinue) {
            _uiState.update { it.copy(showValidationError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            farmerRepository.saveProfile(
                name = state.farmerName,
                primaryCrop = state.selectedCrop,
                languageTag = state.selectedLanguageTag,
            )
            firebaseSyncRepository.syncProfile(
                FarmerProfile(
                    name = state.farmerName.trim(),
                    primaryCrop = state.selectedCrop,
                    languageTag = state.selectedLanguageTag,
                ),
            )
            _uiState.update { it.copy(isSaving = false) }
        }
    }

    fun continueWithGoogleAccount(displayName: String?, email: String?) {
        val accountName = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")?.takeIf { it.isNotBlank() }

        if (accountName == null) {
            _uiState.update { it.copy(showLoginError = true) }
            return
        }

        _uiState.update {
            it.copy(
                farmerName = accountName,
                showValidationError = false,
                showLoginError = false,
            )
        }
        saveProfile()
    }

    fun showGoogleLoginError() {
        _uiState.update { it.copy(showLoginError = true) }
    }

    companion object {
        fun factory(appContainer: AppContainer) = viewModelFactory {
            initializer {
                OnboardingViewModel(
                    farmerRepository = appContainer.farmerRepository,
                    firebaseSyncRepository = appContainer.firebaseSyncRepository,
                )
            }
        }
    }
}
