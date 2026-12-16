---
description: Verifica e chiude la fase corrente, aggiornando stato e mappa del codice
---
1. Compila con il comando filtrato di `CLAUDE.md`. Se ci sono test, eseguili (output filtrato).
2. Controlla che il manifest unito non contenga `android.permission.INTERNET`:
   `./gradlew :app:processDebugMainManifest -q && grep -c "permission.INTERNET" $(find app/build/intermediates -path "*merged_manifest*debug*" -name AndroidManifest.xml | head -1)` (deve dare 0).
3. Controllo di coerenza con Material 3 Expressive e `docs/DESIGN.md`, sui soli file della fase. Per ognuno verifica:
   - componenti fatti a mano dove `material3` ne ha uno equivalente;
   - componenti usati in modo diverso dalle linee guida (posizione, ruolo, comportamento);
   - durate o curve non prese da `MaterialTheme.motionScheme`, salvo le eccezioni scritte in `DECISIONI.md`;
   - colori, forme e tipografia fuori dai token di `DESIGN.md`.
   Elenca alla persona ogni differenza trovata, con la correzione proposta, e **non fare il commit** finché non ha deciso. Se non ce ne sono, dillo in una riga.
4. Aggiorna `docs/MAPPA-CODICE.md`: una riga per ogni file creato o spostato, togli quelli eliminati. Niente descrizioni lunghe.
5. Riscrivi `docs/STATO.md` (non aggiungere in coda): fase completata, cosa resta aperto, problemi noti, prossima fase. Massimo 40 righe.
6. Aggiungi a `docs/DECISIONI.md` le scelte prese durante la fase (una riga ciascuna).
7. Fai il commit con messaggio `fase NN: <sintesi>`.
8. Ricorda alla persona di provare sul telefono i criteri marcati «da provare» e di dare `/clear` prima della fase successiva.
