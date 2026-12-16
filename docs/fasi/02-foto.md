# Fase 02 — Griglia Foto

**Obiettivo:** la tab principale completa: griglia per giorni, filtri, pizzico per le colonne, selezione multipla.
**Dipende da:** 01. **Leggi:** `DESIGN.md` § Forme, Aptica.

## Comportamento
- Titolo «Foto» con etichetta «N locali» (tertiaryContainer); pulsante menu in alto a destra (colonne, Impostazioni, Cestino, Cartella privata).
- Chip filtro scorrevoli: Tutto, Video, Preferiti, Screenshot, Selfie (selezionato lime con spunta). Cambio filtro con dissolvenza breve del contenuto.
- Sezioni per giorno: titolo («Oggi», «Sabato 12 dicembre»…) e a destra luogo o numero di elementi. Griglia con contenitore arrotondato 24 dp, celle 4 dp, spazio 3 dp.
- Cella: miniatura; video con durata in basso a destra; preferito con cuore in alto a destra. Il primo elemento «in evidenza» di un giorno può occupare 2×2 quando le colonne sono almeno 4.
- Scorrendo compare la pillola con il **mese corrente**, che cambia con un'animazione verticale e SEGMENT_FREQUENT_TICK; toccandola: foglio «Vai al mese».
- **Pizzico** sulla griglia: colonne 3 ↔ 4 ↔ 5 ↔ 8 con transizione condivisa delle celle (ogni cella va dalla vecchia alla nuova posizione) e GESTURE_THRESHOLD_ACTIVATE. Ctrl+rotella con mouse. Colonne salvate in DataStore.
- **Selezione:** pressione lunga (LONG_PRESS) avvia; poi trascinando si aggiungono celle (SEGMENT_TICK); tocco singolo aggiunge/toglie. Cella selezionata: immagine che si rimpicciolisce con forma biscotto 12 lati e spunta lime.
  - In selezione: la barra di navigazione esce in basso; in alto pillola «N selezionati» e chiudi; i titoli dei giorni mostrano «x di y»; suggerimento «Trascina per selezionarne altre · peso totale»; toolbar flottante con Preferiti, Aggiungi ad album, Cartella privata, Cestino, Altro, e pulsante Condividi lime separato.
  - Azioni con snackbar «Annulla». Condividi apre il foglio di sistema (`Intent.ACTION_SEND_MULTIPLE`). Cestino e preferiti con le richieste MediaStore (vedi ARCHITETTURA).
- Tocco su una cella (fuori selezione): apre il visualizzatore (fase 03) o il lettore per i video (fase 04) con transizione dalla cella.

## Criteri di accettazione
- [ ] Scorrimento fluido con migliaia di elementi. *(da provare)*
- [ ] Pizzico: cambio colonne senza salti e con le celle che si spostano.
- [ ] Selezione trascinando anche verso l'alto e oltre il bordo (scorrimento automatico).
- [ ] Ogni azione distruttiva ha «Annulla».

**Prototipo:** `09-foto.js`, azioni in `19-azioni.js` (`sfav:`, `salb:`, `spriv:`, `strash:`).
