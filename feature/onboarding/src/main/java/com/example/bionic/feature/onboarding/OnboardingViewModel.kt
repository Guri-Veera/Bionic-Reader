package com.example.bionic.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bionic.core.model.ReaderTheme
import com.example.bionic.core.model.ReadingSettings
import com.example.bionic.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<ReadingSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReadingSettings())

    fun updateIntensity(intensity: Float) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(bionicIntensity = intensity) }
        }
    }

    fun updateTheme(theme: ReaderTheme) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(readerTheme = theme) }
        }
    }

    fun updateFontSize(sizeSp: Float) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(fontSizeSp = sizeSp) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.update { it.copy(onboardingCompleted = true) }
        }
    }
}
