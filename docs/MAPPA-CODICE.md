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
- `app/src/main/AndroidManifest.xml` — `VIBRATE` e permessi foto/video, niente backup, back predittivo, Activity unica.
- `res/xml/data_extraction_rules.xml` — esclude tutto da backup e trasferimento.
- `res/values/strings.xml` — tutti i testi in italiano.
- `res/values/themes.xml`, `res/values/colors.xml` — tema della finestra (sfondo prima di Compose), colori dell'icona.
- `res/font/roboto_flex.ttf` — Roboto Flex variabile (licenza in `docs/licenze/`).
- `res/drawable/ic_*.xml` — icone vettoriali (tab, cerca, indietro, altro, impostazioni, benvenuto, accesso) e primo piano dell'icona app.
- `res/mipmap-anydpi/ic_launcher.xml` — icona adattiva provvisoria.

## App
- `…/RullinoApp.kt` — `Application` Hilt.
- `…/MainActivity.kt` — edge-to-edge, legge le impostazioni, applica tema, `LocalHaptics` e `LocalReducedMotion`, mostra `AppRoot`.
- `…/MainViewModel.kt` — espone `AppSettings` da DataStore.

## ui
- `…/ui/AppRoot.kt` — radice: NavHost, barra di navigazione (scivola fuori nelle schermate interne), snackbar condivisa, navigazione tra tab.
- `…/ui/theme/Color.kt` — schemi «Rullino» scuro/chiaro, schema viola della cartella privata, colori extra.
- `…/ui/theme/Type.kt` — tipografia Roboto Flex (peso/larghezza per ruolo).
- `…/ui/theme/Shapes.kt` — angoli M3 e dimensioni fisse (`RullinoDimens`).
- `…/ui/theme/Theme.kt` — `RullinoTheme` (dinamico opzionale, `MotionScheme.expressive()`), `PrivateFolderTheme`.
- `…/ui/nav/Routes.kt` — rotte tipizzate di tutte le schermate, enum `TopLevelTab`.
- `…/ui/nav/NavTransitions.kt` — fade through tra tab, asse condiviso X altrove, transizioni del gesto «indietro» predittivo, varianti a movimento ridotto.
- `…/ui/nav/SharedTransitions.kt` — scope delle transizioni condivise, `SharedKeys`, `containerTransform()`.
- `…/ui/nav/AppNavHost.kt` — NavHost con tutte le destinazioni (molte segnaposto), Debug solo in debug.
- `…/ui/components/MainNavBar.kt` — `ShortNavigationBar` delle tre tab + FAB Cerca; `BottomBarSpace`.
- `…/ui/components/TabPage.kt` — pagina di una tab: titolo grande, top bar che compare scorrendo, spazio per la barra.
- `…/ui/components/TopBars.kt` — `TopBarAction`, `OverflowMenu` (⋮ con menu Expressive), `InnerPage` (schermate interne con «indietro»).
- `…/ui/components/UndoSnackbar.kt` — `LocalSnackbarHostState`, `showUndo()`, host con stile.
- `…/ui/components/ShapeArt.kt` — illustrazioni di `MaterialShapes` scalate dal prototipo, `PopInShape` con ingresso a cascata.
- `…/ui/components/MediaThumbnail.kt` — miniatura di una foto/video con caricamento asincrono.
- `…/ui/components/MediaAccessRequest.kt` — richiesta del permesso foto/video e apertura delle impostazioni di sistema.

## core
- `…/core/haptics/HapticEvent.kt` — elenco eventi aptici con etichetta.
- `…/core/haptics/Haptics.kt` — `Haptics.perform(evento)`, composizioni con controllo primitive, `LocalHaptics`.
- `…/core/motion/ReducedMotion.kt` — `LocalReducedMotion` letto da «Rimuovi animazioni» (`ANIMATOR_DURATION_SCALE`).

## data
- `…/data/settings/SettingsRepository.kt` — `AppSettings`, `ThemeMode`, lettura/scrittura DataStore.
- `…/data/settings/SettingsModule.kt` — Hilt: DataStore «impostazioni».
- `…/data/media/MediaItem.kt` — modello di una foto/video di MediaStore.
- `…/data/media/MediaStoreQueries.kt` — proiezioni, ordinamento e lettura dei cursori di MediaStore.
- `…/data/media/MediaPagingSource.kt` — paging della griglia da MediaStore.
- `…/data/media/MediaRepository.kt` — flusso paginato, conteggio, osservazione dei cambi.
- `…/data/media/MediaAccess.kt` — stato del permesso (completo, parziale, negato), `MediaPermissions`.
- `…/data/media/MediaIndexer.kt` — indicizzazione iniziale con avanzamento.

## feature
- `…/feature/welcome/WelcomeScreen.kt` — Benvenuto (primo avvio): titolo, promesse, «Inizia».
- `…/feature/welcome/WelcomeArt.kt` — illustrazione di forme del Benvenuto.
- `…/feature/access/AccessDeniedScreen.kt` — schermata «Non vedo ancora le tue foto» con la richiesta di permesso.
- `…/feature/access/AccessDeniedContent.kt` — contenuto di Accesso negato (riusato nella tab Foto).
- `…/feature/access/AccessDeniedViewModel.kt` — ricontrolla il permesso al ritorno dalle impostazioni.
- `…/feature/indexing/IndexingScreen.kt` — indicizzazione: container transform da «Inizia», griglia scheletro, pannello.
- `…/feature/indexing/IndexingPanel.kt` — pannello con indicatore, contatore e «Sfoglia intanto».
- `…/feature/indexing/SkeletonGrid.kt` — griglia scheletro durante l'indicizzazione.
- `…/feature/indexing/IndexingViewModel.kt` — avvia l'indicizzazione ed espone l'avanzamento.
- `…/feature/photos/PhotosScreen.kt` — tab Foto: griglia paginata per giorno, menu ⋮.
- `…/feature/photos/PhotosGridParts.kt` — intestazioni di giorno, avviso di accesso parziale, celle.
- `…/feature/photos/PhotosViewModel.kt` — media paginati e stato del permesso.
- `…/feature/albums/AlbumsScreen.kt` — tab Album (segnaposto).
- `…/feature/memories/MemoriesScreen.kt` — tab Ricordi (segnaposto).
- `…/feature/placeholder/PlaceholderScreen.kt` — schermata interna provvisoria (`InnerPage`).
- `…/feature/debug/DebugScreen.kt` — solo debug: tema, colori dinamici, snackbar, ogni evento aptico.
- `…/feature/debug/DebugViewModel.kt` — scrive le impostazioni in DataStore.
