# Fase 03 — Visualizzatore e pannello info

**Obiettivo:** il visualizzatore a schermo intero, con gesti interrompibili e pannello dettagli.
**Dipende da:** 02. **Leggi:** `DESIGN.md` § Motion, Aptica.

## Struttura
- Sempre scuro. In alto: indietro; pillola con data («Oggi»/giorno) e sotto ora · luogo · HDR; pulsante info. In basso: striscia di miniature e toolbar flottante con Condividi, «Modifica» (primaryContainer, largo), Preferito, Cestino, Altro.
- **Foto e video nella stessa sequenza.** Un video mostra la locandina con un grande pulsante play che apre il lettore (fase 04); «Modifica» su un video apre l'editor video.

## Gesti (tutti interrompibili, mantengono la velocità)
- **Orizzontale:** `HorizontalPager`. Si può lanciare di nuovo mentre l'animazione precedente è in corso.
- **Striscia miniature:** segue il dito in tempo reale; miniatura attiva più grande con bordo primary e le vicine che si scostano. Tocco su una miniatura: salto alla foto.
- **Doppio tocco:** zoom 2,5× nel punto toccato / ritorno a 1×. **Pizzico:** 1–4× con elasticità oltre i limiti; con zoom >1 il trascinamento sposta l'immagine con inerzia e lo scorrimento tra foto è bloccato. Pizzico sotto 0,8× chiude.
- **Trascina in giù:** la foto si rimpicciolisce (fino a 50%) e arrotonda gli angoli, lo sfondo sparisce e si intravede la griglia. Rilascio oltre ~110 dp o con velocità: torna alla sua cella nella griglia (container transform inverso). Altrimenti ritorna a posto (*defaultSpatial*).
- **Trascina in su** (o tocco su info): apre il pannello info.

## Pannello info
- Sale dal basso, alto circa `min(540 dp, altezza − 250 dp)`, trascinabile con aggancio aperto/chiuso in base a posizione e velocità (*defaultSpatial*). Se il contenuto è più alto, scorre all'interno; si trascina dalla maniglia.
- Mentre sale, la foto si rimpicciolisce nello spazio libero sopra e prende angoli arrotondati (~16 dp); striscia e toolbar spariscono.
- Contenuto: campo «Aggiungi una descrizione…» (salvato in Room); gruppo righe: fotocamera ed EXIF, nome file con risoluzione e peso, percorso cartella; «Persone · riconosciute sul dispositivo» con volti a forma di fiore e «Dai un nome» (i volti arrivano in fase 06: per ora segnaposto); mappa con luogo e «Rimuovi posizione» (scrittura EXIF con richiesta di scrittura, snackbar «Annulla»), oppure «Nessuna posizione salvata».
- Funziona anche per i video (pannello dal lettore, fase 04).

## Azioni
- Preferito: forma da cerchio a sole, colore primary, piccola esplosione, aptica e suono «pop».
- Cestino: dialogo di conferma, poi richiesta MediaStore e snackbar «Annulla».
- Altro (foglio): sposta nella cartella privata, aggiungi ad album, usa come sfondo, dettagli.

## Criteri di accettazione
- [ ] Quattro swipe rapidi di fila avanzano di quattro elementi senza attese. *(da provare)*
- [ ] Trascinamento in giù interrotto e ripreso senza salti; chiusura che torna alla cella giusta.
- [ ] Pannello info: aperto/chiuso col dito e col pulsante, nessun salto finale.

**Prototipo:** `10-visualizzatore-info-video.js` (`S.viewer=`, `vshift`, `function ipanel`, `infoBody`).
