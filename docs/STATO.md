# Stato del progetto

**Fase corrente:** 02 — foto (non iniziata)
**Ultima fase chiusa:** 01 — avvio (2026-12-16)

## Ordine delle fasi
00 setup · 01 avvio · 02 foto · 03 visualizzatore · 04 video · 05 album e cestino · 06 ricerca e mappa · 07 ricordi · 08 privata · 09 editor foto · 10 editor video · 11 pulizia · 12 impostazioni · 13 rifinitura

## Fatto nella fase 01
- Dati: MediaStore paginato, permessi completo/parziale/negato, indicizzazione iniziale.
- Schermate: Benvenuto, Accesso negato, Indicizzazione (container transform da «Inizia»), griglia Foto per giorno.
- Allineamento a M3 Expressive: `ShortNavigationBar` + FAB Cerca, top bar con icon button standard, menu ⋮, `InnerPage` per le schermate interne; pulsanti, testi e angoli solo dai token.
- Transizioni del gesto «indietro» predittivo proprie, uguali dai due bordi; «Rimuovi animazioni» rispettato (`LocalReducedMotion`).
- Comandi `/fase` e `/chiudi-fase` con controllo di coerenza M3 Expressive.

## Come compilare (Windows, PowerShell)
- Servono `JAVA_HOME` = JDK 17 (`C:\Users\mschi\.jdks\jdk-17.0.21.1+2`) e `ANDROID_HOME` = `%LOCALAPPDATA%\Android\Sdk` (non c'è `local.properties`).
- La build fallisce da sola se `INTERNET` entra nel manifest unito (task in `app/build.gradle.kts`).

## Aperto / da provare sul telefono
- Cambio tab con la nuova barra; barra che scompare e riappare entrando e uscendo da Impostazioni.
- Gesto «indietro» predittivo dai due bordi: lento, veloce, annullato.
- Con «Rimuovi animazioni» attivo: solo dissolvenze, nessun movimento.
- Benvenuto e Accesso negato con le nuove taglie di pulsanti e testi.

## Problemi noti
- Kotlin fermo a 2.4.21 finché Hilt non supporta i metadati 2.5.

## Prossima fase
02 — foto (`docs/fasi/02-foto.md`).

<!-- Questo file viene RISCRITTO a ogni /chiudi-fase, massimo 40 righe. -->
