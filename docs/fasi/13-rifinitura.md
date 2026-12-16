# Fase 13 — Rifinitura e prestazioni

**Obiettivo:** app pronta per il rilascio.
**Dipende da:** tutte.

## Da fare
- Baseline profile e Macrobenchmark per: avvio, scorrimento Foto, apertura visualizzatore, swipe tra foto.
- Controllo frame lenti (profiler di Android Studio / JankStats) sulle schermate principali; correzione delle ricomposizioni inutili.
- Accessibilità: descrizioni di contenuto, dimensioni minime 48 dp, TalkBack su griglia/visualizzatore/editor, testo ingrandito, «Rimuovi animazioni».
- Testi: rilettura di tutte le stringhe italiane; plurali con `plurals`.
- Test: unit per ViewModel e repository; test UI per i flussi principali (avvio, selezione, cestino con annulla, sblocco privata).
- Verifica finale: manifest senza `INTERNET`, nessuna libreria con traffico di rete, R8 attivo con regole minime.
- Se la build è lenta: valutare la divisione in moduli.

## Criteri di accettazione
- [ ] Nessun frame lento ricorrente nelle schermate principali su un telefono di fascia media. *(da provare)*
- [ ] Build di rilascio firmata e installabile.
