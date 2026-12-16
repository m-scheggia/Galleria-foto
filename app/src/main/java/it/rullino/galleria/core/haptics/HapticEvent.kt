package it.rullino.galleria.core.haptics

import androidx.annotation.StringRes
import it.rullino.galleria.R

/** Eventi aptici dell'app (DESIGN.md § Aptica). L'etichetta serve alla schermata di debug. */
enum class HapticEvent(@param:StringRes val label: Int) {
    VaultUnlock(R.string.haptic_vault_unlock),
    VaultLock(R.string.haptic_vault_lock),
    PinDigit(R.string.haptic_pin_digit),
    PinWrong(R.string.haptic_pin_wrong),
    FavoriteOn(R.string.haptic_favorite_on),
    LongPress(R.string.haptic_long_press),
    DragSelectStep(R.string.haptic_drag_select),
    GridColumnsChange(R.string.haptic_grid_columns),
    MonthChange(R.string.haptic_month_change),
    SliderStep(R.string.haptic_slider_step),
    SliderZero(R.string.haptic_slider_zero),
    ClipSplit(R.string.haptic_clip_split),
    TrimSnap(R.string.haptic_trim_snap),
    CleanupDone(R.string.haptic_cleanup_done),
    ToggleOn(R.string.haptic_toggle_on),
    ToggleOff(R.string.haptic_toggle_off),
}
