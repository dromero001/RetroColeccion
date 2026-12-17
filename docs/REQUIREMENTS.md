# RetroColección — Requirements

Requirements as implemented in **version 3.6**. They were gathered iteratively from the single end user (a collector
who also resells on Wallapop and Vinted), who tested every build on his own phone. Each requirement has a short
acceptance criterion; *[device]* marks criteria covered by an instrumented test, *[JVM]* by a unit test, *[manual]*
by manual checking on a phone.

## 1. Scope and actors

- **User**: one person, Spanish-speaking, with a physical collection mainly of Nintendo 3DS / DS games (PAL Spain).
- **External systems**: UPCitemdb (public barcode database), Google Play services (Document Scanner, Code Scanner,
  barcode model), Wallapop and Vinted apps (only through Android sharing/intents), and the websites opened by
  «Consultar precio en…» (PriceCharting, eBay, Wallapop, Vinted, RetroIndex) — only as browser links. An automatic
  price source is optional and not included in the public build (*[source]* marks requirements that apply only with one).
- **Out of scope**: multi-user sync, Google Play distribution, publishing listings automatically, cloud storage.

## 2. Functional requirements

### Catalogue

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RF-01 | The user can add, edit and delete items of type **Juego** (game), **Consola** (console) or **Periférico** (peripheral). | Collection shows a Juegos / Consolas / Periféricos selector with counts; each type has its own form; consoles store model, colour, serial number and with/without box. |
| RF-02 | Each entry represents **one physical copy**; several copies of the same title are allowed. | «Añadir otra copia» creates a new entry pre-filled from an existing one; the list shows the number of copies. |
| RF-03 | Each game copy has a **condition**: *Solo cartucho*, *Completo* or *Precintado*. | The condition is used in the price-lookup searches and, *[source]*, selects the price used for the value. |
| RF-04 | The user can record contents (box, manual, cartridge), extras, region, edition, tags, notes and barcode. | Fields are saved and shown in the detail screen and in the CSV export. |
| RF-05 | *[source]* The user can link a game to its page in the price source by searching the title (fuzzy suggestions) or by pasting the page URL. | A title that differs slightly (accents, Roman numerals, missing words) still appears among the suggestions *[JVM]*. |
| RF-06 | *[source]* Linking downloads name, cover, genre, release date, description, rarity and prices; downloaded data can be corrected by hand except the source price. | After linking, fields are filled; the source price field is read-only. |
| RF-07 | Changing the platform of a saved game clears the old page, cover and price and, *[source]*, reopens the search on the new platform. | No data from the previous platform remains visible. |
| RF-08 | The collection can be searched, sorted (name, value, potential profit, rarity, purchase date, purchase price) and filtered (platform, condition, tag, for sale; *[source]* without page). | Filter/sort results match expectations *[JVM]*; a "showing X of Y · value" line appears when filtered. |
| RF-09 | Deleting an item can be **undone**. | A snackbar with «Deshacer» restores the item with its photos; photos are deleted only after the snackbar is dismissed. |

### Photos and recognition

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RF-10 | Each copy can have photos from an **auto-cropping scanner**, the camera or the gallery; photos can be rotated and cropped. | Scanner returns cropped, perspective-corrected JPEGs; editor rotates/crops/flips. *[manual]* |
| RF-11 | **Three photos are recommended, not required.** | The counter shows "n/3 recomendadas"; saving with fewer photos (or none) is allowed (since 3.4). |
| RF-12 | After an auto-crop scan, **only the barcode is read automatically**. | An unknown EAN is looked up in UPCitemdb and its name fills the title (*[source]*: a known EAN loads its page; the name is searched in the catalogue); no OCR runs automatically. |
| RF-13 | **OCR is manual**: «Reconocer el juego por las fotos» reads the photo text on the device and proposes the title (*[source]*: ranks catalogue pages). | *[source]* Only links automatically when one candidate clearly wins (score ≥ 1.2 and ≥ 0.3 over the next) *[JVM]*. OCR pipeline verified on a device with synthetic covers *[device]*; tolerance to badly-read real logos verified with recorded ML Kit output *[JVM]*. |
| RF-14 | *[source]* Barcodes are **learned**: when a game with a barcode and a page is saved, the EAN → page mapping is stored. | Scanning the same EAN later loads the page without network. |
| RF-15 | UPC-A (12 digits) and EAN-13 versions of the same code are treated as the same code. | `normalizarEan("045496472580") == "0045496472580"` *[JVM]*; EAN read from a photo *[device]*. |
| RF-16 | The collection toolbar has a **live barcode scanner** that tells whether the item is already owned. | 0 matches → new entry with the code; 1 → opens it; several → lists them. |
| RF-17 | Photos can be viewed full-screen with swipe and zoom, and saved to the phone's gallery. | Pinch and double-tap zoom work; photos appear in `Pictures/RetroColeccion`. |

### Prices, value and alerts

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RF-20 | Each item has a purchase price and a sale price (manual) and a **market value**: entered by hand in «Valor de mercado (€)», or *[source]* filled automatically and not editable. | Entering a sale price moves the item to *Vendidos*. |
| RF-21 | **Collection value** = sum of each copy's market value; copies without one (and consoles and peripherals) count at **purchase price**. | `valorColeccionCent` falls back to purchase price *[JVM]*; the result dialog lists games counted at purchase price. |
| RF-22 | **«Consultar precio en…»** on each game and wish opens, in the browser, the search for its title, platform and condition on PriceCharting, eBay (sold listings, eBay Spain), Wallapop, Vinted and RetroIndex. The app never reads those sites. | URLs built by `EnlacesPrecio` *[JVM]*: PAL adds «PAL» on PriceCharting; complete/sealed add «completo»/«precintado»; RetroIndex opens the game page if known, otherwise the platform page. |
| RF-23 | *[source]* Prices are read **on demand** («Calcular valor actual») and **every night** (~04:00, with network); if a page cannot be read, the last stored price is kept. | Nightly job scheduled with WorkManager, can be switched off in Ajustes; last run and result are shown. Without a source the job is not scheduled. |
| RF-24 | Every valuation stores a collection valuation record; *[source]* also the **price history** of the three conditions per page and day. | Unique per (platform, page, condition, day); charts show the series with date filters. |
| RF-25 | *[source]* The user can set a **target price** on an owned game and a **maximum price** on a wish; a notification is sent when crossed. | Fires once per crossing and re-arms when the price crosses back *[JVM]*. |
| RF-26 | The collection summary shows the **current value** (last stored prices) and warns when the collection changed since the last valuation. | Adding or importing items updates the summary; an import triggers a valuation (since 3.3). |
| RF-27 | **Statistics**: value vs. investment, spent / earned / profit in a period, purchases and sales per month, value per platform, best sales, biggest gainers, rarest items. | Numbers match a hand-computed sample *[JVM]*. |

### Selling and buying

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RF-30 | Mark an item as **sold** with price, date and selling costs; edit or undo the sale. | Profit = sale − purchase − costs *[JVM]*; undo returns it to the collection. |
| RF-31 | Mark an item as **for sale** with an asking price. | Visible in the detail and usable as a filter. |
| RF-32 | **Prepare a listing** for Wallapop or Vinted: generated title (≤ 50 chars), description and price, editable and copyable; photos shared via Android. | Title truncated with "…" *[JVM]*; «Enviar fotos» opens the share sheet; «Abrir» opens the app or website. No direct publication (no public API). |
| RF-33 | **Wish list** with condition, maximum price and price-lookup buttons (*[source]*: source price); «¡Lo he comprado!» moves it to the collection. | The wish is removed after saving the new copy. |
| RF-34 | **Import purchases** from `compras_retrocoleccion.zip` (JSON + photos). | Other files are rejected *[JVM]*; each line is one copy with total paid price; already-imported purchases do not appear again *[JVM]*; possible duplicates are shown unchecked and each manual copy covers at most one purchase *[JVM]*. |

### Data management

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RF-40 | **Backup** everything (items, photos, covers, wishes, history) to a ZIP chosen by the user, and **restore** it on the same or another phone. | Restored photos open on a different base path *[device]*; non-backup files are rejected without changing data. |
| RF-41 | **Export to CSV** readable by Spanish Excel. | `;` separator, decimal comma, UTF-8 BOM, includes type/model/colour/serial *[JVM]*. |
| RF-42 | Choose among four **launcher icons**. | Only the selected alias is enabled. |
| RF-43 | **In-app help** with getting-started steps and a short section per feature, reachable from the Collection toolbar and from Settings. | Help names buttons with their exact labels *[JVM]*. |
| RF-44 | A short **first-run guide** that can be skipped and viewed again from Help or Settings. | Shown once; «Saltar», «Anterior», «Siguiente», «Empezar»; the notification permission is requested after it. Help and guide texts adapt to whether a price source is present *[JVM]*. |

## 3. Non-functional requirements

### Performance

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-01 | *[source]* A valuation makes **one request per distinct page**, at most 3 concurrently. | Copies and wishes of the same game share the request. |
| RNF-02 | *[source]* Platform catalogues are cached on the device and refreshed at most **weekly**. | Title search works instantly after the first download. |
| RNF-03 | The valuation keeps running when the user changes tab. | Progress persists via `Valorador`'s `StateFlow`. |
| RNF-04 | Release APK size stays around **35 MB**. | ARM-only ABIs; barcode model from Play services in release. |

### Offline operation

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-10 | All collection data is usable **without network**. | Browsing, editing, statistics, backup and CSV work offline. |
| RNF-11 | Recognition runs **on the device**. | OCR and photo barcode reading work in airplane mode. |
| RNF-12 | Network failures degrade gracefully. | UPCitemdb quota exhaustion is reported, not fatal; *[source]* valuation keeps last prices and the nightly job retries up to 3 times. |

### Privacy and security

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-20 | **No cloud AI** (no Claude API or similar) and no account. | No API keys in the app; photos are never uploaded. |
| RNF-21 | Data is stored only in the app's private storage. | DB, photos and covers under the app's `filesDir`; uninstalling deletes them (backups are the user's responsibility). |
| RNF-22 | Only the **barcode number** is sent to UPCitemdb; the public build reads no other website. | Verified by code review of `Upcitemdb.buscar`; price lookups are `Intent.ACTION_VIEW` links. |
| RNF-23 | Imported/restored ZIPs cannot write outside their target folder. | Canonical-path checks in `Copia.restaurar` and `Repositorio.importar`. |
| RNF-24 | Signing key and personal purchase data are **never committed**. | `keystore/`, `app/src/main/assets/compras/` and `local.properties` are git-ignored. |
| RNF-25 | Minimal permissions. | `INTERNET`, `POST_NOTIFICATIONS`, `WRITE_EXTERNAL_STORAGE` only up to API 28; scanners need no camera permission. |
| RNF-26 | The repository contains no third-party artwork, logos or copied web pages. | Launcher/notification icons are original vectors; test images and fixtures are synthetic; brand names appear only descriptively. |

### Price sources

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-30 | Prices from third-party sites are consulted by **opening links**, not by reading the sites. | `ConsultarPrecio` only starts `Intent.ACTION_VIEW`. |
| RNF-31 | Any optional automatic price source must respect the site's `robots.txt` and terms, identify itself and limit load. | It implements `FuentePrecios` in its own flavour; nothing in the common code depends on it. |

### Compatibility

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-40 | Android **8.0 (API 26)** or newer; targets API 37. | `minSdk 26`, `targetSdk 37`, compiled against 37.2. |
| RNF-41 | Features that depend on Google Play services fail gracefully without them. | Manual photo/gallery and typing the title remain available. |
| RNF-42 | Notification permission requested once on Android 13+; Ajustes warns if notifications are disabled. | |

### Signing and updates

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-50 | Every release is signed with the **same private key**, so it installs over the previous version without losing data. | `apksigner verify --print-certs` shows the expected certificate fingerprint; without the keystore the build falls back to the debug key (not installable over). |
| RNF-51 | Every release bumps `versionCode` and `versionName`. | Monotonic `versionCode` (20 at 3.6). |

### Data migrations

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-60 | Every Room schema change ships with a **lossless migration**; destructive fallback is never used. | `PruebaMigracion` migrates a hand-built v1 database to v3 keeping every value *[device]*. |
| RNF-61 | Restoring a backup from an older schema version works. | Room applies the migrations when the restored DB is opened. |

### Maintainability and localisation

| ID | Requirement | Acceptance criteria |
|---|---|---|
| RNF-70 | Code, comments and UI are in **Spanish**. | |
| RNF-71 | Business rules are plain Kotlin, testable on the JVM. | `Avisos`, `Estadisticas`, `Anuncios`, `Importacion`, `Copia.csv`, `Busqueda`, `EnlacesPrecio`, `Ayuda` and the OCR scorer have unit tests. |
| RNF-73 | The price source is **optional and pluggable** by product flavour, with the same `applicationId` and signing key. | The public flavour builds and passes all JVM tests without any source. |
| RNF-72 | Money uses integer cents. | No floating-point amounts in storage. |
