# Fase 08 — Cartella privata

**Obiettivo:** contenuti cifrati, nascosti alla galleria e alle altre app, con sblocco PIN e impronta.
**Dipende da:** 02, 03. **Prima:** chiudi in `DECISIONI.md` la voce APERTA sul PIN.
**Leggi:** `ARCHITETTURA.md` § Dati (cartella privata), `DESIGN.md` § Colori (viola), Aptica, Suoni.

## Sicurezza (`data/vault`)
- Tink AEAD, chiave nel Keystore; file cifrati nello spazio privato dell'app; originali rimossi con `createDeleteRequest` dopo la cifratura riuscita.
- PIN mai salvato in chiaro (hash con sale). Sblocco anche con `BiometricPrompt`.
- `FLAG_SECURE` sulle schermate private (niente screenshot né anteprima nelle app recenti).
- Blocco automatico secondo l'impostazione: subito all'uscita, dopo 1 minuto, dopo 5 minuti.
- Escluso dai backup.

## Schermate (schema viola)
- **Blocco:** forma biscotto viola con impronta, titolo «Cartella privata», «Cifrata sul telefono. Invisibile alle altre app e alla galleria.», 6 indicatori del PIN (cerchio vuoto → fiore pieno, con piccola rotazione), tastierino 3×4 con impronta e cancella, «PIN dimenticato?». PIN errato: scossa orizzontale, REJECT, snackbar.
- **Sblocco:** il lucchetto si apre e cambia forma (biscotto → sole) ingrandendosi, cerchi concentrici, scritta «Sbloccata», poi rivelazione circolare del contenuto; aptica e suono di sblocco.
- **Contenuto:** titolo «Privata», riquadro «Cifrata con AES-256…», chip Tutto · N / Foto / Video / Documenti, griglia a 3 colonne con etichette (documenti, durata video). In alto «Blocca» (blocco + aptica). FAB esteso «Aggiungi» → selettore → dialogo «Cifratura in corso» con indicatore a forme → snackbar.
- Apertura di un elemento: visualizzatore (fase 03) senza striscia verso la galleria pubblica.

## Criteri di accettazione
- [ ] Un file spostato non compare più in Foto né in altre gallerie e torna leggibile solo da sbloccato.
- [ ] Uscendo dall'app con blocco «Subito», al rientro serve di nuovo il PIN.
- [ ] Nessuno screenshot possibile. *(da provare)*

**Prototipo:** `13-privata.js` (`S.lock=`, `unlock(`, `S.priv=`), azione `key:` in `19-azioni.js`.
