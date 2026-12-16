# Fase 01 — Benvenuto, permessi, prima indicizzazione e dati media

**Obiettivo:** primo avvio completo e livello dati delle foto (MediaStore) usato da tutte le fasi dopo.
**Dipende da:** 00. **Leggi:** `ARCHITETTURA.md` § Dati.

## Dati (`data/media`)
- Repository che legge foto e video da MediaStore con paging: id, uri, data, tipo, durata, dimensioni, peso, cartella (bucket), preferito, posizione se presente.
- Osserva i cambiamenti (ContentObserver) e aggiorna i flussi.
- Raggruppamento per giorno, ordinamento dal più recente.
- Miniature con Coil dimensionate alla cella, anche per i video.
- Gestisci accesso completo, parziale (Android 14+) e negato.

## Schermate
**Benvenuto** (solo al primo avvio): composizione di foto ritagliate con MaterialShapes che entrano a scatti (molla *fast spatial*, ritardi scalati) e un lucchetto lime al centro; etichetta «Funziona senza Internet»; titolo «Le tue foto. / Solo qui.» (seconda riga in primary); testo esplicativo; tre riquadri «Nessun cloud», «Nessun account», «IA sul telefono» (gruppo con angoli esterni arrotondati); pulsante grande «Inizia» e nota «Al passo successivo scegli tu a cosa dare accesso».
- «Inizia» si espande fino a riempire lo schermo (container transform) e porta all'indicizzazione, dove compare la richiesta di permesso di sistema.

**Accesso negato:** illustrazione a forme, titolo «Non vedo ancora le tue foto», spiegazione, riquadro «Rullino non ha il permesso Internet…», pulsanti «Consenti accesso completo» e «Scegli solo alcune foto».

**Prima indicizzazione:** titolo «Foto», griglia scheletro che si riempie di miniature man mano, pannello in basso con indicatore di caricamento a forme (Expressive), «Sto mettendo in ordine N ricordi» con contatore, testo «Leggo date, luoghi e volti direttamente sul telefono…», pulsante «Sfoglia intanto». A fine lettura passa a Foto.
- In questa fase l'indicizzazione è solo la lettura MediaStore; il riconoscimento ML arriva in fase 06.

## Criteri di accettazione
- [ ] Primo avvio: benvenuto → permesso → indicizzazione → Foto. Avvii successivi: direttamente Foto.
- [ ] Negato: schermata dedicata; accesso parziale: si vede solo la selezione ed è possibile cambiarla.
- [ ] Il contatore e la griglia scheletro riflettono il numero reale di elementi.
- [ ] Animazioni d'ingresso fluide e interrompibili. *(da provare)*

**Prototipo:** `08-avvio.js`.
