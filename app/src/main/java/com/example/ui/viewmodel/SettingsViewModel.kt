package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.preferences.UserSettings
import com.example.data.preferences.UserSettingsRepository
import com.example.model.AppLanguage
import com.example.model.GroupMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: UserSettingsRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings()
        )

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setDefaultGroupMode(mode: GroupMode) {
        viewModelScope.launch { repository.setDefaultGroupMode(mode) }
    }

    fun setDefaultCountdownSeconds(seconds: Int) {
        viewModelScope.launch { repository.setDefaultCountdownSeconds(seconds) }
    }

    fun setAutoGroupTimerBoost(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoGroupTimerBoost(enabled) }
    }

    fun setScreenFlashDefault(enabled: Boolean) {
        viewModelScope.launch { repository.setScreenFlashDefault(enabled) }
    }

    fun setEventTitle(title: String) {
        viewModelScope.launch { repository.setEventTitle(title) }
    }

    companion object {
        fun provideFactory(repository: UserSettingsRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { SettingsViewModel(repository) }
            }
    }
}
