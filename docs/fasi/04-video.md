# Fase 04 — Lettore video

**Obiettivo:** riproduzione con Media3 ExoPlayer e controlli del prototipo.
**Dipende da:** 03.

## Comportamento
- Sempre scuro. In alto: indietro, pillola con titolo e «data · 4K 60 fps · peso», info.
- Video al centro; sopra, al centro: indietro 10 s, **play/pausa** grande primary (angoli che passano da quasi-quadrato in riproduzione a cerchio in pausa, *fastSpatial*), avanti 10 s.
- **Barra di avanzamento ondulata** (progresso ondulato Expressive): l'onda si muove durante la riproduzione e si appiattisce in pausa; tempo corrente a sinistra e durata a destra; trascinabile per cercare.
- Pulsanti: velocità (1× → 1,5× → 2× → 0,5×), audio on/off, ripeti, Picture-in-Picture (reale), schermo intero orizzontale (reale).
- Toolbar: Condividi, «Taglia e modifica» (editor video, fase 10), salva fotogramma come foto (MediaStore), Cestino.
- Pizzico per lo zoom del video; trascina in su per il pannello info (riusa quello della fase 03, con il video che si rimpicciolisce sopra).
- Pausa automatica quando l'app va in background, salvo in PiP.

## Criteri di accettazione
- [ ] Play/pausa, ricerca, velocità, muto, ripeti funzionano sul file reale.
- [ ] PiP e schermo intero orizzontale. *(da provare)*
- [ ] Salva fotogramma crea una nuova foto visibile in Foto.

**Prototipo:** `10-visualizzatore-info-video.js` (`S.video=`), azioni `vplay:`, `vseek:`, `vspeed:`, `vframe:` in `19-azioni.js`.
