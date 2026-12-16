# Fase 11 — Pulizia

**Obiettivo:** trovare e liberare spazio: duplicati e simili, foto sfocate, screenshot vecchi, video grandi.
**Dipende da:** 05 (cestino), 06 (indice).

## Comportamento
- Parte alta lime a tutta larghezza con angoli inferiori 48 dp: indietro, «Pulizia», regole. Al centro un **anello ondulato** di progresso con «3,8 / GB da liberare» e un sole con icona; sotto «Memoria usata: X di Y GB» (dati reali di StorageStatsManager).
- Elenco categorie (gruppo di righe): miniatura, nome, conteggio, spazio in lime → apre la revisione (griglia selezionabile con «Sposta nel cestino (n)»).
- Pulsante grande «Rivedi e libera spazio» → dialogo con numero di elementi → spostamento nel cestino di sistema. Animazione di completamento: numero che sale con molla, anello che si chiude, icona che diventa spunta con piccola esplosione, aptica SLOW_RISE → CLICK e suono; testo «GB liberati».
- Nota fissa: «Niente viene eliminato senza conferma: tutto passa dal cestino per 30 giorni.»
- Regole (foglio): cerca duplicati, segnala sfocate, screenshot oltre 30 giorni, video oltre 100 MB.
- Rilevamento sul telefono: duplicati/simili con hash percettivo, sfocate con misura di nitidezza; calcolo durante l'indicizzazione.

## Criteri di accettazione
- [ ] Spazio stimato e liberato corrispondono.
- [ ] Nessuna eliminazione definitiva: tutto nel cestino.

**Prototipo:** `17-pulizia.js` (`S.clean=`, `cleanHero`).
