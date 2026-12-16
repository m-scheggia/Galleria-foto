# Design

Leggi solo la sezione che serve. Il prototipo è il riferimento visivo: `docs/prototipo/MAPPA.md`.

## Colori
Tema predefinito «Rullino» (mandarino, lime, viola), scuro di base. Con «Colori dallo sfondo» attivo si usa lo schema dinamico di sistema (`dynamicDarkColorScheme`/`dynamicLightColorScheme`) e i ruoli sotto vengono dal sistema.

| Ruolo M3 | Scuro | Chiaro | Uso nel prototipo |
|---|---|---|---|
| surface / background | #15110E | #FFF8F4 | sfondo pagine |
| surfaceContainerLow | #221C17 | #F8EBE2 | fogli, pannello info |
| surfaceContainer | #251F1A | #F4E6DC | dialoghi, riquadri informativi |
| surfaceContainerHigh | #2F2822 | #F1E4DB | barra navigazione, pulsanti a pillola in alto |
| surfaceContainerHighest | #3A322B | #E6D6CA | barra di ricerca, toolbar selezione |
| onSurface | #F3E9E1 | #221A14 | testo |
| onSurfaceVariant | #D6C6B9 | #53443A | testo secondario |
| outline (testo terziario) | #B9A99C | #85736A | didascalie |
| outlineVariant | #5C4F45 | #D3C3B8 | bordi chip, separatori |
| primary / onPrimary | #FF8A4C / #2B0E00 | idem | azione principale, tab attiva, preferito |
| primaryContainer / on | #FFDBC9 / #3A1300 | #FFC7A8 / #3A1300 | «Modifica», FAB secondari |
| accento testo (link, icone righe) | #FFB38A | #9A3E00 | |
| tertiary / onTertiary (lime) | #D4F25A / #1E2600 | idem | FAB ricerca, chip selezionato, condividi, Pulizia |
| tertiaryContainer / on | #3C4A00 / #E6FF8F | #DDF59A / #2C3700 | etichette («9.302 locali»), velocità video |
| error / errorContainer / on | #FFB4AB / #93000A / #FFDAD6 | | elimina, cestino |
| viola (cartella privata) | #C8B2FF / #22005D | | contenitore #4B2F94 / #E9DDFF |

- **Cartella privata**: schema proprio viola su fondo #120F17 (surfaceContainer #221B2C), indipendente da tema e colori dinamici.
- **Visualizzatore, lettore e editor**: sempre scuri (fondo #0B0908), anche con tema chiaro.

## Tipografia
- Font: **Roboto Flex** variabile (assi peso e larghezza), incluso nell'app.
- Titolo pagina: 40/46 sp, peso 850, larghezza 151. Si compatta scorrendo (vedi Componenti).
- Titoli di sezione: 20 sp, peso 750, larghezza 125. Titoli dialogo/foglio: 22/28 sp, peso 800, larghezza 125.
- Testo: 14–16 sp, peso 400–600. Numeri che cambiano (tempo video, valore slider): cifre tabellari.
- Usa gli stili «emphasized» di M3 Expressive dove esistono invece di pesi fissi.

## Forme
- **MaterialShapes** di M3 Expressive (verifica i nomi nella versione in uso): biscotto 9 e 12 lati, fiore, sole, quadrifoglio, «puffy», arco. Usate per: copertine album, volti, pulsante preferito (cerchio → sole quando attivo), pulsante play dei ricordi, indicatore di caricamento, puntini del PIN.
- Angoli: contenitore griglia 24 dp con celle 4 dp e spazio 3 dp; card 20–28 dp; fogli 32 dp in alto; dialoghi 28 dp; barre e pulsanti a pillola (piena).
- Gruppi di righe (impostazioni, dettagli): angoli esterni 20 dp, interni 4 dp, spazio 3 dp.
- Pressione: i pulsanti **cambiano forma** (pillola → angoli più squadrati) con la molla *fast spatial*, più lo state layer di sistema. Nessun rimpicciolimento.

## Componenti ricorrenti
- **Barra di navigazione flottante** in basso: pillola alta 68 dp, margini 16 dp, con 3 voci (Foto, Album, Ricordi); la voce attiva si allarga con etichetta e indicatore pieno che scorre (*fast spatial*), l'icona fa un piccolo guizzo. A destra, staccato, il **FAB ricerca** lime 68 dp, angoli 26 dp. Sopra, una sfumatura dal fondo. Si nasconde in selezione e nelle schermate interne.
- **Titolo grande** a sinistra in alto e pulsanti a pillola 48 dp in alto a destra. Dopo ~56 dp di scorrimento compare una **pillola titolo** in alto (tocco = torna in cima).
- **Snackbar** con «Annulla» per ogni azione distruttiva o di spostamento.
- **Fogli dal basso** (`ModalBottomSheet`) per menu e scelte; **dialoghi** per conferme distruttive.
- Componenti Expressive da usare dove il prototipo li imita: toolbar flottante (azioni del visualizzatore, toolbar selezione), gruppi di pulsanti connessi (strumenti editor, scelta tema), split button («Salva copia ▾», «Ripristina | Svuota»), indicatore di caricamento a forme, progresso ondulato (video, analisi, pulizia).

## Motion
Schema: `MotionScheme.expressive()`. Valori (rigidità / smorzamento) — sono quelli del prototipo:

| Token | Molla | Usare per |
|---|---|---|
| fastSpatial | 800 / 0.6 | elementi piccoli: forme pulsanti, switch, indicatore navigazione, chip, preferito |
| defaultSpatial | 380 / 0.8 | pannelli, fogli, dialoghi, pannello info, FAB → barra ricerca, ritorno dopo trascinamento |
| slowSpatial | 200 / 0.8 | movimenti grandi, a tutto schermo |
| fastEffects | 3800 / 1 | colori, state layer, icone piene/vuote |
| defaultEffects | 1600 / 1 | dissolvenze di contenuti |
| slowEffects | 800 / 1 | dissolvenze lente, sfondi |

- Le transizioni tra schermate seguono i pattern M3 (asse condiviso avanti/indietro, container transform cella → visualizzatore, fade through tra le tab).
- Lo scorrimento tra foto usa il comportamento di aggancio di `HorizontalPager` (predefinito, senza rimbalzo).
- Con «Rimuovi animazioni» attivo nel sistema: niente movimenti, solo dissolvenze brevi.

## Aptica
Una funzione centrale `Haptics.perform(evento)`. Primitive di composizione solo se il dispositivo le supporta (`areAllPrimitivesSupported`), altrimenti la costante semplice più vicina. Rispetta l'interruttore «Vibrazioni».

| Evento | Feedback Android |
|---|---|
| sblocco cartella privata | composizione CLICK · CLICK · THUD |
| blocco cartella | LOW_TICK + THUD leggero |
| cifra del PIN | KEYBOARD_TAP |
| PIN errato | REJECT |
| preferito attivato | QUICK_RISE + CLICK |
| pressione lunga (inizio selezione) | LONG_PRESS |
| selezione trascinando, una cella in più | SEGMENT_TICK |
| pizzico griglia: cambio colonne | GESTURE_THRESHOLD_ACTIVATE |
| cambio mese scorrendo | SEGMENT_FREQUENT_TICK |
| slider editor, ogni 10 unità | CLOCK_TICK |
| slider sullo 0 | CONFIRM |
| dividi clip video | CONFIRM |
| maniglia di taglio agganciata | SEGMENT_TICK |
| pulizia completata | SLOW_RISE → CLICK |
| interruttore on / off | TOGGLE_ON / TOGGLE_OFF |

## Suoni
Brevi, solo con «Suoni dell'app» attivo, muti in modalità silenziosa: sblocco (lucchetto che si apre), blocco (scatto), preferito (pop morbido), dividi clip (forbici), pulizia completata (arpeggio breve).
