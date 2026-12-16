---
description: Verifica e chiude la fase corrente, aggiornando stato e mappa del codice
---
1. Compila con il comando filtrato di `CLAUDE.md`. Se ci sono test, eseguili (output filtrato).
2. Controlla che il manifest unito non contenga `android.permission.INTERNET`:
   `./gradlew :app:processDebugMainManifest -q && grep -c "permission.INTERNET" $(find app/build/intermediates -path "*merged_manifest*debug*" -name AndroidManifest.xml | head -1)` (deve dare 0).
3. Aggiorna `docs/MAPPA-CODICE.md`: una riga per ogni file creato o spostato, togli quelli eliminati. Niente descrizioni lunghe.
4. Riscrivi `docs/STATO.md` (non aggiungere in coda): fase completata, cosa resta aperto, problemi noti, prossima fase. Massimo 40 righe.
5. Aggiungi a `docs/DECISIONI.md` le scelte prese durante la fase (una riga ciascuna).
6. Fai il commit con messaggio `fase NN: <sintesi>`.
7. Ricorda alla persona di provare sul telefono i criteri marcati «da provare» e di dare `/clear` prima della fase successiva.
