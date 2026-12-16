# Fase 09 — Editor foto

**Obiettivo:** regolazioni, filtri e ritaglio non distruttivi, con salvataggio come copia o sostituzione.
**Dipende da:** 03.

## Comportamento
- Sempre scuro. In alto: gruppo chiudi / annulla / ripeti (disattivati se non disponibili); a destra **split button** «Salva copia ▾» (menu: Sostituisci l'originale, Salva copia).
- Anteprima grande arrotondata; **tenere premuto** mostra l'originale («Tieni premuto per l'originale» → «Originale»).
- Strumenti in un **gruppo di pulsanti connessi**: Auto, Ritaglia, Regola, Filtri, Disegna (fuori dal primo rilascio). Il selezionato si allarga.
- **Regola:** sei regolazioni con icone (Luce, Contrasto, Alte luci, Ombre, Colore, Calore); la selezionata ha forma biscotto 12 lati piena; un puntino segnala quelle modificate. Slider −100…+100 con valore grande in primary; aggancio allo 0 entro ±3 (CONFIRM), CLOCK_TICK ogni 10; maniglia che si assottiglia mentre si trascina.
- **Filtri:** Originale, Vivido, Caldo, Freddo, B&N, Pellicola, con anteprime.
- **Ritaglia:** proporzioni Originale, 1:1, 4:3, 16:9, 3:4; Ruota di 90°. (Il ritaglio libero con maniglie si aggiunge qui se i tempi lo permettono.)
- **Auto:** imposta valori consigliati e passa a Regola.
- Chiudere con modifiche: dialogo «Scartare le modifiche?».
- Elaborazione su GPU o in background a risoluzione piena solo al salvataggio; anteprima a risoluzione dello schermo. Salvataggio in MediaStore (copia) o con richiesta di scrittura (sostituisci); EXIF conservato.

## Criteri di accettazione
- [ ] Annulla/ripeti su tutte le operazioni.
- [ ] Slider fluido sulla foto reale a piena qualità di anteprima. *(da provare)*
- [ ] La copia salvata appare in Foto; l'originale resta intatto.

**Prototipo:** `11-editor-foto.js` (`S.edit=`, `ADJ`, `PRE`, `epan`).
