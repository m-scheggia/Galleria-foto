package it.rullino.galleria.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { System, Light, Dark }

/** Impostazioni lette dall'interfaccia. I valori predefiniti sono provvisori (fase 12). */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.Dark,
    val dynamicColors: Boolean = false,
    val hapticsEnabled: Boolean = true,
    /** Benvenuto e richiesta di accesso già mostrati: gli avvii successivi aprono Foto. */
    val onboardingDone: Boolean = false,
)

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.ThemeMode]
                ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
                ?: AppSettings().themeMode,
            dynamicColors = prefs[Keys.DynamicColors] ?: AppSettings().dynamicColors,
            hapticsEnabled = prefs[Keys.Haptics] ?: AppSettings().hapticsEnabled,
            onboardingDone = prefs[Keys.OnboardingDone] ?: false,
        )
    }

    suspend fun setOnboardingDone() {
        dataStore.edit { it[Keys.OnboardingDone] = true }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.ThemeMode] = mode.name }
    }

    suspend fun setDynamicColors(enabled: Boolean) {
        dataStore.edit { it[Keys.DynamicColors] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.Haptics] = enabled }
    }

    private object Keys {
        val ThemeMode = stringPreferencesKey("theme_mode")
        val DynamicColors = booleanPreferencesKey("dynamic_colors")
        val Haptics = booleanPreferencesKey("haptics")
        val OnboardingDone = booleanPreferencesKey("onboarding_done")
    }
}
