package it.locale.galleria.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

enum class ThemeMode { System, Light, Dark }

/** Impostazioni salvate in locale, osservabili da Compose. */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("impostazioni", Context.MODE_PRIVATE)

    private var _theme by mutableStateOf(
        ThemeMode.entries.getOrElse(prefs.getInt("tema", 0)) { ThemeMode.System },
    )
    var themeMode: ThemeMode
        get() = _theme
        set(value) {
            _theme = value
            prefs.edit { putInt("tema", value.ordinal) }
        }

    private var _dynamic by mutableStateOf(prefs.getBoolean("colori_dinamici", true))
    var dynamicColor: Boolean
        get() = _dynamic
        set(value) {
            _dynamic = value
            prefs.edit { putBoolean("colori_dinamici", value) }
        }

    private var _haptics by mutableStateOf(prefs.getBoolean("aptica", true))
    var haptics: Boolean
        get() = _haptics
        set(value) {
            _haptics = value
            prefs.edit { putBoolean("aptica", value) }
        }

    private var _columns by mutableIntStateOf(prefs.getInt("colonne", 4))
    var gridColumns: Int
        get() = _columns
        set(value) {
            _columns = value
            prefs.edit { putInt("colonne", value) }
        }

    private var _manageHintDismissed by mutableStateOf(prefs.getBoolean("hint_gestione", false))
    var manageMediaHintDismissed: Boolean
        get() = _manageHintDismissed
        set(value) {
            _manageHintDismissed = value
            prefs.edit { putBoolean("hint_gestione", value) }
        }

    private var _samsungHintDismissed by mutableStateOf(prefs.getBoolean("hint_cestino_samsung", false))
    var samsungTrashHintDismissed: Boolean
        get() = _samsungHintDismissed
        set(value) {
            _samsungHintDismissed = value
            prefs.edit { putBoolean("hint_cestino_samsung", value) }
        }

    /** «Nascondi» è già riuscito una volta: la spiegazione non serve più. */
    var hideLearned: Boolean
        get() = prefs.getBoolean("nascondi_imparato", false)
        set(value) = prefs.edit { putBoolean("nascondi_imparato", value) }

    private var _emptyAlbums by mutableStateOf(prefs.getStringSet("album_vuoti", null)?.toSet().orEmpty())

    /** Percorsi degli album creati qui e ancora vuoti; escono dall'elenco appena ricevono una foto. */
    var emptyAlbums: Set<String>
        get() = _emptyAlbums
        set(value) {
            if (value == _emptyAlbums) return
            _emptyAlbums = value
            prefs.edit { putStringSet("album_vuoti", value) }
        }

    companion object {
        const val MIN_COLUMNS = 2
        const val MAX_COLUMNS = 7
    }
}
