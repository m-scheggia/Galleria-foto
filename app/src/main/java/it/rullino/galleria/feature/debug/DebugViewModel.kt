package it.rullino.galleria.feature.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import it.rullino.galleria.data.settings.AppSettings
import it.rullino.galleria.data.settings.SettingsRepository
import it.rullino.galleria.data.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Schermata di debug: scrive in DataStore per provare tema, colori dinamici e aptica. */
@HiltViewModel
class DebugViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {
    val state: StateFlow<AppSettings> = settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setDynamicColors(enabled: Boolean) {
        viewModelScope.launch { settings.setDynamicColors(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { settings.setHapticsEnabled(enabled) }
    }
}
