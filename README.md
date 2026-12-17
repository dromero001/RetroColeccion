🇪🇸 Español: [LEEME.md](LEEME.md)

# RetroColección

> An offline-first Android app to catalogue a physical video game collection, keep track of its second-hand market value and prepare resale listings — with on-device recognition, one-tap price lookups and no cloud AI.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![Room](https://img.shields.io/badge/Room-2.8.5%20%2B%20KSP-3DDC84)
![WorkManager](https://img.shields.io/badge/WorkManager-2.12-3DDC84)
![ML Kit](https://img.shields.io/badge/ML%20Kit-on--device-FF6F00)
![Coil](https://img.shields.io/badge/Coil-3-0A7BBB)
![AGP](https://img.shields.io/badge/AGP-9.5.3-02303A)
![Min SDK](https://img.shields.io/badge/minSdk-26%20%28Android%208.0%29-3DDC84)
![Target SDK](https://img.shields.io/badge/compileSdk-37.2-3DDC84)
![Version](https://img.shields.io/badge/version-3.6-blue)
![License: MIT](https://img.shields.io/badge/license-MIT-green)

*The app's UI, code identifiers and comments are in Spanish (it was built for a Spanish collector); this README and the
technical docs are in English. A Spanish version of this page is [LEEME.md](LEEME.md), and a step-by-step Spanish user
manual lives in [`docs/MANUAL_USUARIO.md`](docs/MANUAL_USUARIO.md).*

---

## The problem

Collectors of physical games (mostly Nintendo 3DS / DS, PAL Spain) who also buy and resell on Wallapop and Vinted end
up juggling spreadsheets, photo folders and browser tabs:

- **What is my collection actually worth today?** Prices for a loose cartridge, a complete-in-box copy and a sealed
  copy are very different, and they move every week.
- **Which copy is which?** Two copies of the same title can differ in condition, region, edition and what is included.
- **Did I make money?** Purchase price, sale price, shipping and fees are scattered across apps and e-mails.
- **Listing an item takes too long**: photos, title, description and a fair price, every single time.

RetroColección keeps one record per physical copy, with its photos and condition, and helps you value each copy:
**«Consultar precio en…»** opens the search for that exact game (title, platform and condition) on PriceCharting, eBay
sold listings, Wallapop, Vinted and RetroIndex in the browser, and you record its market value. The app only opens
links — it never reads those websites.

The code is built around a small `FuentePrecios` (*price source*) interface, so an automatic price source can be plugged
in as a Gradle product flavour. **An optional automatic price source is not included in this repository**; the public
build values the collection with the market values you enter.

## Features

**Catalogue**
- One entry per **physical copy** (several copies of the same title are allowed), each with its own photos, condition,
  region, edition, contents (box / manual / cartridge), extras, tags, notes and barcode.
- **Three item types** (DB v3): games, consoles (model, colour, serial number, with/without box) and peripherals.
- **Copy condition**: *Solo cartucho* (loose) / *Completo* (complete in box) / *Precintado* (sealed).
- 36 platforms out of the box (Nintendo, PlayStation, Xbox, SEGA, Neo Geo, Atari, 3DO).
- Sort and filter by name, value, potential profit, rarity, purchase date or price; filter by platform, condition,
  tag or "for sale".

**Photos and recognition — all on the device**
- **Auto-cropping photo** with Google's ML Kit Document Scanner: detects the edges of the box or cartridge, crops and
  fixes the perspective (also for gallery images). Rotate/crop editor and full-screen pinch-to-zoom viewer.
- After scanning, the **barcode (EAN/UPC) is read automatically** from the photos; an unknown one is looked up (number
  only) in the public UPCitemdb database to fill in the title.
- **Manual OCR** ("Reconocer el juego por las fotos"): ML Kit text recognition runs on the phone and proposes the title.
  When a price source with a catalogue is present, a custom scorer ranks catalogue titles, weighting larger text higher
  and tolerating badly-read stylised logos (e.g. `wLTRASUNN` → *Ultra Sun*).
- Live **barcode scanner** in the collection toolbar: tells you if you already own that game (and how many copies).

**Value, history and alerts**
- **Market value per copy**, entered by hand with the help of **«Consultar precio en…»** (PriceCharting, eBay sold
  listings on eBay Spain, Wallapop, Vinted, RetroIndex).
- **Collection value** = market value of each copy; items without one count at their purchase price.
- Every valuation is stored, with **charts** (custom Compose Canvas) of the collection value over time, tap-to-inspect
  and date filters (1M / 3M / 6M / 1Y / all / custom range).
- **Statistics**: value vs. investment, spent / earned / profit in a period, monthly purchases and sales, value per
  platform, best sales, biggest gainers and rarest items.
- With an automatic price source: per-game price history, a **nightly refresh** with WorkManager and **notifications**
  when a game reaches your target price or a wish drops below your maximum.

**Buying and selling**
- **Wish list** with your maximum price and the same price-lookup buttons; "¡Lo he comprado!" moves it into the
  collection.
- **Listing generator** for Wallapop / Vinted: title (length-capped), description, hashtags and price, all editable
  and copyable; photos are sent through the Android share sheet (neither marketplace offers a public listing API).
- **Sold items** with purchase price, sale price, selling costs and real profit; sales can be edited or undone.
- **Purchase import** (v3): reads a `compras_retrocoleccion.zip` (JSON + photos) produced by a companion desktop
  script; each line is one copy (bundles already split), editable before importing, with **duplicate detection**
  against manually added copies and idempotent re-imports.

**Your data and help**
- Everything is stored **only on the phone**. Full **backup / restore** to a ZIP (database + photos + covers), portable
  to another phone, and **CSV export** tuned for Spanish Excel.
- Delete with **Undo**; orphan photos are cleaned up at start-up.
- **In-app help** («Ayuda») with getting-started steps and a short section per feature, plus a skippable first-run
  guide. A unit test checks that every button named in the help exists in the UI.
- Four selectable **launcher icons** (activity aliases).

## Screenshots

Taken from the `publicaDemo` build: every game, cover and price is invented sample data.

| Collection | Game detail | Check the price at… | Wishlist |
|---|---|---|---|
| <img src="docs/capturas/coleccion.png" width="200" alt="Collection"> | <img src="docs/capturas/ficha.png" width="200" alt="Game detail"> | <img src="docs/capturas/consultar.png" width="200" alt="Check the price at"> | <img src="docs/capturas/deseos.png" width="200" alt="Wishlist"> |
| **Sold** | **Statistics** | **In-app help** | **Welcome guide** |
| <img src="docs/capturas/vendidos.png" width="200" alt="Sold"> | <img src="docs/capturas/estadisticas.png" width="200" alt="Statistics"> | <img src="docs/capturas/ayuda.png" width="200" alt="Help"> | <img src="docs/capturas/guia.png" width="200" alt="Welcome guide"> |

## Tech stack

| Area | Technology |
|---|---|
| Language | Kotlin 2.4.21 (coroutines, Flow), JVM target 17, core library desugaring |
| UI | Jetpack Compose (BOM 2026.12.00), Material 3, Navigation Compose, custom Canvas charts |
| Persistence | Room 2.8.5 + KSP 2.3.15 (schema v3, hand-written migrations), SharedPreferences |
| Background work | WorkManager 2.12 (`CoroutineWorker`, periodic, network constraint) — used with a price source |
| Networking | `HttpURLConnection` (UPCitemdb), Android intents for the price-lookup links |
| Images | Coil 3, Android Image Cropper (CanHub / vanniktech), ExifInterface, `FileProvider` |
| On-device ML | ML Kit Text Recognition (bundled), Barcode Scanning, Document Scanner, Code Scanner |
| Build | AGP 9.5.3 (built-in Kotlin), Gradle 9.9.3, product flavours, compileSdk 37.2, targetSdk 37, minSdk 26 |
| Tests | JUnit 4 (JVM, synthetic fixtures), AndroidX Test (instrumented: migration, backup, OCR, barcode) |

## Architecture

A deliberately small, single-module architecture: Compose screens observe Room `Flow`s and call a repository through a
tiny service locator (`RetroApp`). There are **no ViewModels**: long-running work that must survive navigation (the
collection valuation) lives in an application-scoped `Valorador` exposing a `StateFlow`. Price data comes through the
optional `FuentePrecios` interface; each Gradle flavour provides `FuenteDelSabor.crear()` (the public flavour returns
`null`).

```mermaid
flowchart TB
    subgraph UI["UI layer (Jetpack Compose, Material 3)"]
        Screens["Screens: Colección · Deseos · Vendidos · Estadísticas · Ajustes<br/>Detalle · Editar · Anuncio · Importar · Ayuda"]
        Charts["Graficas (Canvas) · VisorFotos · Filtros · ConsultarPrecio"]
    end

    subgraph State["State holders (app-scoped, no ViewModels)"]
        App["RetroApp<br/>(service locator via app())"]
        Val["Valorador<br/>StateFlow&lt;EstadoValoracion&gt;"]
    end

    subgraph Domain["Data / domain"]
        Repo["Repositorio<br/>valorarColeccion · importar · photos · undo"]
        Rules["Avisos · Estadisticas · Anuncios · Ayuda<br/>Importacion · Copia (ZIP/CSV)"]
        Prices["precios: FuentePrecios (optional)<br/>Busqueda · EnlacesPrecio"]
    end

    subgraph Storage["Local storage"]
        Room[("Room DB v3<br/>juegos · precios · deseos<br/>codigos · valoraciones")]
        Files[("filesDir<br/>fotos/ · caratulas/")]
    end

    subgraph Bg["Background (with a price source)"]
        WM["WorkManager<br/>PreciosNocturnos (~04:00)"]
        Notif["Notificaciones"]
    end

    subgraph Ext["Outside the app"]
        UPC["UPCitemdb<br/>(barcode → product name)"]
        Browser["Browser: PriceCharting · eBay ·<br/>Wallapop · Vinted · RetroIndex"]
    end

    subgraph ML["On-device ML (no cloud)"]
        Rec["ReconocedorLocal<br/>ML Kit OCR + barcode"]
        Scan["Google Document / Code Scanner"]
    end

    Screens --> App
    Screens --> Val
    Screens --> Rec
    Screens --> Scan
    Screens --> UPC
    Charts -. "Intent.ACTION_VIEW" .-> Browser
    App --> Repo
    Val --> Repo
    Repo --> Room
    Repo --> Files
    Repo --> Prices
    Repo --> Rules
    WM --> Repo
    WM --> Notif
    Room -. "Flow" .-> Screens
```

More detail (packages, flavours, ER diagram, key flows, tests) in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Interesting technical decisions

- **On-device ML Kit instead of a cloud LLM.** Version 1.0 briefly recognised games with a cloud vision model using a
  user-supplied API key; it was replaced the same day by ML Kit. Photos never leave the phone, it works offline, it
  costs nothing per request and there is no key to store. The trade-off (OCR on stylised logos is poor) is handled
  with a domain-specific scorer — edit-distance word matching, font-size weighting, penalties for missing words —
  calibrated with text actually read by ML Kit from real covers (`PruebaReconocedorTextoReal`).
- **Price lookups by link, not by scraping.** «Consultar precio en…» builds search URLs (`EnlacesPrecio`) and opens
  them with `Intent.ACTION_VIEW`; the user reads the price in the browser. No third-party site is read by the public
  build, there is nothing to break when a site changes, and no terms of use are put at risk.
- **Optional price source behind an interface, selected by product flavour.** `FuentePrecios` defines what an automatic
  source must provide (platforms, catalogue, game page with prices per condition, cover, links). Flavours share the
  same `applicationId` and signing key, so builds can be installed over each other without losing data. UI and help
  texts adapt to whether a source is present.
- **Barcode first, OCR on demand.** After the auto-crop scan only the barcode is used automatically (deterministic and
  fast); OCR is an explicit button. UPC-A codes are normalised to EAN-13 because ML Kit returns leading-zero EANs as
  12-digit UPC-A.
- **Lossless Room migrations, tested on a device.** The user keeps real data on the phone and installs each APK on top
  of the previous one, so every schema change ships with a hand-written `Migration` (v1 → v2 adds 13 columns and 3
  tables and seeds the price history; v2 → v3 adds item types and import provenance). `PruebaMigracion` builds a real
  v1 database and migrates it to v3, asserting every field.
- **Own signing key for in-place updates.** The app is sideloaded, not published on Google Play. Release builds are
  signed with a private keystore loaded from an untracked `keystore/firma.properties`; if it is missing the build
  falls back to the debug key, which would force an uninstall (and data loss).
- **Money as integer cents** (`Long`) everywhere, with Spanish formatting/parsing (`12,50 €`) isolated in `Dinero.kt`.
- **Safe file handling.** Backup restore and purchase import both validate canonical paths so a crafted ZIP cannot
  write outside its target folder (zip-slip); restore also rewrites absolute photo paths, including the JSON-escaped
  `\/` form, so a backup can move between phones.
- **Help that cannot drift from the UI.** Help texts name buttons between «»; `PruebaAyuda` fails if a named button no
  longer exists in the code.
- **Light release APK.** Release builds ship only ARM ABIs and take the barcode model from Google Play services
  (`releaseImplementation`), while debug builds bundle it so instrumented tests run on a Play-less emulator.

## Project structure

```
RetroColeccion/
├── app/
│   ├── build.gradle.kts                 # SDK levels, flavours, signing, dependencies
│   └── src/
│       ├── main/java/es/retrocoleccion/
│       │   ├── RetroApp.kt              # Application: DB, price source, repository, valuator, prefs
│       │   ├── MainActivity.kt          # NavHost, bottom bar (5 tabs), undo snackbar, first-run guide
│       │   ├── PreciosNocturnos.kt      # WorkManager worker + notifications (with a price source)
│       │   ├── ai/ReconocedorLocal.kt   # ML Kit OCR/barcode + title scoring
│       │   ├── data/                    # Room entities/DAO/migrations, repository, rules, backup, import, help texts
│       │   ├── precios/                 # FuentePrecios interface, fuzzy search, «Consultar precio en…» links
│       │   └── ui/                      # Compose screens, charts, scanners, sharing, theme
│       ├── publica/java/…/precios/      # Public flavour: no automatic price source
│       ├── test/                        # JVM tests + synthetic fixtures
│       └── androidTest/                 # Instrumented tests (migration, backup, OCR, barcode)
├── docs/                                # Architecture, requirements, user manual
├── CHANGELOG.md
├── LEEME.md                             # This page in Spanish
└── LICENSE                              # MIT
```

## Build and test

Requirements: JDK 17+ (JDK 21 used in development) and the Android SDK with platform **37.2** and build-tools 37.0.0.
Create `local.properties` with `sdk.dir=/path/to/android-sdk`.

```bash
./gradlew :app:assemblePublicaRelease          # APK in app/build/outputs/apk/publica/release/
./gradlew :app:assemblePublicaDebug            # debug APK (also includes x86 ABIs for emulators)
./gradlew :app:assemblePublicaDemo             # demo app (".demo", invented sample data) used for the screenshots
./gradlew :app:testPublicaDebugUnitTest        # JVM unit tests
./gradlew :app:connectedPublicaDebugAndroidTest   # instrumented tests (device/emulator)
```

Signing: put your own `keystore/firma.jks` and `keystore/firma.properties` (`storeFile`, `storePassword`, `keyAlias`,
`keyPassword`) in `keystore/` to sign release builds; without them the debug key is used. Never commit them.

Notes:
- With AGP 9 there is no `test…ReleaseUnitTest`; unit tests run on the debug variant.
- The document scanner and the live code scanner need Google Play services, so they cannot be tested on a plain
  emulator image.
- The app needs network access to `api.upcitemdb.com` (unknown barcodes); price lookups open in the browser.

## Tests

- **JVM (35 tests in 8 classes)**: fuzzy search over a synthetic catalogue, euro parsing and the «Consultar precio en…»
  URLs (`PruebaBusqueda`); the OCR scorer with synthetic lines and with real ML Kit output (`PruebaReconocedorLocal`,
  `PruebaReconocedorTextoReal`); listing generation, alert rules, statistics, CSV export, filters, UPCitemdb responses
  and EAN normalisation, purchase import and duplicate detection; help texts vs. real button labels (`PruebaAyuda`).
- **Instrumented**: `PruebaMigracion` (v1 → v2 → v3 without data loss), `PruebaCopia` (export and restore into a
  different folder with path rewriting), `PruebaOcrDispositivo` (ML Kit OCR on synthetic, text-only covers),
  `PruebaCodigosDispositivo` (EAN in a synthetic photo, no invented codes).
- All test images and fixtures are synthetic and generated for this project: no third-party artwork or page copies
  are included.

## Roadmap

- [ ] Publish signed APKs as GitHub Releases.
- [ ] Export the Room schema (`exportSchema = true`) and switch to `MigrationTestHelper`-based tests.
- [ ] Remember barcode → title in the public flavour too (today the barcode → page memory needs a price source).
- [ ] Introduce ViewModels / a DI container if the app grows beyond a single user.
- [ ] Optional English UI (string resources instead of literals).
- [ ] Verify on more real devices: notifications, Play-services scanners.

## Licence

Released under the [MIT License](LICENSE) — Copyright (c) 2026 David Romero.

The app's launcher and notification icons are original vector drawings made for this project; in-app icons come
from Google's Material Icons (Apache 2.0) via `androidx.compose.material:material-icons-extended`. Dependencies are
downloaded by Gradle under their own licences (AndroidX, Room, WorkManager, Coil and Android Image Cropper: Apache 2.0);
ML Kit and Google Play services are used under Google's terms. The Gradle wrapper is Apache 2.0.

## Trademarks

Nintendo, Nintendo 3DS, Nintendo DS, Game Boy, Pokémon, The Legend of Zelda, PlayStation, Xbox, SEGA, Pac-Man and the
other product, game and company names mentioned here (as well as Wallapop, Vinted, eBay, PriceCharting, UPCitemdb and
RetroIndex) are trademarks of their respective owners and are used only to describe compatibility and the sites the
app links to. This project is not affiliated with, sponsored or endorsed by any of them, and it contains no
third-party logos or artwork. The price-lookup buttons only open those sites' public search pages in the browser; the
app does not read or store their content.

## Author

**David Romero** — [github.com/dromero001](https://github.com/dromero001)
