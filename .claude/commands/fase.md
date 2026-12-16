---
description: Avvia una fase di sviluppo leggendo solo i documenti necessari
argument-hint: numero della fase, es. 03
---
Lavoriamo alla fase $ARGUMENTS.

1. Leggi `docs/STATO.md` e il file `docs/fasi/$ARGUMENTS-*.md`. Nient'altro per ora.
2. Se la fase dipende da file esistenti, trovali in `docs/MAPPA-CODICE.md` e apri solo quelli che modificherai.
3. Apri `docs/DESIGN.md` o `docs/ARCHITETTURA.md` solo nelle sezioni citate dalla fase.
4. Scrivi un piano di massimo 10 punti, poi implementa senza fermarti, salvo per una scelta costosa da cambiare che i documenti non coprono.
   - Prima di scrivere un componente di interfaccia (barre, navigazione, pulsanti, menu, fogli, liste, schede, transizioni), verifica se Material 3 Expressive ne ha uno equivalente **nella versione di `material3` del progetto** (controlla nella libreria, non a memoria) e usalo come previsto dalle linee guida (es. toolbar flottante = azioni, non navigazione). Il prototipo dà solo colori, forme e tipografia.
   - Se il prototipo o la fase chiedono qualcosa che va contro Material 3 Expressive, non adattare il componente: avvisa la persona, spiega la differenza e proponi la soluzione standard.
5. Compila spesso con il comando filtrato di `CLAUDE.md` e correggi subito gli errori.
6. Alla fine elenca i criteri di accettazione della fase: quelli verificati da te e quelli che la persona deve provare sul telefono.
