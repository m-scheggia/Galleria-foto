# Fase 12 — Impostazioni

**Obiettivo:** schermata impostazioni collegata a DataStore e a tutti i servizi già creati.
**Dipende da:** 00, 08. **Prima:** chiudi la voce APERTA sui suoni.

## Comportamento
- Titolo grande «Impostazioni»; sezioni con intestazione maiuscola in colore accento; ingresso dei blocchi scalato.
- **Colori:** «Colori dallo sfondo» (interruttore, Android 12+) e due schede di anteprima: «Dal tuo sfondo» (colori reali dello schema dinamico) e «Rullino · predefinito»; la scheda attiva è evidenziata. Cambio con breve dissolvenza dell'intera schermata.
- **Tema:** gruppo di pulsanti connessi Sistema / Chiaro / Scuro (il selezionato si allarga).
- **Privacy:** riga informativa «Nessun accesso a Internet · L'app non ha questo permesso»; «Blocco cartella privata» → foglio Subito / Dopo 1 minuto / Dopo 5 minuti.
- **Suoni e vibrazioni:** Vibrazioni (interruttore), Suoni dell'app (interruttore), «Prova suoni e vibrazioni» → foglio con ogni evento e pulsante «Prova».
- Interruttori: TOGGLE_ON/OFF.

## Criteri di accettazione
- [ ] Ogni impostazione ha effetto immediato e resta dopo il riavvio.

**Prototipo:** `18-impostazioni.js` (`S.set=`), azioni `tdyn:`, `ttheme:`, `tlock:` in `19-azioni.js`.
