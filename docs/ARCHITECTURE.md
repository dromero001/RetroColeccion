# RetroColección — Architecture

This document describes how the app is built as of **version 3.6** (`versionCode 20`, Room schema **v3**).
Identifiers are in Spanish in the code; English glosses are given in brackets where useful.

## 1. Overview

- **Single Gradle module** (`:app`), package / applicationId `es.retrocoleccion`.
- **Jetpack Compose** UI with Navigation Compose and Material 3.
- **No ViewModels and no DI framework.** `RetroApp` (the `Application`) creates the shared objects once and the
  screens obtain them with the `app()` helper (a minimal service locator). Screens observe Room `Flow`s with
  `collectAsState()` and keep UI state in `remember`/`rememberSaveable`.
- Work that must survive navigation — the collection valuation — runs in `Valorador`, an application-scoped object
  that exposes a `StateFlow<EstadoValoracion>`.
- Persistence: **Room** (SQLite) for structured data, private `filesDir` for photos and covers, `SharedPreferences`
  for a handful of settings.
- **Prices**: the market value of each copy is entered by hand, helped by **«Consultar precio en…»** links
  (`EnlacesPrecio`), or provided by an optional automatic **price source** behind the `FuentePrecios` interface.
  An automatic source is *not included* in this repository: the public flavour has none.
- Recognition: **ML Kit on the device** (text, barcodes) plus Google Play services' Document Scanner and Code Scanner.
- Background: one **WorkManager** periodic job (nightly prices), scheduled only when a price source exists.

All business rules that are worth testing live in plain Kotlin objects without Android dependencies (`Avisos`,
`Estadisticas`, `Anuncios`, `Importacion`, `Copia.csv`, `Busqueda`, `EnlacesPrecio`, `Ayuda`, the `ReconocedorLocal`
scorer).

## 2. Product flavours and the price source

```kotlin
flavorDimensions += "fuente"
productFlavors {
    create("publica") { dimension = "fuente" }   // no automatic price source
}
```

- A further flavour can add an automatic price source (an optional source is **not included** in this repository).
  Flavours share `applicationId` and the signing key, so one can be installed over the other without losing data.
- Each flavour provides `es.retrocoleccion.precios.FuenteDelSabor.crear(context): FuentePrecios?` in
  `src/<flavour>/java`. The public one returns `null`; `RetroApp.fuente` holds the result.
- Common code never depends on a concrete source: `Repositorio(context, db, fuente: FuentePrecios?)`, and screens read
  `app().fuente`. With `null`:
  - the page search, page card and pasted-link field are hidden in Editar, Deseos and Importar;
  - Editar shows an editable **«Valor de mercado (€)»** field (stored in `Juego.valorCent`), next to the
    «Consultar precio en…» buttons; price alerts are hidden;
  - `valorarColeccion` sums each copy's manual value (or its purchase price) and records a `Valoracion`;
  - the nightly job is not scheduled (and is cancelled if present); Ajustes shows a short «Precios» explanation;
  - OCR proposes a title (`ReconocedorLocal.tituloProbable`) instead of ranking catalogue pages;
  - help texts come from `Ayuda.secciones(null)` / `Ayuda.guia(null)`.
- Flavour-specific dependencies use flavour configurations (e.g. an HTML parser only for the flavour that needs it).

`FuentePrecios` (in `precios/FuentePrecios.kt`):

| Member | Purpose |
|---|---|
| `nombre`, `web`, `descripcion` | Name and texts for the UI («Precio X», «Buscar en X», Ajustes) |
| `plataformasGuardadas()`, `actualizarPlataformas()` | Platform list (falls back to the built-in `Plataformas.conocidas`) |
| `catalogo(plataforma, progreso)`, `catalogoGuardado()`, `borrarCatalogos()`, `catalogosGuardados()` | Per-platform catalogue for title search and OCR ranking |
| `descargarFicha(plataforma, slug)`, `descargarCaratula(url, destino)` | Game page with prices per condition, and its cover |
| `leerEnlace(enlace)`, `urlFicha(plataforma, slug)` | Pasted links ↔ page ids |

Data types shared by all sources: `Precio`, `Ficha`, `FichaCompleta`, `Catalogo`. Title search is source-independent
(`Busqueda.normalizar`, `Busqueda.parecido`, `Busqueda.buscar`).

## 3. Packages and files

### `es.retrocoleccion` (root)

| File | Responsibility |
|---|---|
| `RetroApp.kt` | `Application`: creates `BaseDatos`, the flavour's `FuentePrecios?`, `Repositorio`, `Valorador`, `Preferencias`, `ReconocedorLocal`; schedules (or cancels) the nightly job; deletes orphan photos at start-up. |
| `MainActivity.kt` | `NavHost` and bottom bar with 5 tabs (Colección, Deseos, Vendidos, Estadísticas, Ajustes); global «Deshacer» (undo) snackbar; first-run guide (`GuiaInicial`) until `Preferencias.guiaVista`, then the one-time notification permission request (Android 13+). Routes: `juego/{id}`, `editar/{id}?copiaDe=&codigo=&deseo=&tipo=`, `anuncio/{id}`, `deseo/{id}`, `importar`, `ayuda`. Four `activity-alias` entries provide the selectable launcher icons. |
| `PreciosNocturnos.kt` | `CoroutineWorker` that calls `Repositorio.valorarColeccion`, stores the result and posts notifications; retries up to 3 times. Also `Notificaciones` (channel `avisos-precio`). |

### `precios/` — price source contract and price lookups

| File | Responsibility |
|---|---|
| `FuentePrecios.kt` | `FuentePrecios` interface, shared data types and `Busqueda` (fuzzy title search: lower-case, accents stripped, `&` → `and`, Roman numerals → digits, stop-words; Jaccard + coverage + Dice bigrams). |
| `EnlacesPrecio.kt` | Builds the «Consultar precio en…» URLs from title, platform, condition and region: PriceCharting (adds «PAL» for PAL regions), eBay Spain sold + completed listings, Wallapop and Vinted searches (adds «completo» / «precintado»), RetroIndex (game page if known, otherwise the platform page — its site search is not linked). |
| `src/publica/…/FuenteDelSabor.kt` | Public flavour: `crear()` returns `null`. |

### `data/` — model, persistence and business rules

| File | Responsibility |
|---|---|
| `Modelos.kt` | Room entities `Juego`, `PrecioHistorico`, `Deseo`, `CodigoBarras`, `Valoracion`; enums `Estado` (condition) and `Tipo` (item type); `Plataformas` (36 built-in platforms + ones discovered at runtime); `Region` / `VERSIONES_DE_CAJA` (box language versions with their code and Nintendo of Europe triangle colour) and `REGIONES` (their names, the value stored in `Juego.region`). Computed properties on `Juego`: `gananciaCent`, `gananciaPotencialCent`, `valorColeccionCent`, `valoradoPorCompra`, `contenido`, `imagen`. |
| `BaseDatos.kt` | `@Database` (version 3, `exportSchema = false`), `JuegoDao`, `Conversores` (photo lists stored as JSON arrays; enums stored by key), `MIGRACION_1_2`, `MIGRACION_2_3`. DB file: `coleccion.db`. |
| `Repositorio.kt` | Data access, photo files (`filesDir/fotos`), covers (`filesDir/caratulas`), delete-with-undo, sell / undo sale, purchase import, page download and **`valorarColeccion`** (§5.2). |
| `Valorador.kt` | Runs a valuation outside the screens and publishes progress/result/error as a `StateFlow`. |
| `Avisos.kt` | Price alert rules (owned item reaches target; wish drops to max). Fire once per crossing, re-arm when the price crosses back. |
| `Estadisticas.kt` | Pure computation for the Statistics tab (period, per month, per platform, top lists). |
| `Anuncio.kt` | Listing generator (`Anuncios.generar`): ≤ 50-char title, description by condition, hashtags by platform family, price = asking price or market value. |
| `Copia.kt` | Backup ZIP (`info.json` + `coleccion.db` + `fotos/` + `caratulas/`), restore with zip-slip protection and photo-path rewriting, CSV export for Spanish Excel (`;`, decimal comma, UTF-8 BOM); the page URL column is filled through a lambda. |
| `Importacion.kt` | `CompraImportable` and `Importacion`: parse `compras.json`, filter already-imported purchases, find possible duplicates, convert a purchase to a `Juego`. |
| `CodigosExternos.kt` | `normalizarEan` (12-digit UPC-A → EAN-13) and the `Upcitemdb` client (trial endpoint; `Encontrado` / `NoEncontrado` / `Limite` / `Error`). |
| `Ayuda.kt` | Help content for both variants (`guia(fuente)`, `secciones(fuente)`), summarised from the user manual. Fixed button names are written between «» and checked against the UI by `PruebaAyuda`. |
| `Preferencias.kt` | Nightly switch, last nightly run and its result, last backup date, guide seen, notification-permission-asked flag. |
| `Dinero.kt` | Money helpers: cents ↔ `"12,50 €"`, signed amounts, parsing user input. |

### `ai/ReconocedorLocal.kt` — on-device recognition

- `leerFotos`: ML Kit Text Recognition (Latin, bundled model) → lines with their relative font size.
- `leerCodigos`: ML Kit Barcode Scanning (EAN-13/8, UPC-A/E) on the photos, normalised to EAN-13.
- `sugerir`: scores catalogue titles — for each title word, best match among read words (edit distance, also at the
  start/end of words glued together), weighted by font size; −0.5 per missing word; plus line similarity and a bonus
  when the title appears contiguously. `claro`: auto-select only if the top score is ≥ 1.2 and ≥ 0.3 above the second.
- `tituloProbable`: best-guess title from the largest text (used without a catalogue).

### `ui/` — Compose UI

| File | Responsibility |
|---|---|
| `screens/PantallaColeccion.kt` | Summary card (value, investment, profit, «Calcular valor actual»), type selector (Juegos / Consolas / Periféricos), search, filters, list, barcode scan and help in the toolbar, valuation history. |
| `screens/PantallaEditar.kt` | Add/edit a copy: type, platform, title, page search (with a source), condition and contents, photos (auto-crop scan, camera, gallery, rotate/crop), recognition, barcode, prices (read-only source price or manual market value), «Consultar precio en…», sale, alert. |
| `screens/PantallaDetalle.kt` | Photo gallery + full-screen viewer, prices and «Consultar precio en…», data, price history (with a source), sell / edit sale / undo sale / edit / delete / add another copy / prepare listing. |
| `screens/PantallaDeseos.kt` | Wish list and wish editor (`PantallaDeseo`) with price-lookup buttons, «¡Lo he comprado!». |
| `screens/PantallaVendidos.kt`, `PantallaEstadisticas.kt`, `PantallaAnuncio.kt` | Sold items, statistics, listing editor. |
| `screens/PantallaImportar.kt` | Purchase import: pick ZIP, review/correct each purchase, duplicates, import with progress. |
| `screens/PantallaAjustes.kt` | Help entries, recognition note, prices (nightly job and catalogues with a source; explanation without), backup/restore/CSV, import, launcher icon. |
| `screens/PantallaAyuda.kt` | Help screen (collapsible sections, «Ver la guía de inicio») and `GuiaInicial`, the skippable first-run guide. |
| `screens/Filtros.kt`, `Historial.kt`, `DialogoBorrar.kt` | Sort/filter model and bar, price history, delete dialog. |
| `ConsultarPrecio.kt` | `ConsultarPrecio(...)`: one button per site opening `EnlacesPrecio` URLs with `Intent.ACTION_VIEW`; `nombrePrecio()` for labels. |
| `Graficas.kt` | Canvas line chart with tap-to-inspect, legend, bars, date range filter (1M/3M/6M/1Y/all/custom). |
| `Recorte.kt`, `Codigos.kt` | Google ML Kit Document Scanner (base mode, gallery import, JPEG, up to 10 pages) and Code Scanner. |
| `Exportar.kt`, `GuardarFotos.kt`, `VisorFotos.kt`, `Iconos.kt`, `Comunes.kt`, `theme/Tema.kt` | Sharing and gallery, full-screen viewer, launcher icon switch, shared composables, theme. |

## 4. Data model

All tables live in `coleccion.db`. Money is stored as integer cents; dates as epoch milliseconds (`dia` = epoch day).
The `juegos` table holds **every physical item** (games, consoles, peripherals) — the name is historical, as is the
column `slugRetroIndex`, which stores the page id of the price source (null without one).

```mermaid
erDiagram
    JUEGOS {
        long id PK
        string titulo
        string plataforma
        string slugRetroIndex "nullable; price-source page id"
        string estado "suelto | completo | nuevo"
        string tipo "juego | consola | periferico (v3)"
        string fotos "JSON array of local paths"
        long precioCompraCent
        long fechaCompra
        string region
        string edicion
        bool tieneCaja
        bool tieneManual
        bool tieneCartucho
        string extras
        string etiquetas
        string codigoBarras "EAN-13"
        string genero
        string lanzamiento
        string descripcion
        string rareza
        string caratula "local path"
        long valorCent "market value"
        bool valorEstimado
        long valorFecha
        bool vendido
        long precioVentaCent
        long fechaVenta
        long gastosVentaCent
        bool aLaVenta
        long precioAnuncioCent
        long alertaPrecioCent
        long alertaAvisadaCent
        string modelo "v3"
        string color "v3"
        string numeroSerie "v3"
        string origenCompra "v3; import id"
        long creado
    }
    PRECIOS {
        long id PK
        string plataforma
        string slug
        string estado
        long dia "UNIQUE(plataforma, slug, estado, dia)"
        long fecha
        long cent
        bool estimado
    }
    DESEOS {
        long id PK
        string titulo
        string plataforma
        string slugRetroIndex
        string estado
        long precioMaxCent
        long valorCent
        bool valorEstimado
        long valorFecha
        string caratula
        string rareza
        string notas
        long creado
        long avisadoCent
    }
    CODIGOS {
        string ean PK
        string plataforma
        string slug
        string titulo
    }
    VALORACIONES {
        long id PK
        long fecha
        long totalCent
        long invertidoCent
        int juegosConPrecio
        int juegosSinPrecio
    }

    JUEGOS }o..o{ PRECIOS : "same (plataforma, slug, estado)"
    DESEOS }o..o{ PRECIOS : "same (plataforma, slug, estado)"
    CODIGOS |o..o{ JUEGOS : "ean = codigoBarras"
```

There are no foreign keys: relations are logical, through the natural key *(platform, page id)*. This lets price
history be shared by every copy and wish of the same game, and survive deletes.

**Derived values** (not stored):

- `valorColeccionCent = valorCent ?: precioCompraCent ?: 0` — what an item contributes to the collection value.
- `gananciaCent = precioVenta − precioCompra − gastosVenta` (realised profit).
- `gananciaPotencialCent = valorCent − precioCompra` (profit if sold today at its market value).

**Files** in `filesDir`: `fotos/foto_<ts>_<rnd>.jpg`, `caratulas/<plat>_<slug>.img` (shared by all copies).

## 5. Key flows

### 5.1 Adding a game

```mermaid
sequenceDiagram
    actor U as User
    participant E as PantallaEditar
    participant S as Document Scanner (Play services)
    participant R as ReconocedorLocal (ML Kit)
    participant Repo as Repositorio
    participant UPC as UPCitemdb
    participant B as Browser

    U->>E: «Añadir juego» → «Foto con recorte automático»
    E->>S: start scanner
    S-->>E: cropped JPEGs → copied to filesDir/fotos
    E->>R: leerCodigos(fotos)  (automatic)
    E->>UPC: lookup(ean)  (number only)
    UPC-->>E: product name → title
    opt «Reconocer el juego por las fotos» (manual)
        E->>R: leerFotos(fotos) → tituloProbable / sugerir(catalogue)
    end
    U->>E: condition, purchase price
    U->>B: «Consultar precio en…» (PriceCharting, eBay, Wallapop, Vinted, RetroIndex)
    U->>E: «Valor de mercado (€)», «Guardar»
    E->>Repo: guardar(juego)
```

With a price source the flow adds: known barcode → page (`codigos` table), catalogue search or pasted link, download
of the page (data, cover, price for the condition, read-only), and «Guardar» remembers barcode → page.

### 5.2 Valuation and nightly update

`Repositorio.valorarColeccion` runs from «Calcular valor actual» (via `Valorador`), after an import, and — only with a
price source — from the nightly `PreciosNocturnos` job (daily, first run at the next 04:00, 3 h flex, network
required).

- Without a source: each copy counts its manual market value, or its purchase price; a `Valoracion` (total, invested,
  counts) is stored for the history chart.
- With a source: one request per distinct *(platform, page)* shared by copies and wishes, at most 3 in parallel; the
  three condition prices are stored in `precios` (one row per day), each copy and wish is updated and checked against
  `Avisos`, and notifications are posted. If every request fails the job retries (up to 3 attempts); a page that
  cannot be read keeps its last stored price.

### 5.3 Schema migration

The user installs each APK over the previous one and keeps real data, so destructive migration is never used.

| From → To | Changes |
|---|---|
| 1 → 2 | 13 new columns in `juegos` (region, edition, contents, extras, tags, barcode, selling costs, for-sale flag and price, alert fields) with defaults; loose items get `tieneCaja = tieneManual = 0`; new tables `precios` (+ unique index), `deseos`, `codigos`; the last known price of each linked game is copied into `precios` as the first history point. |
| 2 → 3 | `tipo` (default `'juego'`), `modelo`, `color`, `numeroSerie`, `origenCompra`. |

Process for a future v4: bump `version`, write `MIGRACION_3_4` (copy the `CREATE` statements Room generates in
`app/build/generated/ksp/<variant>/.../BaseDatos_Impl.kt` because the schema is not exported), add it to
`addMigrations`, extend `PruebaMigracion` and run it on a device before shipping.

### 5.4 Purchase import

1. A companion desktop script (not in this repository) builds `compras_retrocoleccion.zip` = `compras.json`
   (`"app": "RetroColeccion-compras"`) + `fotos/`.
2. `Importacion.leer` validates and parses it; `pendientes` hides purchases whose `origen` is already stored in
   `juegos.origenCompra`; `posiblesDuplicados` pairs purchases with manually-added copies of the same item and
   condition, closest date+price first, each copy used once. Duplicates start unchecked.
3. The user corrects type/platform/condition (and page, with a source) per line, then `Repositorio.importar` copies
   the photos (rejecting paths outside the extracted folder), inserts the items and a valuation runs. Without a
   source, page ids in the file are dropped.

### 5.5 Backup and restore

`Copia.exportar` checkpoints the WAL, then zips the DB, photos and covers plus `info.json` (app id, date, absolute
base path, DB version). `Copia.restaurar` extracts to a temp dir with zip-slip checks, validates `info.json`, closes
the DB, replaces DB/photos/covers and rewrites stored absolute paths (both `/` and JSON-escaped `\/` forms) when the
base path differs. The app then restarts.

## 6. Testing

| Suite | Location | What it covers |
|---|---|---|
| `PruebaBusqueda` | `src/test` | Fuzzy title search over a synthetic catalogue (`catalogo_3ds.tsv`, names only), euro parsing, «Consultar precio en…» URLs. |
| `PruebaReconocedorLocal`, `PruebaReconocedorTextoReal` | `src/test` | OCR scorer with synthetic lines and with text actually read by ML Kit from real covers (garbled logos, editions, English titles, auto-pick threshold). |
| `PruebasV2` | `src/test` | Alert rules (fire once, re-arm), wish alerts, value fallback to purchase price, profit with costs, statistics per period/month, CSV, filters and sorting. |
| `PruebaAnuncios` | `src/test` | Listing title/description/price, title truncation. |
| `PruebaCodigosExternos` | `src/test` | UPCitemdb response parsing, UPC-A → EAN-13, barcode name → catalogue entry. |
| `PruebaImportacion` | `src/test` | Import file parsing, rejection of other files, idempotency, duplicate pairing, conversion to `Juego`, consoles in CSV. |
| `PruebaAyuda` | `src/test` | Every «button» named in the help (both variants) exists as a string in the app code; variant texts; guide length. |
| `PruebaMigracion` | `src/androidTest` | Builds a v1 DB by hand and opens it with Room v3 through both migrations, asserting all fields and new defaults. |
| `PruebaCopia` | `src/androidTest` | Export + restore into a different base folder, photos and rewritten paths. |
| `PruebaOcrDispositivo` | `src/androidTest` | ML Kit OCR on synthetic, text-only covers + suggestions against the synthetic catalogue. |
| `PruebaCodigosDispositivo` | `src/androidTest` | ML Kit reads the EAN from a synthetic back cover and finds none on a synthetic front cover. |

Unit tests run per flavour (`testPublicaDebugUnitTest`); flavour-specific tests live in `src/test<Flavour>/`.
Instrumented tests use the debug variant, which bundles the barcode model so they can run without Google Play; the
Play-services scanners themselves need a real device.

## 7. Build configuration highlights

- AGP 9.5.3 with built-in Kotlin (no `org.jetbrains.kotlin.android` plugin), Compose compiler plugin, KSP for Room.
- `compileSdk = release(37) { minorApiLevel = 2 }`, `targetSdk 37`, `minSdk 26`, Java/Kotlin target 17,
  core library desugaring.
- Flavour dimension `fuente`, same `applicationId` and signing config for every flavour.
- Build type `demo` (only `publicaDemo`): `applicationIdSuffix ".demo"`, debug key; `src/demo/` adds a
  `ContentProvider` that, on an empty database, loads invented sample data with synthetic covers (`DatosDemo`).
- Release: ARM ABIs only, no minification, signed with `signingConfigs.propia` when `keystore/firma.properties`
  exists, otherwise the debug key.
- `releaseImplementation` barcode scanning from Play services vs. `debugImplementation` bundled model.
- `gradle.properties` caps the daemon at 2 GB.
