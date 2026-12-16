# Rullino — galleria foto Android offline

App galleria per Android: foto e video del telefono, album, ricerca e riconoscimento **sul dispositivo**, cartella privata cifrata, editor foto e video, pulizia, ricordi. **Nessuna connessione a Internet, nessun account, nessun cloud.**

Kotlin · Jetpack Compose · Material 3 Expressive · singola Activity. Testi dell'interfaccia in italiano (`strings.xml`), codice e nomi in inglese.

## Regole che non si discutono
1. **Mai il permesso `INTERNET`** né librerie che lo aggiungono. Dopo ogni nuova dipendenza controlla il manifest unito (`processDebugMainManifest`). Modelli ML solo nelle varianti *bundled* (nessun download).
2. **Componenti e comportamenti di piattaforma prima di tutto.** Il prototipo HTML è un riferimento di *comportamento e aspetto*, non codice da tradurre. Non ricreare a mano ciò che Android offre già: `HorizontalPager`, `ModalBottomSheet`, `imePadding()`, gesto «indietro» predittivo, `MotionScheme`, `MaterialShapes`, componenti Expressive.
3. **Motion solo dai token** di `MaterialTheme.motionScheme` (vedi `docs/DESIGN.md` § Motion). Niente durate o curve inventate.
4. **Animazioni interrompibili**: ogni gesto deve poter riprendere un'animazione in corso conservando la velocità.
5. **Non inventare API.** Se non sei sicuro che un componente o una funzione Expressive esista nella versione di `material3` del progetto, verificalo nelle dipendenze o nella documentazione prima di usarlo.
6. Le scelte non scritte nei documenti vanno in `docs/DECISIONI.md` (una riga ciascuna). Se una scelta è costosa da cambiare, chiedi prima.

## Risparmio di contesto (importante)
- A inizio sessione leggi **solo** `docs/STATO.md`. Poi leggi la **sola** fase su cui lavori (`docs/fasi/NN-*.md`). Non leggere le altre fasi.
- `docs/MAPPA-CODICE.md` elenca ogni file del progetto con una riga di descrizione: usalo per sapere dove sono le cose **invece di esplorare le cartelle**.
- Per trovare codice usa Grep/Glob con pattern precisi; apri solo i file che devi modificare; leggi a intervalli (`offset`/`limit`) i file lunghi; non rileggere un file che hai appena scritto.
- Il prototipo completo (`docs/prototipo/index.html`) **non si legge**: è diviso in parti in `docs/prototipo/codice/`, elencate in `docs/prototipo/MAPPA.md`. Apri solo la parte citata dalla fase, e solo se le specifiche non bastano.
- File piccoli: al massimo ~300 righe; una schermata = una cartella `feature/<nome>/`.
- Output dei comandi sempre filtrato, mai log interi:
  - build: `./gradlew :app:assembleDebug -q --console=plain 2>&1 | grep -E "^e:|error:|FAILED|BUILD" | head -40`
  - test: `./gradlew :app:testDebugUnitTest -q --console=plain 2>&1 | tail -30`
- Per ricerche ampie nel codice usa un sottoagente di esplorazione e fatti restituire solo la conclusione.

## Flusso di lavoro
- `/fase NN` avvia una fase · `/chiudi-fase` la verifica, aggiorna `STATO.md` e `MAPPA-CODICE.md` e fa il commit. Dopo la chiusura si consiglia `/clear`.
- Una fase è chiusa solo se compila, i suoi criteri di accettazione sono soddisfatti e la persona l'ha provata sul telefono.

## Documenti
| File | Quando leggerlo |
|---|---|
| `docs/STATO.md` | sempre, a inizio sessione |
| `docs/fasi/NN-*.md` | solo la fase corrente |
| `docs/MAPPA-CODICE.md` | per trovare un file |
| `docs/ARCHITETTURA.md` | quando crei file, dati o dipendenze nuove |
| `docs/DESIGN.md` | colori, forme, tipografia, motion, aptica: solo la sezione che serve |
| `docs/DECISIONI.md` | prima di una scelta non documentata |
| `docs/prototipo/MAPPA.md` | per aprire la parte giusta del prototipo |
