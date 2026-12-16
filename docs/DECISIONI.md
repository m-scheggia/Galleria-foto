# Decisioni

Una riga per decisione: `data · area · scelta · perché`. Le voci **APERTE** vanno risolte con la persona prima della fase indicata.

## Aperte
- **APERTA (prima della fase 06)** · riconoscimento persone: ML Kit trova i volti ma non li riconosce. Serve un modello di embedding locale e un raggruppamento. Scegliere modello e licenza.
- **APERTA (prima della fase 06)** · mappa offline: il prototipo mostra «Mappa offline · Europa». Opzioni: mappa vettoriale offline inclusa nell'app (pesante), mappa scaricata a parte (incompatibile con «nessun Internet»), oppure niente mappa reale ma solo luoghi raggruppati per città. Scegliere.
- **APERTA (prima della fase 08)** · il PIN della cartella privata: 6 cifre come nel prototipo, e cosa succede se dimenticato (prototipo: verifica con il blocco schermo del sistema).
- **APERTA (prima della fase 12)** · suoni dell'app: file audio brevi da creare (sblocco, blocco, preferito, taglio, pulizia completata).

## Prese
- 2026-12 · motion · schema `MotionScheme.expressive()`; i valori delle molle sono gli stessi del prototipo.
- 2026-12 · piattaforma · `minSdk` 30 per le richieste di sistema di cestino e preferiti.
- 2026-12 · privacy · nessun permesso `INTERNET`, modelli ML solo inclusi nell'app.
- 2026-12-16 · progetto · pacchetto e `applicationId` `it.rullino.galleria` · scelto dalla persona.
- 2026-12-16 · build · AGP 9.5.3 (Kotlin integrato, niente plugin `kotlin-android`), Gradle 9.9.4, JDK 17 · ultime stabili.
- 2026-12-16 · build · Kotlin 2.4.21 e non 2.5.0 · Hilt 2.61 non legge ancora i metadati Kotlin 2.5; passare a 2.5 quando Hilt lo supporta.
- 2026-12-16 · build · `compileSdk` 37.1 (`release(37) { minorApiLevel = 1 }`), `targetSdk` 37 · richiesto da Compose 1.13.
- 2026-12-16 · librerie · Compose BOM 2026.12.00 (material3 1.5.0, ui 1.13.1), navigation-compose 2.10.2, activity-compose 1.13.0, lifecycle 2.11.1, core-ktx 1.19.1, DataStore 1.3.0, Hilt 2.61 + KSP 2.3.15, androidx.hilt 1.4.0 (`hilt-lifecycle-viewmodel-compose`), kotlinx-serialization 1.13.0 · ultime stabili.
- 2026-12-16 · librerie · previste e non ancora aggiunte: Room 2.8.5, Media3 1.11.1 · si aggiungono nella loro fase.
- 2026-12-16 · build · task Gradle che fa fallire la build se `INTERNET` compare nel manifest unito · controllo automatico della regola 1.
- 2026-12-16 · build · Kotlin opt-in globale a `ExperimentalMaterial3ExpressiveApi` e `ExperimentalMaterial3Api` · evita annotazioni ripetute.
- 2026-12-16 · tema · `MaterialExpressiveTheme` con `MotionScheme.expressive()`; ruoli tipografici: displaySmall = titolo pagina, headlineSmall = titolo dialogo/foglio, titleLarge = titolo sezione.
- 2026-12-16 · tema · colori dinamici solo da Android 12 (API 31); su Android 11 restano i colori «Rullino» anche con l'opzione attiva.
- 2026-12-16 · tema · ruoli non in tabella definiti a mano per evitare i viola predefiniti di M3: `secondaryContainer` #4A2C1C/#FFDBC9 (scuro/chiaro), `surfaceDim`/`surfaceBright`.
- 2026-12-16 · tema · «accento testo» (#FFB38A / #9A3E00) è anche `secondary` e in `LocalExtraColors.accentText`.
- 2026-12-16 · font · Roboto Flex variabile da google/fonts (assi GRAD, opsz, slnt, wdth, wght; licenza OFL in `docs/licenze/`).
- 2026-12-16 · icone · vettoriali in `res/drawable` invece di `material-icons-extended` (non più nel BOM e pesante).
- ~~2026-12-16 · navigazione · barra flottante su misura~~ → sostituita (vedi sotto, componenti Expressive).
- 2026-12-16 · design · scelto dalla persona: componenti e regole di layout M3 Expressive prima del prototipo, per coerenza con il sistema; il prototipo resta riferimento di colori, forme e tipografia.
- ~~2026-12-16 · navigazione · barra in basso = `HorizontalFloatingToolbar` con FAB ricerca, che si chiude scorrendo.~~ Sostituita (vedi sotto).
- 2026-12-16 · navigazione · barra in basso = `ShortNavigationBar` + `FloatingActionButton` ricerca sopra a destra, come indica M3 Expressive (toolbar flottanti solo per azioni). Scelta della persona: seguire le regole M3 senza personalizzazioni; risolve scatti e tagli della toolbar.
- 2026-12-16 · navigazione · la barra resta composta e nelle schermate interne scende fuori dallo schermo (spostamento sul piazzamento, *default spatial* + dissolvenza), per non ricreare il componente a ogni ritorno.
- 2026-12-16 · navigazione · barra superiore delle tab = `LargeFlexibleTopAppBar` in `Scaffold` con `exitUntilCollapsedScrollBehavior`; eliminati titolo come primo elemento della lista e «pillola titolo» (anche il tocco per tornare in cima); anche l'indicizzazione usa la stessa barra.
- 2026-12-16 · barre · azioni delle barre superiori = `IconButton` standard con `IconButtonDefaults.shapes()`; eliminato `TopPillButton` (cerchio del prototipo).
- 2026-12-16 · barre · ⋮ apre un menu Expressive; per ora contiene solo «Impostazioni», le altre voci (Cestino, Pulizia, Cartella privata) arrivano nelle loro fasi.
- 2026-12-16 · barre · schermate interne con `InnerPage` (`Scaffold` + `TopAppBar`, freccia indietro in `navigationIcon`); usata da segnaposto e Debug.
- 2026-12-16 · motion · gesto predittivo con `predictivePopEnter/ExitTransition` propri: i predefiniti di NavHost (scaleOut 70% senza dissolvenza) facevano sparire la pagina di colpo.
- 2026-12-16 · motion · solo nel gesto predittivo `tween` lineare da 400 ms (token M3 medium 4) invece delle molle: con le molle la transizione era quasi finita al primo centimetro di gesto e la pagina non seguiva il dito. Eccezione unica alla regola «solo motionScheme».
- 2026-12-16 · motion · nel gesto predittivo la pagina che esce svanisce con `FastOutLinearInEasing` (resta quasi piena durante il trascinamento, sparisce alla conferma): così gesto e freccia «indietro» finiscono entrambi in dissolvenza.
- 2026-12-16 · motion · gesto predittivo uguale da destra e da sinistra (la pagina va sempre verso destra, come l'asse condiviso della freccia «indietro»).
- 2026-12-16 · motion · «Rimuovi animazioni» letto da `Settings.Global.ANIMATOR_DURATION_SCALE == 0` (`core/motion/ReducedMotion.kt`, `LocalReducedMotion`): transizioni solo in dissolvenza, forme del benvenuto senza attese. Le dissolvenze a tempo restano istantanee perché Compose applica la scala 0 a tutto.
- 2026-12-16 · media · ordinamento `COALESCE(datetaken, date_added*1000) DESC, _id DESC` · ordine e giorni devono coincidere: con `datetaken` vuoto un giorno compariva due volte (crash per chiave duplicata).
- 2026-12-16 · navigazione · tab come rotte del NavHost con `saveState`/`restoreState`; fade through tra tab, asse condiviso X (30 dp) altrove.
- 2026-12-16 · aptica · `Haptics` è fornito con `LocalHaptics` (serve una `View`); costanti API 34 con ripiego (SEGMENT_TICK/TOGGLE → CLOCK_TICK, SEGMENT_FREQUENT_TICK → TEXT_HANDLE_MOVE, GESTURE_THRESHOLD_ACTIVATE → CONTEXT_CLICK); composizioni con THUD/LOW_TICK solo da API 31.
- 2026-12-16 · debug · schermata «Debug» (Impostazioni → Aptica e tema) registrata solo con `BuildConfig.DEBUG`.
- 2026-12-16 · build · nessun `local.properties` nel progetto: SDK e JDK passati con `ANDROID_HOME`/`JAVA_HOME`.
- 2026-12-16 · backup · `allowBackup=false`, `fullBackupContent=false` ed esclusione totale in `data_extraction_rules`.
- 2026-12-16 · librerie · Coil 3.7.0 (solo `coil-compose` + `coil-video`, nessun modulo di rete), Paging 3.5.3, ExifInterface 1.4.2 · ultime stabili; Coil 3.7 porta kotlin-stdlib 2.5.0 e compila con Kotlin 2.4.21.
- 2026-12-16 · media · una sola query sulla tabella `Files` (foto + video) con `QUERY_ARG_LIMIT/OFFSET` · lista cronologica unica per paging con placeholder (ordinamento: vedi sotto).
- 2026-12-16 · media · posizione letta dall'EXIF solo su richiesta (`MediaRepository.location`), non nelle pagine · leggere l'EXIF di ogni cella è troppo lento; l'indice dei luoghi arriva in fase 06.
- 2026-12-16 · permessi · `ACCESS_MEDIA_LOCATION` chiesto insieme ai permessi media; dopo un rifiuto definitivo i pulsanti aprono le impostazioni dell'app; «Scegli solo alcune foto» solo da Android 14.
- 2026-12-16 · permessi · accesso parziale: avviso in cima a Foto con «Cambia», che rilancia la richiesta di sistema; l'accesso si ricontrolla a ogni `onResume`.
- 2026-12-16 · permessi · accesso tolto dopo il primo avvio: la tab Foto mostra lo stesso contenuto «Non vedo ancora le tue foto».
- 2026-12-16 · benvenuto · forme riempite con sfumature del tema invece di foto · prima del permesso non ci sono foto da mostrare.
- 2026-12-16 · benvenuto · ritardi d'ingresso delle forme 120 ms + 90 ms ciascuna, presi dal prototipo; molla *fast spatial*.
- 2026-12-16 · navigazione · NavHost dentro `SharedTransitionLayout`; «Inizia» → indicizzazione con `sharedBounds` (molla *slow spatial*, angoli da metà altezza del pulsante → 0 dp); schermate del primo avvio in fade through; le tab usano `popUpTo(PhotosRoute)`.
- 2026-12-16 · indicizzazione · contatore animato con molla *slow spatial* verso le righe lette; si passa a Foto a lettura finita e contatore arrivato; griglia scheletro di min(elementi reali, 48) celle.
- 2026-12-16 · coerenza M3 · pulsanti principali alla taglia M3 *medium* (56 dp) con testo, margini e icona del componente (`textStyleFor`, `contentPaddingFor`, `iconSizeFor`) · sostituiscono le altezze del prototipo (72, 60 dp).
- 2026-12-16 · coerenza M3 · titoli del Benvenuto `displayMedium` e di Accesso negato `displaySmall` senza ritocchi; angoli solo da `MaterialTheme.shapes` (pannello indicizzazione `extraLarge`, riquadri e avvisi `medium`/`extraSmall`).
- 2026-12-16 · coerenza M3 · `ContainedLoadingIndicator` alla misura e forma predefinite (48 dp), non 88 dp del prototipo.
- 2026-12-16 · coerenza M3 · etichetta «Funziona senza Internet» fatta a mano (pillola `tertiaryContainer` con icona) · M3 non ha un'etichetta non interattiva; i chip sono per il tocco.
- 2026-12-16 · primo avvio · flag `onboarding_done` in DataStore, scritto all'uscita dall'indicizzazione (fine lettura, «Sfoglia intanto» o rifiuto).
