# Fase 07 — Ricordi

**Obiettivo:** tab Ricordi con ricordi generati sul telefono e presentazione a tutto schermo.
**Dipende da:** 05, 06 (persone e luoghi).

## Comportamento
- Carosello in alto di card grandi (arrotondate 36 dp) con aggancio: etichetta lime («Un anno fa», «Questa settimana»), titolo, sottotitolo («48 foto · 3 video · con Giulia e Olivo»), pulsante play a biscotto 9 lati. Leggero effetto profondità scorrendo la pagina; puntini indicatori (quello attivo allungato).
- «Creati per te»: riga di elementi con forme (fiore, arco, biscotto): progressi di una persona/animale nel tempo, «Le tue estati», collage.
- Generazione dei ricordi sul telefono: stesso periodo anni fa, viaggi (luoghi + date vicine), persone ricorrenti.
- **Presentazione:** a tutto schermo, barre di avanzamento in alto, ~2,6 s per foto, la foto cambia forma tra una e l'altra (biscotto, cerchio, quadrato arrotondato, pieno schermo) con *defaultSpatial*; tocco a sinistra/destra per indietro/avanti; chiudi.
- Impostazioni ricordi (foglio): mostra ricordi, notifica «un anno fa», includi screenshot, nascondi una persona o un periodo.

## Criteri di accettazione
- [ ] Ricordi generati dalle foto reali; nessuno vuoto.
- [ ] Presentazione in pausa tenendo premuto, interrompibile. *(da provare)*

**Prototipo:** `16-ricordi.js` (`S.mem=`, `slides(`).
