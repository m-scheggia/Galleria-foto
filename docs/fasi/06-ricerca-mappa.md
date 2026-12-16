# Fase 06 — Indice sul telefono, ricerca, persone, mappa

**Obiettivo:** riconoscimento di oggetti, testo e volti sul telefono, e la ricerca che li usa.
**Dipende da:** 01, 03. **Prima:** chiudi in `DECISIONI.md` le voci APERTE su riconoscimento persone e mappa.

## Indicizzazione (`data/index`)
- WorkManager, a blocchi, riprendibile; vincolo batteria non scarica (il prototipo dice «Si mette in pausa sotto il 20% di batteria»). Avanzamento salvato in Room.
- ML Kit bundled: etichette immagine (tramonti, animali, cibo, neve…), testo nelle foto (scontrini, documenti), volti. Volti → embedding con il modello scelto → raggruppamento in persone. Nomi assegnati dall'utente.
- Nessun dato esce dal telefono.

## Ricerca
- Si apre dal FAB lime con **container transform**: il FAB diventa la barra di ricerca in basso; la tastiera si apre e la barra la segue (`imePadding()`); con la tastiera aperta i risultati restano sopra.
- Barra in basso: icona, campo «"cane in spiaggia", "scontrino"…», dettatura (riconoscimento vocale **offline** del sistema), contorno primary. Sopra: chip delle ricerche recenti (max 5, invio = salva).
- Pagina iniziale: riquadro «Analisi sul telefono» con progresso ondulato e «N di M» («Completata» alla fine); «Persone e animali» (volti a fiore, «Nomina»); «Luoghi» (3 riquadri con conteggio, «Mappa»); «Cose e testo» (chip: Tramonti, Animali, Cibo, Scontrini, Documenti, Testo nelle foto, Neve).
- Risultati: «N risultati · cercato sul telefono» e griglia; nessun risultato con suggerimenti. Ricerca su titoli, etichette, testo riconosciuto, persone, luoghi e descrizioni.
- Chiusura: la barra torna FAB (transizione inversa).

## Mappa / Luoghi
- Implementazione secondo la decisione presa. Comportamento del prototipo: gruppi di foto sulla mappa (miniatura a forma con numero), il selezionato si ingrandisce; campo «Cerca un luogo»; foglio in basso con nome luogo, «N foto e video · date», 4 miniature e «Apri» (dettaglio come album).

## Criteri di accettazione
- [ ] Il permesso INTERNET resta assente anche con ML Kit.
- [ ] L'indicizzazione si interrompe e riprende senza ripartire da zero.
- [ ] Tastiera: nessun salto, la barra sale con la tastiera. *(da provare)*

**Prototipo:** `15-ricerca-mappa.js` (`S.search=`, `srch(`, `S.map=`), transizione FAB → barra in `06-router-transizioni.js` (`unzoom`, `ghost`).
