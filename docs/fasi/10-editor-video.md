# Fase 10 — Editor video a clip

**Obiettivo:** timeline a clip con taglio, divisione, velocità, volume ed esportazione con Media3 Transformer.
**Dipende da:** 04.

## Comportamento
- In alto: chiudi / annulla / ripeti, chip «4K · 60», «Esporta».
- Anteprima che mostra il fotogramma sotto la testina; tempo corrente / totale; play.
- **Timeline orizzontale** scorrevole con testina fissa al centro: righello dei tempi (densità secondo lo zoom), clip come strisce di fotogrammi, traccia audio a forma d'onda sotto, traccia testo. Pizzico sulla timeline = zoom.
- Clip selezionata: bordo primary, **maniglie di taglio** ai lati con durata visibile; le maniglie si agganciano alla testina (SEGMENT_TICK).
- Barra azioni: **Dividi** (alla testina; CONFIRM + suono forbici), Elimina (snackbar «Annulla»), Velocità (1 → 1,5 → 2 → 0,5×, etichetta sulla clip), Volume (muto, icona sulla clip), Duplica, Sposta.
- «Aggiungi audio» e «Testo»: fuori dal primo rilascio salvo diversa decisione.
- **Esporta:** dialogo con progresso (indicatore a forme e percentuale) e «Annulla»; il risultato va in Foto.

## Criteri di accettazione
- [ ] Dividi/taglia/velocità producono un file corretto (durata e audio).
- [ ] Timeline fluida durante lo scorrimento e lo zoom. *(da provare)*

**Prototipo:** `12-editor-video.js` (`S.vedit=`, `vtl(`), azioni `vsplit:`, `vcdel:`, `vexp:` in `19-azioni.js`.
