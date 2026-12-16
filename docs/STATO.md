# Stato del progetto

**Fase corrente:** 01 — avvio (non iniziata)
**Ultima fase chiusa:** 00 — setup (2026-12-16)

## Ordine delle fasi
00 setup · 01 avvio · 02 foto · 03 visualizzatore · 04 video · 05 album e cestino · 06 ricerca e mappa · 07 ricordi · 08 privata · 09 editor foto · 10 editor video · 11 pulizia · 12 impostazioni · 13 rifinitura

## Fatto nella fase 00
- Progetto `it.rullino.galleria`: AGP 9.5.3, Gradle 9.9.4, Kotlin 2.4.21, Compose BOM 2026.12.00 (material3 1.5.0), Hilt, DataStore, navigation con rotte tipizzate.
- Tema «Rullino» chiaro/scuro, dinamico opzionale, schema viola privata, Roboto Flex, forme, `MotionScheme.expressive()`.
- Barra di navigazione flottante + FAB ricerca, titolo grande con pillola, pulsante a pillola, snackbar con «Annulla».
- `Haptics.perform(evento)` con tutta la tabella di DESIGN; schermata Debug (solo debug) per tema, aptica e snackbar.
- Rotte segnaposto per tutte le schermate delle fasi successive.
- Provato sul telefono: back predittivo, aptica, fluidità della barra.

## Come compilare (Windows, PowerShell)
- Servono `JAVA_HOME` = JDK 17 (`C:\Users\mschi\.jdks\jdk-17.0.21.1+2`) e `ANDROID_HOME` = `%LOCALAPPDATA%\Android\Sdk` (non c'è `local.properties`).
- La build fallisce da sola se `INTERNET` entra nel manifest unito (task in `app/build.gradle.kts`).

## Aperto / da provare sul telefono
- (vuoto)

## Problemi noti
- Gesto «indietro» predittivo: l'anteprima funziona, ma alla conferma la schermata sparisce di colpo invece di completare l'animazione. Da sistemare (probabilmente in fase 03 o 13).
- Kotlin fermo a 2.4.21 finché Hilt non supporta i metadati 2.5.

## Prossima fase
01 — avvio (`docs/fasi/01-*.md`).

<!-- Questo file viene RISCRITTO a ogni /chiudi-fase, massimo 40 righe. -->
