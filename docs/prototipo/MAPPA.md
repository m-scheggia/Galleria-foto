# Mappa del prototipo

`index.html` è il prototipo completo da aprire **nel browser** (per la persona). Claude non lo legge: usa le parti in `codice/`, e solo quando le specifiche della fase non bastano. Le parti sono codice web di riferimento: descrivono cosa succede, **non** vanno tradotte riga per riga.

Le righe sono lunghe: cerca con Grep un nome preciso (es. `S.viewer=`, `function ipanel`, `vfav:`) e leggi solo l'intervallo che serve.

| File | ~token | Contenuto | Nomi utili da cercare |
|---|---|---|---|
| `00-stile-base.css` | 6k | forme (poligoni), stili base, barra nav, chip | `--s-cookie9`, `.nav`, `.chip` |
| `01-stile-app.css` | 3.7k | colori (variabili `--bg`, `--pri`…), griglia, fogli, dialoghi, token motion | `#scr{`, `.light`, `--m-fs` |
| `02-dati-e-motore.js` | 1.9k | dati finti, stato, salvataggio | `RAW`, `PEOPLE`, `init()` |
| `03-suoni-aptica.js` | 0.8k | tabella aptica e suoni | `const FB=` |
| `04-animazioni-interrompibili.js` | 1.1k | molla generica, zoom con pizzico | `sprA`, `zoomable` |
| `05-overlay.js` | 1.2k | fogli, dialoghi, snackbar, condividi | `layer(`, `snack(`, `share(` |
| `06-router-transizioni.js` | 3.2k | navigazione, transizioni, barra navigazione flottante | `function trans(`, `syncNav`, `ctIn` |
| `07-componenti.js` | 0.8k | cella media, titolo grande, pillola titolo, burst preferito | `const cell=`, `burst(` |
| `08-avvio.js` | 2.1k | benvenuto, permessi, indicizzazione | `S.main=`, `S.perm=`, `S.index=` |
| `09-foto.js` | 2.3k | griglia, filtri, pizzico colonne, selezione | `S.foto=`, `fgrid`, `cols(`, `setSel` |
| `10-visualizzatore-info-video.js` | 8.4k | visualizzatore, pannello info, lettore video | `S.viewer=`, `vshift`, `vr(`, `function ipanel`, `infoBody`, `S.video=` |
| `11-editor-foto.js` | 2.3k | editor foto | `S.edit=`, `ADJ`, `PRE`, `epan` |
| `12-editor-video.js` | 2.8k | editor video a clip | `S.vedit=`, `vtl(` |
| `13-privata.js` | 1.5k | blocco PIN, sblocco, contenuto privato | `S.lock=`, `unlock(`, `S.priv=` |
| `14-album-cestino.js` | 2.3k | album, dettaglio, cartelle, cestino | `S.album=`, `S.adet=`, `S.trash=` |
| `15-ricerca-mappa.js` | 3.1k | ricerca, mappa | `S.search=`, `srch(`, `S.map=` |
| `16-ricordi.js` | 1.6k | ricordi, presentazione | `S.mem=`, `slides(` |
| `17-pulizia.js` | 1.2k | pulizia | `S.clean=`, `cleanHero` |
| `18-impostazioni.js` | 1.8k | impostazioni | `S.set=` |
| `19-azioni.js` | 6.2k | tutte le azioni dei pulsanti (`nome:` → cosa fa) | il valore di `data-a` del pulsante |
| `20-barra-prototipo.js` | 1.1k | solo strumenti del prototipo: **ignorare** | |

Elementi del prototipo che sono **solo ripieghi web** e non vanno portati: motore delle molle e del trascinamento fatti a mano, gestione manuale della tastiera, salvataggio in `localStorage`, scorrimento tra foto ricostruito, ottimizzazioni di stili (`SS(`, `will-change`), barra in cima «Prototipo di test».
