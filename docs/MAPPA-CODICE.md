# Mappa del codice

Una riga per file: `percorso` — cosa contiene. Aggiornata a ogni `/chiudi-fase`. Serve a trovare le cose senza esplorare le cartelle.

Radice dei sorgenti: `app/src/main/java/it/rullino/galleria/` (abbreviata in `…/`).

## Build
- `settings.gradle.kts` — repository e modulo `:app`.
- `build.gradle.kts` — plugin dichiarati (apply false).
- `gradle/libs.versions.toml` — version catalog: tutte le versioni.
- `gradle.properties` — opzioni Gradle/AndroidX.
- `app/build.gradle.kts` — configurazione Android, opt-in Expressive, dipendenze, **controllo «niente INTERNET» sul manifest unito**.
- `app/proguard-rules.pro` — regole R8 (vuote per ora).

## Manifest e risorse
- `app/src/main/AndroidManifest.xml` — solo `VIBRATE`, niente backup, back predittivo, Activity unica.
- `res/xml/data_extraction_rules.xml` — esclude tutto da backup e trasferimento.
- `res/values/strings.xml` — tutti i testi in italiano.
- `res/values/themes.xml`, `res/values/colors.xml` — tema della finestra (sfondo prima di Compose), colori dell'icona.
- `res/font/roboto_flex.ttf` — Roboto Flex variabile (licenza in `docs/licenze/`).
- `res/drawable/ic_*.xml` — icone vettoriali (foto, album, ricordi, cerca, indietro, altro) e primo piano dell'icona app.
- `res/mipmap-anydpi/ic_launcher.xml` — icona adattiva provvisoria.

## App
- `…/RullinoApp.kt` — `Application` Hilt.
- `…/MainActivity.kt` — edge-to-edge, legge le impostazioni, applica tema e `LocalHaptics`, mostra `AppRoot`.
- `…/MainViewModel.kt` — espone `AppSettings` da DataStore.

## ui
- `…/ui/AppRoot.kt` — radice: NavHost, barra flottante (solo sulle tab), snackbar condivisa, navigazione tra tab.
- `…/ui/theme/Color.kt` — schemi «Rullino» scuro/chiaro, schema viola della cartella privata, colori extra.
- `…/ui/theme/Type.kt` — tipografia Roboto Flex (peso/larghezza per ruolo).
- `…/ui/theme/Shapes.kt` — angoli M3 e dimensioni fisse (`RullinoDimens`).
- `…/ui/theme/Theme.kt` — `RullinoTheme` (dinamico opzionale, `MotionScheme.expressive()`), `PrivateFolderTheme`.
- `…/ui/nav/Routes.kt` — rotte tipizzate di tutte le schermate, enum `TopLevelTab`.
- `…/ui/nav/NavTransitions.kt` — fade through tra tab, asse condiviso X altrove (token del motionScheme).
- `…/ui/nav/AppNavHost.kt` — NavHost con tutte le destinazioni (molte segnaposto), Debug solo in debug.
- `…/ui/components/FloatingNavBar.kt` — barra a pillola con indicatore che scorre + FAB ricerca.
- `…/ui/components/LargeTitle.kt` — `TabPage`, titolo grande, pillola titolo, `isScrolledPastTitle()`.
- `…/ui/components/PillButton.kt` — `TopPillButton` 48 dp con cambio forma Expressive.
- `…/ui/components/UndoSnackbar.kt` — `LocalSnackbarHostState`, `showUndo()`, host con stile.

## core
- `…/core/haptics/HapticEvent.kt` — elenco eventi aptici con etichetta.
- `…/core/haptics/Haptics.kt` — `Haptics.perform(evento)`, composizioni con controllo primitive, `LocalHaptics`.

## data
- `…/data/settings/SettingsRepository.kt` — `AppSettings`, `ThemeMode`, lettura/scrittura DataStore.
- `…/data/settings/SettingsModule.kt` — Hilt: DataStore «impostazioni».

## feature
- `…/feature/photos/PhotosScreen.kt` — tab Foto (griglia segnaposto).
- `…/feature/albums/AlbumsScreen.kt` — tab Album (segnaposto).
- `…/feature/memories/MemoriesScreen.kt` — tab Ricordi (segnaposto).
- `…/feature/placeholder/PlaceholderScreen.kt` — schermata interna provvisoria con «indietro».
- `…/feature/debug/DebugScreen.kt` — solo debug: tema, colori dinamici, snackbar, ogni evento aptico.
- `…/feature/debug/DebugViewModel.kt` — scrive le impostazioni in DataStore.
