package com.farmbook.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.domain.repository.UserPreferences
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MainAppUiState(val isReady: Boolean = false, val preferences: UserPreferences = UserPreferences())

@HiltViewModel
class MainViewModel @Inject constructor(preferencesRepository: UserPreferencesRepository) : ViewModel() {
    val uiState: StateFlow<MainAppUiState> = preferencesRepository.preferences
        .map { MainAppUiState(isReady = true, preferences = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainAppUiState(isReady = false)
        )
}
