# Architettura

## Base
- Un solo modulo `:app`, organizzato per pacchetti. Se la build diventa lenta si separano moduli in fase 13, non prima.
- Single-Activity, Compose, navigazione Compose con rotte tipizzate (`@Serializable`).
- MVVM con flusso unidirezionale: `XxxViewModel` espone un `StateFlow<XxxUiState>` immutabile; gli eventi arrivano come funzioni. Nessuna logica nei composable oltre allo stato visivo locale.
- Dependency injection: Hilt.
- Edge-to-edge sempre attivo; gesto «indietro» predittivo attivo (`android:enableOnBackInvokedCallback="true"`).
- `minSdk` 30 (servono le richieste di sistema per cestino e preferiti), `targetSdk` l'ultimo stabile. Vedi `DECISIONI.md`.

## Pacchetti (`app/src/main/java/<pacchetto>/`)
```
MainActivity.kt
ui/theme/        Color, Theme (schema colori + dinamico), Type (Roboto Flex), Shapes, Motion
ui/components/   componenti condivisi: barra titolo grande, barra di navigazione flottante,
                 cella media, foglio azioni, snackbar con annulla, ecc.
ui/nav/          rotte e NavHost
core/haptics/    Haptics: mappa evento → feedback (tabella in DESIGN.md § Aptica)
core/sound/      suoni brevi dell'app (rispettano la modalità silenziosa)
data/media/      lettura MediaStore, paging, miniature, richieste di sistema (cestino, preferiti, scrittura)
data/db/         Room: album, descrizioni, persone, volti, indice di ricerca
data/settings/   DataStore: tema, colori dinamici, colonne griglia, suoni, aptica, blocco privata
data/index/      indicizzazione sul telefono (WorkManager + ML Kit bundled + modello volti)
data/vault/      cartella privata: cifratura, archivio, sblocco
feature/<nome>/  una cartella per schermata: XxxScreen.kt, XxxViewModel.kt, componenti propri
```

## Librerie (versioni: le ultime stabili al momento della fase 00, annotate in DECISIONI.md)
| Bisogno | Scelta |
|---|---|
| UI | Compose BOM, `material3` con API Expressive |
| Navigazione | navigation-compose (rotte tipizzate) |
| Immagini e miniature video | Coil 3 (+ decoder video) |
| Video: riproduzione e modifica | Media3 ExoPlayer, Media3 Transformer |
| Database | Room |
| Impostazioni | DataStore Preferences |
| Lavori in background | WorkManager |
| Riconoscimento sul telefono | ML Kit **bundled**: image labeling, text recognition, face detection |
| Volti → persone | modello di embedding locale (TFLite/LiteRT) — **da decidere**, vedi DECISIONI |
| Cifratura | Tink (AEAD con chiave nel Keystore) |
| Sblocco | BiometricPrompt (androidx.biometric) |
| Metadati foto | androidx.exifinterface |

Ogni dipendenza nuova: controlla che non aggiunga `INTERNET` al manifest unito.

## Dati
- **Foto e video sono di MediaStore**: l'app non li copia. Chiave = id MediaStore.
- **Preferiti**: `MediaStore.createFavoriteRequest` (flag di sistema `IS_FAVORITE`).
- **Cestino**: `MediaStore.createTrashRequest` (30 giorni gestiti dal sistema). Ripristino con la stessa richiesta a `false`. Il sistema mostra una conferma: il design ne tiene conto (lo «Annulla» della snackbar avvia la richiesta inversa).
- **Modifiche ai file** (rimuovi posizione, sostituisci originale): `MediaStore.createWriteRequest`.
- **Room** contiene solo ciò che MediaStore non ha: album e contenuti, ordine album, descrizioni, persone e volti, etichette e testo per la ricerca, stato dell'indicizzazione.
- **Cartella privata**: il file viene cifrato nello spazio privato dell'app e l'originale rimosso con `createDeleteRequest`. Le miniature private restano solo in memoria.
- Accesso parziale (Android 14+, «Seleziona foto e video»): gestire `READ_MEDIA_VISUAL_USER_SELECTED` e la ri-selezione.

## Prestazioni (regole di scrittura)
- Griglie `LazyVerticalGrid` con `key` stabili e `contentType`; miniature dimensionate alla cella.
- Stato letto il più tardi possibile: offset e trasformazioni dentro `graphicsLayer {}` o `Modifier.offset { }` a lambda, mai valori che ricompongono a ogni frame.
- Nessun lavoro pesante sul thread principale: decodifica, ML, cifratura su `Dispatchers.Default`/`IO`.
- Baseline profile e controllo dei frame lenti in fase 13.
