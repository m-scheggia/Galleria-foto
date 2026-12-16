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
- 2026-12-16 · navigazione · barra flottante su misura (nessun componente Expressive con pillola + indicatore che scorre); slot di uguale larghezza, la voce attiva mostra l'etichetta dentro l'indicatore.
- 2026-12-16 · navigazione · tab come rotte del NavHost con `saveState`/`restoreState`; fade through tra tab, asse condiviso X (30 dp) altrove.
- 2026-12-16 · aptica · `Haptics` è fornito con `LocalHaptics` (serve una `View`); costanti API 34 con ripiego (SEGMENT_TICK/TOGGLE → CLOCK_TICK, SEGMENT_FREQUENT_TICK → TEXT_HANDLE_MOVE, GESTURE_THRESHOLD_ACTIVATE → CONTEXT_CLICK); composizioni con THUD/LOW_TICK solo da API 31.
- 2026-12-16 · debug · schermata «Debug» (Impostazioni → Aptica e tema) registrata solo con `BuildConfig.DEBUG`.
- 2026-12-16 · build · nessun `local.properties` nel progetto: SDK e JDK passati con `ANDROID_HOME`/`JAVA_HOME`.
- 2026-12-16 · backup · `allowBackup=false`, `fullBackupContent=false` ed esclusione totale in `data_extraction_rules`.
