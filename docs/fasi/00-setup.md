# Fase 00 — Progetto, tema e scheletro

**Obiettivo:** progetto che compila, con tema completo, navigazione a 3 tab vuote e servizi di base pronti. Tutte le fasi successive si appoggiano qui.
**Prima di iniziare:** risolvi con la persona il nome del pacchetto (`DECISIONI.md`).
**Leggi:** `ARCHITETTURA.md` (tutto), `DESIGN.md` § Colori, Tipografia, Forme, Motion, Aptica.

## Da fare
1. Progetto Android: Kotlin, Compose, Gradle con version catalog, Hilt, `minSdk` 30. Annota in `DECISIONI.md` le versioni scelte (Compose BOM, material3, navigation, Media3, Room).
2. Manifest **senza `INTERNET`**; edge-to-edge; `enableOnBackInvokedCallback="true"`; nessun backup automatico di dati sensibili (`allowBackup=false` o regole di esclusione per la cartella privata).
3. `ui/theme`: schema colori scuro e chiaro «Rullino» (tabella in DESIGN), schema dinamico opzionale, schema viola della cartella privata, Roboto Flex variabile incluso, forme, `MotionScheme.expressive()`. Tema letto da DataStore (sistema/chiaro/scuro + colori dinamici), con valori finti per ora.
4. `ui/nav`: rotte tipizzate per tutte le schermate delle fasi (anche vuote), NavHost, transizioni M3 (asse condiviso avanti/indietro, fade through tra tab), gesto «indietro» predittivo.
5. `ui/components`: **barra di navigazione flottante + FAB ricerca** (DESIGN § Componenti), **titolo grande con pillola titolo** che compare scorrendo, pulsante a pillola in alto a destra, snackbar con «Annulla». Usa componenti Expressive dove esistono.
6. `core/haptics`: `Haptics.perform(evento)` con tutta la tabella di DESIGN § Aptica e il controllo delle primitive supportate.
7. Tre tab (Foto, Album, Ricordi) con contenuto segnaposto e scorrimento, per provare titolo, pillola e barra.

## Criteri di accettazione
- [ ] Compila; manifest unito senza `INTERNET`.
- [ ] Cambiando tab l'indicatore della barra scorre con la molla *fast spatial* e la voce attiva mostra l'etichetta.
- [ ] Scorrendo una tab compare la pillola titolo; toccandola si torna in cima.
- [ ] Tema chiaro/scuro e colori dinamici si applicano cambiando il valore in DataStore (anche da codice di prova).
- [ ] Gesto «indietro» predittivo visibile su una schermata interna. *(da provare sul telefono)*
- [ ] Aptica: una schermata di debug (solo in build debug) prova ogni evento. *(da provare sul telefono)*

**Prototipo:** `06-router-transizioni.js` (barra navigazione: `syncNav`), `07-componenti.js`, `01-stile-app.css`.
