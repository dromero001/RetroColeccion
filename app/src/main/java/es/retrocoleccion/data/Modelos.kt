package es.retrocoleccion.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Estado físico del juego. `clave` es la que usa la fuente de precios para cada estado. */
enum class Estado(val clave: String, val etiqueta: String, val descripcion: String) {
    SUELTO("suelto", "Solo cartucho", "Sin caja ni instrucciones"),
    COMPLETO("completo", "Completo", "Con caja e instrucciones"),
    PRECINTADO("nuevo", "Precintado", "Sin abrir");

    companion object {
        fun deClave(clave: String?): Estado? = entries.firstOrNull { it.clave == clave }
    }
}

/** Qué es cada artículo de la colección (v3). Las consolas y los periféricos no tienen ficha ni precio de la fuente de precios. */
enum class Tipo(val clave: String, val etiqueta: String, val plural: String) {
    JUEGO("juego", "Juego", "Juegos"),
    CONSOLA("consola", "Consola", "Consolas"),
    PERIFERICO("periferico", "Periférico", "Periféricos");

    companion object {
        fun deClave(clave: String?): Tipo = entries.firstOrNull { it.clave == clave } ?: JUEGO
    }
}

/**
 * Plataformas (slug → nombre). La lista completa se descarga
 * de la fuente de precios, si la hay; esta es la que se usa sin fuente o sin conexión.
 */
object Plataformas {
    val conocidas: List<Pair<String, String>> = listOf(
        "3ds" to "Nintendo 3DS",
        "ds" to "Nintendo DS",
        "switch" to "Nintendo Switch",
        "switch2" to "Nintendo Switch 2",
        "wiiu" to "Wii U",
        "wii" to "Wii",
        "gamecube" to "GameCube",
        "n64" to "Nintendo 64",
        "snes" to "Super Nintendo",
        "nes" to "NES",
        "fds" to "Famicom Disk System",
        "gba" to "Game Boy Advance",
        "gbc" to "Game Boy Color",
        "gb" to "Game Boy",
        "ps1" to "PlayStation",
        "ps2" to "PlayStation 2",
        "ps3" to "PlayStation 3",
        "ps4" to "PlayStation 4",
        "ps5" to "PlayStation 5",
        "psp" to "PSP",
        "vita" to "PS Vita",
        "xbox" to "Xbox",
        "xbox360" to "Xbox 360",
        "xboxone" to "Xbox One",
        "xboxseries" to "Xbox Series",
        "megadrive" to "Mega Drive",
        "megacd" to "Mega-CD",
        "mastersystem" to "Master System",
        "gamegear" to "Game Gear",
        "saturn" to "Saturn",
        "dreamcast" to "Dreamcast",
        "neogeo" to "Neo Geo AES",
        "neogeocd" to "Neo Geo CD",
        "atari2600" to "Atari 2600",
        "atari7800" to "Atari 7800",
        "3do" to "3DO",
    )

    /** Nombres de plataformas nuevas que aparezcan en la fuente de precios y no estén en la lista. */
    val extra = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun nombre(slug: String) =
        conocidas.firstOrNull { it.first == slug }?.second ?: extra[slug] ?: slug.uppercase()
}

@Entity(tableName = "juegos")
data class Juego(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val plataforma: String = "3ds",
    /** Identificador de la ficha en la fuente de precios (columna histórica «slugRetroIndex»), p. ej. "pokemon-luna-especial" (sin plataforma). */
    val slugRetroIndex: String? = null,
    val estado: Estado = Estado.COMPLETO,
    /** Rutas absolutas de las fotos en el almacenamiento privado de la app. */
    val fotos: List<String> = emptyList(),
    val precioCompraCent: Long? = null,
    val fechaCompra: Long? = null,
    val notas: String = "",

    // Ficha (descargada de la fuente de precios o escrita a mano)
    val genero: String = "",
    val lanzamiento: String = "",
    val descripcion: String = "",
    val rareza: String = "",
    /** Carátula descargada de la fuente de precios (ruta local). */
    val caratula: String? = null,

    val creado: Long = System.currentTimeMillis(),

    // Detalle del estado y edición (v2)
    val region: String = REGIONES.first(),
    val edicion: String = "",
    val tieneCaja: Boolean = true,
    val tieneManual: Boolean = true,
    val tieneCartucho: Boolean = true,
    /** Extras incluidos: steelbook, insertos, pegatinas… */
    val extras: String = "",
    /** Etiquetas separadas por comas. */
    val etiquetas: String = "",
    /** Código de barras (EAN) de la caja. */
    val codigoBarras: String? = null,

    // Venta
    val vendido: Boolean = false,
    val precioVentaCent: Long? = null,
    val fechaVenta: Long? = null,
    /** Envío, comisiones… que se restan de la ganancia. */
    val gastosVentaCent: Long? = null,
    /** Lo tienes anunciado (a la venta) pero aún no vendido. */
    val aLaVenta: Boolean = false,
    /** Precio que pides en el anuncio. */
    val precioAnuncioCent: Long? = null,

    // Aviso cuando el precio de la fuente llegue a este valor
    val alertaPrecioCent: Long? = null,
    /** Precio con el que ya se avisó (para no repetir el aviso cada noche). */
    val alertaAvisadaCent: Long? = null,

    // Valor de mercado: el último de la fuente de precios (no editable) o, sin fuente, el escrito a mano
    val valorCent: Long? = null,
    val valorEstimado: Boolean = false,
    val valorFecha: Long? = null,

    // v3: consolas y periféricos, y compras importadas
    val tipo: Tipo = Tipo.JUEGO,
    /** Modelo de la consola o del periférico (3DS XL, PCH-1000…). */
    val modelo: String = "",
    val color: String = "",
    val numeroSerie: String = "",
    /** Identificador de la compra importada (p. ej. «vinted:1000000001:0»), para no importarla dos veces. */
    val origenCompra: String? = null,
) {
    val esJuego: Boolean get() = tipo == Tipo.JUEGO

    /** Imagen para listas: primera foto o, si no hay, la carátula. */
    val imagen: String? get() = fotos.firstOrNull() ?: caratula

    /** Ganancia de la venta: precio de venta − precio de compra − gastos de la venta. */
    val gananciaCent: Long?
        get() = if (precioVentaCent != null) precioVentaCent - (precioCompraCent ?: 0) - (gastosVentaCent ?: 0) else null

    val listaEtiquetas: List<String>
        get() = etiquetas.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    /** «Caja, manual y cartucho», «Solo cartucho»… (consolas y periféricos: con o sin caja). */
    val contenido: String
        get() = if (!esJuego) (if (tieneCaja) "Con caja" else "Sin caja") else listOfNotNull("caja".takeIf { tieneCaja }, "manual".takeIf { tieneManual }, "cartucho".takeIf { tieneCartucho })
            .let { partes ->
                when (partes.size) {
                    0 -> "Sin contenido indicado"
                    1 -> "Solo " + partes[0]
                    else -> partes.dropLast(1).joinToString(", ").replaceFirstChar { it.uppercase() } + " y " + partes.last()
                }
            }

    /**
     * Lo que cuenta este juego en el valor de la colección: su valor de mercado o, si no lo tiene
     * (sin ficha o sin precio para su estado), lo que pagaste por él.
     */
    val valorColeccionCent: Long
        get() = valorCent ?: precioCompraCent ?: 0

    /** true si cuenta en el valor de la colección por su precio de compra (no tiene valor de mercado). */
    val valoradoPorCompra: Boolean
        get() = valorCent == null

    /** Ganancia si se vendiera hoy a su valor de mercado. */
    val gananciaPotencialCent: Long?
        get() = if (valorCent != null) valorCent - (precioCompraCent ?: 0) else null
}

/**
 * Versión de la caja. En Europa, Nintendo marca la versión de idioma con un triángulo de color abajo del lomo y con el
 * final del código de la caja (CTR-P-XXXX-ESP, NTR-XXXX-ITA…); tabla de nanaky.eu/NintendoTriangles.html.
 * [nombre] es lo que se guarda en `Juego.region`.
 *
 * «PAL España» y «PAL Europa» son las GENÉRICAS de siempre (antes de la 3.7: cualquier copia española / cualquier copia
 * europea no española): sin código ni triángulo, para no mostrar ni anunciar una versión que nadie eligió (3.8). Las
 * versiones concretas de España y Europa tienen nombre propio.
 */
data class Region(
    val nombre: String,
    val codigo: String? = null,
    val idiomas: String = "",
    val colorTriangulo: Long? = null,
)

val VERSIONES_DE_CAJA = listOf(
    Region("PAL España", idiomas = "Copia española, sin decir qué versión de caja"),
    Region("PAL España, solo español", "ESP", "Español", 0xFFFF8498),
    Region("PAL España y Portugal", "EAP", "Español y portugués", 0xFFF4D529),
    Region("PAL Europa", idiomas = "Copia europea no española, sin decir qué versión de caja"),
    Region("PAL Europa multilingüe", "EUR", "Varios idiomas (según el juego)", 0xFF7E3D5D),
    Region("PAL Italia", "ITA", "Italiano", 0xFF3D7DAB),
    Region("PAL Francia", "FRA", "Francés", 0xFFF73427),
    Region("PAL Alemania", "NOE", "Alemán", 0xFF211E75),
    Region("PAL Reino Unido", "UKV", "Inglés", 0xFF44AC55),
    Region("PAL Holanda", "HOL", "Neerlandés", 0xFF21A8D8),
    Region("PAL Portugal", "POR", "Portugués", 0xFF4A808B),
    Region("PAL nórdica", "SCN", "Danés, finés, noruego y sueco", 0xFFD7DB1A),
    Region("NTSC-U (América)"),
    Region("NTSC-J (Japón)"),
    Region("Otra"),
)

val REGIONES = VERSIONES_DE_CAJA.map { it.nombre }

/** La versión con ese nombre, o null si es un texto que ya no está en la lista. */
fun regionDe(nombre: String): Region? = VERSIONES_DE_CAJA.firstOrNull { it.nombre == nombre }

/** «PAL Italia (ITA)»; sin código, solo el nombre. */
fun Region.conCodigo(): String = if (codigo != null) "$nombre ($codigo)" else nombre

/** Precio de un juego en la fuente de precios (por estado) en un día. Se guarda en cada valoración, también la nocturna. */
@Entity(
    tableName = "precios",
    indices = [Index(value = ["plataforma", "slug", "estado", "dia"], unique = true)],
)
data class PrecioHistorico(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plataforma: String,
    val slug: String,
    /** Clave del estado (suelto, completo, nuevo). */
    val estado: String,
    /** Días desde 1970 (uno por día: si se consulta varias veces, queda el último). */
    val dia: Long,
    val fecha: Long,
    val cent: Long,
    val estimado: Boolean,
)

/** Juego que quieres comprar. */
@Entity(tableName = "deseos")
data class Deseo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val plataforma: String = "3ds",
    val slugRetroIndex: String? = null,
    val estado: Estado = Estado.COMPLETO,
    /** Lo máximo que pagarías. Si el precio de la fuente baja de aquí, te avisa. */
    val precioMaxCent: Long? = null,
    val valorCent: Long? = null,
    val valorEstimado: Boolean = false,
    val valorFecha: Long? = null,
    val caratula: String? = null,
    val rareza: String = "",
    val notas: String = "",
    val creado: Long = System.currentTimeMillis(),
    val avisadoCent: Long? = null,
)

/** Código de barras que ya sabemos a qué ficha de la fuente de precios corresponde. */
@Entity(tableName = "codigos")
data class CodigoBarras(
    @PrimaryKey val ean: String,
    val plataforma: String,
    val slug: String,
    val titulo: String,
)

/** Foto del valor total de la colección en un momento dado. */
@Entity(tableName = "valoraciones")
data class Valoracion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val totalCent: Long,
    val invertidoCent: Long,
    val juegosConPrecio: Int,
    val juegosSinPrecio: Int,
)
