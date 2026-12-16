# Fase 05 — Album, cartelle, cestino

**Obiettivo:** tab Album completa, dettaglio album, cartelle del telefono e cestino.
**Dipende da:** 02 (griglia), 03.

## Album (tab)
- «I tuoi album»: riga scorrevole di copertine con MaterialShapes diverse (biscotto, fiore, arco, quadrifoglio, «puffy»), nome e numero di elementi. «Tutti e N» passa a una griglia a 3 colonne e ritorno.
- Pressione lunga su un album: riordino trascinando (salvato in Room).
- «Utilità»: griglia 3×2 di riquadri colorati: Preferiti (apre Foto filtrata), Video, Cartella privata, Pulizia («Libera X GB»), Luoghi (mappa, fase 06), Cestino · N.
- «Sul dispositivo»: cartelle MediaStore (Fotocamera, Screenshot, WhatsApp…) con miniatura e conteggio.
- In alto a destra: ordina. FAB primary «Nuovo album» → dialogo con il nome → dettaglio vuoto.

## Dettaglio album / cartella / luogo
- Titolo grande, «N elementi · peso», griglia, pulsante «Aggiungi foto» (selettore a griglia con contatore sul pulsante). In alto: rinomina e menu (aggiungi, elimina album: le foto restano).
- Stato vuoto: illustrazione a forme, «Ancora niente qui», «Aggiungi foto» e «Suggerisci foto recenti».

## Cestino
- Usa il cestino di sistema MediaStore. Riquadro «N elementi · peso. Dopo 30 giorni vengono eliminati per sempre…».
- Gruppi «Ultimi 2 giorni» (in rosso) e «Questo mese»; ogni cella mostra i giorni rimasti.
- Modalità selezione; in basso split button «Ripristina tutto | Svuota» (diventano «Ripristina (n) | Elimina (n)» in selezione).
- Tocco su un elemento: foglio con Ripristina / Elimina per sempre. Ogni eliminazione definitiva con dialogo.
- Stato vuoto «Cestino vuoto».

## Criteri di accettazione
- [ ] Album creati, rinominati, eliminati e riordinati restano dopo il riavvio.
- [ ] Cestino coerente con quello di sistema (ripristino e svuotamento reali).

**Prototipo:** `14-album-cestino.js`, azioni `aopen:`, `anew:`, `aadd:`, `trest:`, `tempty:` in `19-azioni.js`.
