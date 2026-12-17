🇬🇧 English: [README.md](README.md)

# RetroColección

> App Android que funciona sin conexión para catalogar una colección de videojuegos físicos, llevar su valor de
> segunda mano y preparar anuncios de venta, con reconocimiento en el propio móvil, consulta de precios con un toque y
> sin IA en la nube.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)
![Room](https://img.shields.io/badge/Room-2.8.5%20%2B%20KSP-3DDC84)
![WorkManager](https://img.shields.io/badge/WorkManager-2.12-3DDC84)
![ML Kit](https://img.shields.io/badge/ML%20Kit-en%20el%20m%C3%B3vil-FF6F00)
![Coil](https://img.shields.io/badge/Coil-3-0A7BBB)
![AGP](https://img.shields.io/badge/AGP-9.5.3-02303A)
![Min SDK](https://img.shields.io/badge/minSdk-26%20%28Android%208.0%29-3DDC84)
![Target SDK](https://img.shields.io/badge/compileSdk-37.2-3DDC84)
![Versión](https://img.shields.io/badge/versi%C3%B3n-3.6-blue)
![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-green)

*La interfaz, el código y los comentarios están en español. Esta página es la versión en español del
[README.md](README.md); la documentación técnica (`docs/ARCHITECTURE.md`, `docs/REQUIREMENTS.md`) está en inglés y el
manual paso a paso para el usuario está en [`docs/MANUAL_USUARIO.md`](docs/MANUAL_USUARIO.md).*

---

## El problema

Quien colecciona juegos físicos (sobre todo Nintendo 3DS / DS, PAL España) y además compra y revende en Wallapop y
Vinted acaba saltando entre hojas de cálculo, carpetas de fotos y pestañas del navegador:

- **¿Cuánto vale hoy mi colección?** Un cartucho suelto, una copia completa y una precintada tienen precios muy
  distintos, y cambian cada semana.
- **¿Qué copia es cuál?** Dos copias del mismo título pueden diferir en estado, región, edición y lo que incluyen.
- **¿He ganado dinero?** Precio de compra, de venta, envío y comisiones están repartidos entre apps y correos.
- **Anunciar algo lleva demasiado**: fotos, título, descripción y un precio razonable, cada vez.

RetroColección guarda una ficha por copia física, con sus fotos y su estado, y te ayuda a valorar cada copia:
**«Consultar precio en…»** abre en el navegador la búsqueda de ese juego (título, plataforma y estado) en
PriceCharting, los vendidos de eBay, Wallapop, Vinted y RetroIndex, y tú apuntas su valor de mercado. La app solo
abre enlaces: nunca lee esas webs.

El código se apoya en una interfaz pequeña, `FuentePrecios`, para poder enchufar una fuente automática de precios como
sabor de Gradle. **La fuente de precios automática es opcional y no se incluye en este repositorio**; la versión
pública valora la colección con los valores de mercado que escribes.

## Funciones

**Catálogo**
- Una entrada por **copia física** (se admiten varias copias del mismo título), cada una con sus fotos, estado, región,
  edición, contenido (caja / manual / cartucho), extras, etiquetas, notas y código de barras.
- **Tres tipos de artículo** (BD v3): juegos, consolas (modelo, color, número de serie, con o sin caja) y periféricos.
- **Estado de la copia**: *Solo cartucho* / *Completo* / *Precintado*.
- 36 plataformas de serie (Nintendo, PlayStation, Xbox, SEGA, Neo Geo, Atari, 3DO).
- Ordenar por nombre, valor, ganancia posible, rareza, fecha o precio de compra; filtrar por plataforma, estado,
  etiqueta o «a la venta».

**Fotos y reconocimiento, todo en el móvil**
- **Foto con recorte automático** con el escáner de documentos de ML Kit: detecta los bordes de la caja o el cartucho,
  recorta y endereza la perspectiva (también con fotos de la galería). Editor para girar y recortar y visor a pantalla
  completa con zoom.
- Tras escanear, el **código de barras (EAN/UPC) se lee solo** en las fotos; si es nuevo se consulta (solo el número)
  en la base de datos pública UPCitemdb para rellenar el título.
- **OCR a mano** («Reconocer el juego por las fotos»): ML Kit lee el texto en el móvil y propone el título. Con una
  fuente de precios que tenga catálogo, un puntuador propio ordena sus títulos, dando más peso a las letras grandes y
  tolerando logotipos mal leídos (p. ej. `wLTRASUNN` → *Ultra Sun*).
- **Lector de códigos** en la barra de Colección: dice si ya tienes ese juego (y cuántas copias).

**Valor, historial y avisos**
- **Valor de mercado de cada copia**, escrito a mano con ayuda de **«Consultar precio en…»** (PriceCharting, vendidos
  de eBay España, Wallapop, Vinted, RetroIndex).
- **Valor de la colección** = valor de mercado de cada copia; lo que no lo tiene cuenta por lo que pagaste.
- Cada valoración se guarda, con **gráficas** (Canvas de Compose) de la evolución del valor, toque para ver valores y
  filtro de fechas (1M / 3M / 6M / 1A / todo / periodo a elegir).
- **Estadísticas**: valor frente a inversión, gastado / cobrado / ganancia del periodo, compras y ventas por mes, valor
  por plataforma, mejores ventas, más revalorizados y más raros.
- Con una fuente automática de precios: historial de precio por juego, **actualización nocturna** con WorkManager y
  **avisos** cuando un juego llega a tu precio o un deseo baja de tu máximo.

**Comprar y vender**
- **Lista de deseos** con tu precio máximo y los mismos botones de consulta de precio; «¡Lo he comprado!» lo pasa a la
  colección.
- **Generador de anuncios** para Wallapop / Vinted: título (longitud limitada), descripción, etiquetas y precio,
  editables y copiables; las fotos se envían con el menú Compartir de Android (ninguna de las dos tiene API pública
  para publicar).
- **Vendidos** con precio de compra, de venta, gastos y ganancia real; las ventas se pueden corregir o deshacer.
- **Importar compras** (v3): lee un `compras_retrocoleccion.zip` (JSON + fotos) que genera un script de escritorio;
  una línea por copia (los lotes ya vienen partidos), editables antes de importar, con **detección de duplicados** y
  sin repetir lo ya importado.

**Tus datos y la ayuda**
- Todo se guarda **solo en el móvil**. **Copia de seguridad / restauración** completa en ZIP (base de datos + fotos +
  carátulas), válida para otro móvil, y **exportación a CSV** para Excel en español.
- Borrar con **Deshacer**; las fotos huérfanas se limpian al arrancar.
- **Ayuda dentro de la app** («Ayuda») con primeros pasos y una sección corta por función, y una guía breve la primera
  vez (se puede saltar). Una prueba unitaria comprueba que cada botón que nombra la ayuda existe en las pantallas.
- Cuatro **iconos de la app** a elegir.

## Capturas

Capturas de la variante demo (`publicaDemo`): juegos, carátulas y precios son datos inventados.

| Colección | Ficha del juego | Consultar precio en… | Deseos |
|---|---|---|---|
| <img src="docs/capturas/coleccion.png" width="200" alt="Colección"> | <img src="docs/capturas/ficha.png" width="200" alt="Ficha del juego"> | <img src="docs/capturas/consultar.png" width="200" alt="Consultar precio en"> | <img src="docs/capturas/deseos.png" width="200" alt="Deseos"> |
| **Vendidos** | **Estadísticas** | **Ayuda** | **Guía de inicio** |
| <img src="docs/capturas/vendidos.png" width="200" alt="Vendidos"> | <img src="docs/capturas/estadisticas.png" width="200" alt="Estadísticas"> | <img src="docs/capturas/ayuda.png" width="200" alt="Ayuda"> | <img src="docs/capturas/guia.png" width="200" alt="Guía de inicio"> |

## Tecnologías

| Área | Tecnología |
|---|---|
| Lenguaje | Kotlin 2.4.21 (corrutinas, Flow), JVM 17, desugaring |
| Interfaz | Jetpack Compose (BOM 2026.12.00), Material 3, Navigation Compose, gráficas propias en Canvas |
| Persistencia | Room 2.8.5 + KSP 2.3.15 (esquema v3, migraciones escritas a mano), SharedPreferences |
| Segundo plano | WorkManager 2.12 (`CoroutineWorker` periódico, con red), con fuente de precios |
| Red | `HttpURLConnection` (UPCitemdb), intents de Android para los enlaces de consulta de precio |
| Imágenes | Coil 3, Android Image Cropper (CanHub / vanniktech), ExifInterface, `FileProvider` |
| ML en el móvil | ML Kit Text Recognition (modelo incluido), Barcode Scanning, Document Scanner, Code Scanner |
| Compilación | AGP 9.5.3 (Kotlin integrado), Gradle 9.9.3, sabores, compileSdk 37.2, targetSdk 37, minSdk 26 |
| Pruebas | JUnit 4 (JVM, datos sintéticos), AndroidX Test (en dispositivo: migración, copia, OCR, códigos) |

## Arquitectura

Arquitectura pequeña a propósito, en un solo módulo: las pantallas de Compose observan los `Flow` de Room y llaman al
repositorio a través de un localizador de servicios mínimo (`RetroApp`). **No hay ViewModels**: el trabajo largo que
debe sobrevivir a la navegación (la valoración de la colección) vive en `Valorador`, con ámbito de aplicación y un
`StateFlow`. Los precios llegan por la interfaz opcional `FuentePrecios`; cada sabor de Gradle aporta
`FuenteDelSabor.crear()` (el público devuelve `null`).

```mermaid
flowchart TB
    subgraph UI["Interfaz (Jetpack Compose, Material 3)"]
        Screens["Pantallas: Colección · Deseos · Vendidos · Estadísticas · Ajustes<br/>Detalle · Editar · Anuncio · Importar · Ayuda"]
        Charts["Graficas (Canvas) · VisorFotos · Filtros · ConsultarPrecio"]
    end

    subgraph State["Estado (ámbito de aplicación, sin ViewModels)"]
        App["RetroApp<br/>(localizador con app())"]
        Val["Valorador<br/>StateFlow&lt;EstadoValoracion&gt;"]
    end

    subgraph Domain["Datos / dominio"]
        Repo["Repositorio<br/>valorarColeccion · importar · fotos · deshacer"]
        Rules["Avisos · Estadisticas · Anuncios · Ayuda<br/>Importacion · Copia (ZIP/CSV)"]
        Prices["precios: FuentePrecios (opcional)<br/>Busqueda · EnlacesPrecio"]
    end

    subgraph Storage["Almacenamiento local"]
        Room[("Room BD v3<br/>juegos · precios · deseos<br/>codigos · valoraciones")]
        Files[("filesDir<br/>fotos/ · caratulas/")]
    end

    subgraph Bg["Segundo plano (con fuente de precios)"]
        WM["WorkManager<br/>PreciosNocturnos (~4:00)"]
        Notif["Notificaciones"]
    end

    subgraph Ext["Fuera de la app"]
        UPC["UPCitemdb<br/>(código → nombre del producto)"]
        Browser["Navegador: PriceCharting · eBay ·<br/>Wallapop · Vinted · RetroIndex"]
    end

    subgraph ML["ML en el móvil (sin nube)"]
        Rec["ReconocedorLocal<br/>OCR + códigos con ML Kit"]
        Scan["Escáner de documentos / códigos de Google"]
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

Más detalle (paquetes, sabores, diagrama entidad-relación, flujos y pruebas) en
[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) (en inglés).

## Decisiones técnicas

- **ML Kit en el móvil en lugar de un modelo de IA en la nube.** La versión 1.0 reconoció juegos durante unas horas con
  un modelo de visión en la nube y una clave de API del usuario; se sustituyó el mismo día por ML Kit. Las fotos no
  salen del móvil, funciona sin conexión, no cuesta nada por consulta y no hay clave que guardar. La pega (el OCR lee
  mal los logotipos estilizados) se compensa con un puntuador propio calibrado con texto que ML Kit leyó de carátulas
  reales (`PruebaReconocedorTextoReal`).
- **Consultar precios con enlaces, no leyendo webs.** «Consultar precio en…» construye las direcciones de búsqueda
  (`EnlacesPrecio`) y las abre con `Intent.ACTION_VIEW`; el precio se mira en el navegador. La versión pública no lee
  ninguna web de terceros, no se rompe si una web cambia y no pone en riesgo sus condiciones de uso.
- **Fuente de precios opcional tras una interfaz, elegida por sabor.** `FuentePrecios` define lo que debe dar una
  fuente automática (plataformas, catálogo, ficha con precio por estado, carátula, enlaces). Los sabores comparten
  `applicationId` y firma, así que se instalan uno encima del otro sin perder datos. Los textos y la ayuda se adaptan a
  si hay fuente o no.
- **Primero el código de barras, el OCR bajo petición.** Tras escanear solo se usa automáticamente el código; el OCR es
  un botón. Los UPC-A se normalizan a EAN-13 porque ML Kit devuelve como UPC-A de 12 dígitos los EAN que empiezan por 0.
- **Migraciones de Room sin pérdida, probadas en dispositivo.** Cada cambio de esquema lleva su `Migration` escrita a
  mano (v1 → v2: 13 columnas y 3 tablas nuevas; v2 → v3: tipos de artículo y origen de las compras importadas).
  `PruebaMigracion` crea una base de datos v1 real y la lleva a v3 comprobando cada campo.
- **Firma propia para actualizar sin perder datos.** La app se instala a mano (no está en Google Play). La release se
  firma con un almacén de claves privado que se carga de `keystore/firma.properties` (fuera del repositorio); sin él se
  usa la clave de depuración y la APK no se podría instalar encima.
- **Dinero en céntimos enteros** (`Long`), con el formato español (`12,50 €`) aislado en `Dinero.kt`.
- **Ficheros seguros.** Restaurar una copia e importar compras comprueban las rutas canónicas (zip-slip); al restaurar
  se corrigen las rutas absolutas de las fotos, también las escapadas en JSON (`\/`), para poder cambiar de móvil.
- **Ayuda que no se desfasa.** La ayuda nombra los botones entre «»; `PruebaAyuda` falla si alguno ya no existe.
- **APK ligera.** La release solo lleva ABIs ARM y toma el modelo de códigos de barras de Google Play; la debug lo
  incluye para poder pasar las pruebas en un emulador sin Google Play.

## Estructura del proyecto

```
RetroColeccion/
├── app/
│   ├── build.gradle.kts                 # Versiones de SDK, sabores, firma, dependencias
│   └── src/
│       ├── main/java/es/retrocoleccion/
│       │   ├── RetroApp.kt              # Application: BD, fuente de precios, repositorio, valorador, preferencias
│       │   ├── MainActivity.kt          # NavHost, barra inferior (5 pestañas), «Deshacer», guía de inicio
│       │   ├── PreciosNocturnos.kt      # Tarea de WorkManager + notificaciones (con fuente de precios)
│       │   ├── ai/ReconocedorLocal.kt   # OCR/códigos con ML Kit + puntuación de títulos
│       │   ├── data/                    # Room, repositorio, reglas, copia, importación, textos de la ayuda
│       │   ├── precios/                 # Interfaz FuentePrecios, búsqueda aproximada, enlaces «Consultar precio en…»
│       │   └── ui/                      # Pantallas Compose, gráficas, escáneres, compartir, tema
│       ├── publica/java/…/precios/      # Sabor público: sin fuente automática de precios
│       ├── test/                        # Pruebas JVM + datos sintéticos
│       └── androidTest/                 # Pruebas en dispositivo (migración, copia, OCR, códigos)
├── docs/                                # Arquitectura, requisitos, manual de usuario
├── CHANGELOG.md
├── README.md                            # Esta página en inglés
└── LICENSE                              # MIT
```

## Compilar y probar

Requisitos: JDK 17 o superior (en desarrollo se usa el 21) y el SDK de Android con la plataforma **37.2** y build-tools
37.0.0. Crea `local.properties` con `sdk.dir=/ruta/al/android-sdk`.

```bash
./gradlew :app:assemblePublicaRelease          # APK en app/build/outputs/apk/publica/release/
./gradlew :app:assemblePublicaDebug            # APK de depuración (incluye también x86 para emuladores)
./gradlew :app:assemblePublicaDemo             # app demo («.demo», datos de ejemplo inventados) para las capturas
./gradlew :app:testPublicaDebugUnitTest        # pruebas JVM
./gradlew :app:connectedPublicaDebugAndroidTest   # pruebas en dispositivo o emulador
```

Firma: pon tu `keystore/firma.jks` y tu `keystore/firma.properties` (`storeFile`, `storePassword`, `keyAlias`,
`keyPassword`) en `keystore/` para firmar la release; sin ellos se usa la clave de depuración. No los subas nunca.

Notas:
- Con AGP 9 no existe `test…ReleaseUnitTest`; las pruebas unitarias van con la variante debug.
- El escáner de documentos y el lector de códigos en vivo necesitan Google Play.
- La app necesita acceso a `api.upcitemdb.com` (códigos nuevos); las consultas de precio se abren en el navegador.

## Pruebas

- **JVM (35 pruebas en 8 clases)**: búsqueda aproximada en un catálogo sintético, importes en euros y direcciones de
  «Consultar precio en…» (`PruebaBusqueda`); puntuador del OCR con texto sintético y con texto real leído por ML Kit;
  anuncios, avisos, estadísticas, CSV, filtros, respuestas de UPCitemdb y EAN, importación de compras y duplicados;
  textos de la ayuda frente a los botones reales (`PruebaAyuda`).
- **En dispositivo**: `PruebaMigracion` (v1 → v2 → v3 sin pérdida), `PruebaCopia` (exportar y restaurar en otra
  carpeta corrigiendo rutas), `PruebaOcrDispositivo` (OCR de ML Kit con carátulas sintéticas de solo texto),
  `PruebaCodigosDispositivo` (EAN en una foto sintética, sin inventar códigos).
- Todas las imágenes y datos de prueba son sintéticos y se han generado para este proyecto.

## Hoja de ruta

- [ ] Publicar las APK firmadas en GitHub Releases.
- [ ] Exportar el esquema de Room (`exportSchema = true`) y pasar a pruebas con `MigrationTestHelper`.
- [ ] Recordar código de barras → título también en el sabor público.
- [ ] ViewModels / inyección de dependencias si la app deja de ser de un solo usuario.
- [ ] Interfaz en inglés opcional (recursos de texto en lugar de literales).
- [ ] Probar en más móviles reales: avisos y escáneres de Google Play.

## Licencia

Publicado con la [licencia MIT](LICENSE): Copyright (c) 2026 David Romero.

Los iconos de la app (lanzador y notificación) son dibujos vectoriales propios hechos para este proyecto; los iconos
de dentro de la app son los Material Icons de Google (Apache 2.0) de `androidx.compose.material:material-icons-extended`.
Las dependencias las descarga Gradle con sus propias licencias (AndroidX, Room, WorkManager, Coil y Android Image
Cropper: Apache 2.0); ML Kit y los servicios de Google Play se usan según las condiciones de Google. El wrapper de
Gradle es Apache 2.0.

## Marcas

Nintendo, Nintendo 3DS, Nintendo DS, Game Boy, Pokémon, The Legend of Zelda, PlayStation, Xbox, SEGA, Pac-Man y los
demás nombres de productos, juegos y empresas que aparecen aquí (también Wallapop, Vinted, eBay, PriceCharting,
UPCitemdb y RetroIndex) son marcas de sus respectivos propietarios y solo se usan para describir compatibilidad y las
webs a las que enlaza la app. Este proyecto no está afiliado a ninguno de ellos ni cuenta con su patrocinio o
respaldo, y no contiene logotipos ni arte de terceros. Los botones de consulta de precio solo abren en el navegador
las páginas públicas de búsqueda de esas webs; la app no lee ni guarda su contenido.

## Autor

**David Romero**: [github.com/dromero001](https://github.com/dromero001)
