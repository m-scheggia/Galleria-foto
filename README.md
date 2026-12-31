# Galleria

Galleria di foto e video per Android, **100% locale**: nessun account, nessun cloud e nessun permesso `INTERNET`. La compilazione si interrompe se una libreria prova ad aggiungerlo.

Scritta in Kotlin con Jetpack Compose e Material 3 Expressive.

## Funzioni

- Griglia di foto e video, album e cestino
- Visualizzatore con zoom, dettagli del file e lettore video
- Editor per foto e per video
- Ricerca intelligente per contenuto, con analisi sul telefono (ML Kit)
- Ritaglio dei soggetti e selezione del testo in foto e video
- «Nascondi»: sposta i file nella copia di Galleria installata nell'area privata del telefono

Il ritaglio dei soggetti usa un modello fornito da Google Play Services, che lo scarica una sola volta. L'analisi resta sul telefono.

## Requisiti

- Android 12 (API 31) o successivo, `arm64-v8a` oppure `x86_64`
- Per compilare: JDK 17 e Android SDK 37.1

## Compilare

1. Apri la cartella in Android Studio, che crea da solo `local.properties`. In alternativa crealo a mano con `sdk.dir=<percorso dell'SDK>`.
2. Controlla che `JAVA_HOME` punti a un JDK 17.
3. Da PowerShell, nella cartella del progetto:

   ```powershell
   .\gradlew.bat assembleRelease
   ```

L'APK viene copiato in `apk/Galleria.apk`. È firmato con la chiave di debug, quindi va bene per l'installazione diretta ma non per il Play Store.

La cartella `apk/` non è nel repository: per distribuire una versione, allega l'APK a una *Release* di GitHub.

## Struttura

| Cartella | Contenuto |
|---|---|
| `app/src/main/java/it/locale/galleria/data` | Accesso ai media, album, indice di ricerca, area privata |
| `app/src/main/java/it/locale/galleria/ui` | Schermate, griglia, visualizzatore, editor e tema |
| `gradle/libs.versions.toml` | Versioni delle librerie |
