# Changelog

All notable changes to RetroColección, reconstructed from the git history. Versions follow `versionName` in
`app/build.gradle.kts` (the `versionCode` is shown in brackets). Dates are commit dates (2026).

## [3.8] (22) — 2026-12-18
### Fixed
- **Old region values keep their old meaning.** Before 3.7, «PAL Europa» meant any non-Spanish European copy and
  «PAL España» any Spanish copy; 3.7 showed them (and wrote them in the sale text) as the EUR and ESP box versions. They
  are now generic again — no code, no triangle, unchanged in the sale text — and the specific versions have their own
  names: «PAL España, solo español» (ESP) and «PAL Europa multilingüe» (EUR, «Varios idiomas (según el juego)»).
- The spine triangle has an outline, so dark blue (NOE) is visible in the dark theme and yellow (EAP, SCN) in the light one.
### Changed
- Manual and help: how to choose when the version is unknown, and the French third-party (fuchsia) triangle.
- `PruebaRegiones` checks the whole code and colour table, the generic values and the region line of the sale text.

## [3.7] (21) — 2026-12-18
### Added
- `publicaDemo` build variant (applicationId `es.retrocoleccion.demo`, «RetroColección demo», debug key): on an empty
  database it loads invented sample data — fictitious titles, synthetic covers (a colour and the title as text),
  prices, sold items, wishes and a valuation history — for the README screenshots.
- **Box version with Nintendo of Europe's coloured triangle**: the region list now names each European language
  version by its box code and spine triangle — PAL España (ESP, pink), PAL España y Portugal (EAP), PAL Europa (EUR,
  multilingual), PAL Italia (ITA), PAL Francia (FRA), PAL Alemania (NOE), PAL Reino Unido (UKV), PAL Holanda (HOL),
  PAL Portugal (POR) and PAL nórdica (SCN). The picker and the detail screen show the triangle; the sale text adds the
  code («PAL Italia (ITA)»). Source of the colours: nanaky.eu/NintendoTriangles.html. Stored values are unchanged (no
  migration): «PAL España» and «PAL Europa» keep their text.
- `PruebaRegiones` (stored values still valid, one code and colour per European version).

## [3.6] (20) — 2026-12-17
### Added
- **«Consultar precio en…»** on each game (detail and edit screens) and wish: opens in the browser the search for its
  title, platform and condition on PriceCharting (adds «PAL» for PAL copies), eBay Spain sold listings, Wallapop,
  Vinted and RetroIndex. The app only opens the links; it does not read those sites.
- Product flavours sharing `applicationId` and signing key; the **price source is now optional** behind the
  `FuentePrecios` interface (`precios/`). Without a source (public flavour) the market value of each game is entered
  by hand («Valor de mercado (€)»), the collection value uses it, page search / alerts / nightly job are hidden, OCR
  proposes a title and help texts adapt. An optional automatic source is not included in the public repository.
- `PruebaBusqueda` (fuzzy search, euros, price-lookup URLs) and help tests for both variants.
### Changed
- Fuzzy title search moved to the common `Busqueda`; data types `Precio`, `Ficha`, `FichaCompleta`, `Catalogo` moved to
  `precios/`. Recognition and search tests use a synthetic catalogue of names (`catalogo_3ds.tsv`).
- CSV columns «Valor de mercado» / «Fecha valor» / «Ficha»; filter label «Valor de mercado».

## [3.5] (19) — 2026-12-17
### Added
- **In-app help**: «Ayuda» screen with «Primeros pasos» and short sections per feature (adding a game with the
  scanner/barcode, photos, condition, prices and collection value, selling, wish list, import, backups,
  settings, FAQ), reachable from the help icon in Colección and from Ajustes («Ver la ayuda»).
- **First-run guide** (5 pages, «Saltar» / «Anterior» / «Siguiente» / «Empezar»), shown once — also once after updating —
  and repeatable with «Ver la guía de inicio». The notification permission is now requested after the guide.
- `PruebaAyuda`: every button named in the help must exist in the UI code.
### Changed
- Launcher icons «Portátil clásica» and «Mando» redrawn as generic, original designs, and the dual-screen icon's
  buttons made single-colour, so no icon resembles a specific commercial console or controller.
### Tests
- Price-source HTML fixtures replaced by minimal synthetic pages (same structure, invented prices and texts); cover
  images used by the device OCR test replaced by synthetic text-only images; purchase-import test data anonymised.
### Docs
- Portfolio documentation: `README.md`, Spanish `LEEME.md` (the former user guide moved into
  `docs/MANUAL_USUARIO.md`), `docs/ARCHITECTURE.md`, `docs/REQUIREMENTS.md`, this changelog, MIT `LICENSE` and a
  trademarks notice.

## [3.4] (18) — 2026-12-13
### Changed
- Three photos per copy are now a **recommendation**, not a requirement: the counter shows "n/3 recomendadas" but
  saving with fewer photos is allowed.

## [3.3] (17) — 2026-12-13
### Changed
- The collection summary shows the **current value** (last stored market value of each copy, or its purchase
  price) and the resulting profit, and warns when the collection changed since the last valuation.
### Added
- Importing purchases triggers a valuation automatically.

## [3.2] (16) — 2026-12-13
### Removed
- The purchases bundled inside the 3.1 APK and the first-launch import screen (APK back to ~34 MB). Data already
  imported is kept; Settings → «Importar compras» remains for new files. Database stays at v3.

## [3.1] (15) — 2026-12-13
### Added
- One-off: the APK bundled the user's purchases and showed the import screen on first launch. The bundled file was
  never committed (personal data, git-ignored).

## [3.0] (14) — 2026-12-13
### Added
- **Item types**: games, consoles and peripherals, with a type selector in Collection and a dedicated form for
  consoles/peripherals (model, colour, serial number, with/without box). They count at purchase price.
- **Purchase import** (Settings → «Importar compras») from `compras_retrocoleccion.zip`: one line per copy, editable
  type/platform/condition/page before importing, possible-duplicate detection, no re-imports.
- CSV export includes type, model, colour and serial number.
- Tests: `PruebaImportacion`; `PruebaMigracion` extended to v1 → v3.
### Changed
- **Room database v3** with lossless migration (`tipo`, `modelo`, `color`, `numeroSerie`, `origenCompra`).
### Docs
- `CLAUDE.md` with project context for new development sessions (2026-12-12).

## [2.7] (13) — 2026-12-04
### Added
- Photos shown uncropped in the detail screen; full-screen viewer with swipe, pinch and double-tap zoom.

## [2.6] (12) — 2026-12-04
### Fixed
- Changing the platform of a saved game now clears the old page, cover and price from the
  external price source (not included in the public version) and reopens the search on the new platform.

## [2.5] (11) — 2026-12-04
### Changed
- After an auto-crop scan only the **barcode** is used automatically; reading the photo text (OCR) becomes a manual
  button («Reconocer el juego por las fotos»). If the game already has a page, scanning only fills in the code.

## [2.4] (10) — 2026-12-04
### Added
- Unknown barcodes are looked up in the public **UPCitemdb** database (number only) and the product name is used to
  search the catalogue of the external price source (not included in the public version); daily free-quota limit
  handled.
- Device test for reading barcodes from photos.
### Fixed
- Barcodes are always stored as **EAN-13** (ML Kit returns leading-zero codes as 12-digit UPC-A).

## [2.3] (9) — 2026-12-04
### Added
- Barcodes (EAN/UPC) are read from the scanned photos with ML Kit; known codes load their page directly and existing
  copies are reported. Release builds use the Play-services barcode model (lighter APK); debug builds bundle it.

## [2.2] (8) — 2026-12-04
### Added
- Automatic recognition after scanning: if one candidate clearly stands out (score ≥ 1.2 and 0.3 above the second) it
  is linked directly; otherwise options are shown. *(Narrowed to barcode-only in 2.5.)*

## [2.1] (7) — 2026-12-04
### Added
- **Auto-cropping photo** with ML Kit Document Scanner (edge detection, crop, perspective correction, gallery import,
  no camera permission, no colour filters).

## [2.0.1] (6) — 2026-12-03
### Changed
- Items without a market price count at their **purchase price** in the collection value; if the external price source
  (not included in the public version) cannot be read during a valuation, the last stored price is used.
### Fixed
- Backup restore now rewrites photo paths stored with JSON-escaped slashes (`\/`) (found by a device test).
- Instrumented test methods must return `Unit` to be run by JUnit.

## [2.0] (5) — 2026-12-03
### Added
- **Room database v2** with lossless migration, tested on a device.
- **Nightly price refresh** from the external price source (not included in the public version) with WorkManager, per-game and per-condition **price history**, and **notifications**
  when a game reaches your target price or a wish drops below your maximum.
- **Charts** of collection value and per-game price with date filters.
- **Statistics** tab.
- **Wish list** with maximum price and «¡Lo he comprado!».
- Extended item data: contents, extras, region, edition, tags, barcode, for-sale flag and asking price, selling costs,
  price alert.
- Live barcode scanner that remembers the page of each code.
- Sorting and filtering of the collection.
- **Backup** to ZIP (restorable on another phone) and **CSV** export.

## [1.3] (4) — 2026-12-03
### Added
- «Editar juego» on any game (sold or not), «Editar venta» for sold games, long-press menu with Edit / Delete.

## [1.2] (3) — 2026-12-03
### Added
- Delete with **Undo**; photos are removed only once undo is no longer possible; orphan photos cleaned at start-up.

## [1.1] (2) — 2026-12-03
### Added
- Photo editor (rotate, crop, flip, zoom), save photos to the gallery.
- «Preparar anuncio» screen: generated title, description and price for Wallapop / Vinted, share photos, open the
  marketplace app or website.

## [1.0] (1) — 2026-12-03
### Added
- First version: catalogue of games linked to pages of an external price source (not included in the public version)
  with fuzzy title search or a pasted URL, condition, photos, purchase/sale prices, value of the collection, sold
  items, selectable launcher icon, signed release builds.
- Game recognition from photos. The very first commit used a cloud vision model with a user-supplied API key; on the
  same day it was replaced by **on-device ML Kit** text recognition with a custom scorer tolerant to badly-read logos,
  removing any API key from the app.
