package es.retrocoleccion.precios

import es.retrocoleccion.data.Estado
import java.io.File
import java.text.Normalizer

/** Precio de un estado concreto. `estimado` = la fuente lo marca como estimación («≈»). */
data class Precio(val cent: Long, val estimado: Boolean)

/** Entrada del catálogo de una plataforma (para buscar por nombre). */
data class Ficha(
    val slug: String,
    val nombre: String,
    val precios: Map<Estado, Precio>,
) {
    fun precio(e: Estado): Precio? = precios[e]
}

/** Ficha completa de un juego en la fuente de precios. */
data class FichaCompleta(
    val plataforma: String,
    val slug: String,
    val nombre: String,
    val genero: String,
    val lanzamiento: String,
    val descripcion: String,
    val rareza: String,
    /** URL absoluta de la carátula, si la hay. */
    val caratulaUrl: String?,
    val precios: Map<Estado, Precio>,
) {
    fun precio(e: Estado): Precio? = precios[e]
}

data class Catalogo(val plataforma: String, val fecha: Long, val fichas: List<Ficha>) {
    private val porSlug by lazy { fichas.associateBy { it.slug } }
    fun ficha(slug: String?): Ficha? = slug?.let { porSlug[it] }
}

/**
 * Fuente automática de precios de segunda mano (fichas de juego con precio por estado).
 *
 * Es opcional: la versión pública de la app no incluye ninguna (`RetroApp.fuente == null`) y entonces el valor de
 * mercado de cada copia se escribe a mano, con ayuda de los botones «Consultar precio en…» ([EnlacesPrecio]).
 * Cada sabor de Gradle aporta su `FuenteDelSabor.crear(context)` (en `src/<sabor>/`).
 */
interface FuentePrecios {
    /** Nombre para la interfaz («Precio X», «Buscar en X»). */
    val nombre: String

    /** Página principal de la fuente. */
    val web: String

    /** Explicación para Ajustes: de dónde salen los precios y cómo se consultan. */
    val descripcion: String

    /** Plataformas guardadas (slug → nombre). */
    fun plataformasGuardadas(): List<Pair<String, String>>

    /** Actualiza la lista de plataformas desde la fuente (si falla, devuelve las guardadas). */
    suspend fun actualizarPlataformas(): List<Pair<String, String>>

    /** Ficha de un juego con sus datos y los precios de hoy. */
    suspend fun descargarFicha(plataforma: String, slug: String): FichaCompleta

    /** Descarga la carátula a [destino]. Devuelve la ruta o null si falla. */
    suspend fun descargarCaratula(url: String, destino: File): String?

    /** Catálogo de una plataforma guardado en el móvil (o null). */
    suspend fun catalogoGuardado(plataforma: String): Catalogo?

    /** Catálogo para buscar títulos (se renueva si es antiguo). */
    suspend fun catalogo(plataforma: String, progreso: (hechas: Int, total: Int) -> Unit = { _, _ -> }): Catalogo

    fun borrarCatalogos()

    /** Catálogos guardados: (plataforma, fecha). */
    fun catalogosGuardados(): List<Pair<String, Long>>

    /** Enlace pegado por el usuario → (plataforma, slug), o null si no es una ficha de esta fuente. */
    fun leerEnlace(enlace: String): Pair<String, String>?

    /** Dirección web de una ficha. */
    fun urlFicha(plataforma: String, slug: String): String
}

/** Búsqueda aproximada de títulos (independiente de la fuente). */
object Busqueda {
    private val ROMANOS = mapOf(
        "ii" to "2", "iii" to "3", "iv" to "4", "v" to "5", "vi" to "6", "vii" to "7",
        "viii" to "8", "ix" to "9", "x" to "10", "xi" to "11", "xii" to "12",
    )
    private val VACIAS = setOf("the", "of", "and", "a", "el", "la", "los", "las", "de", "del", "y", "en", "edition", "edicion")

    /** Minúsculas, sin acentos ni signos, «&» → «and» y números romanos → arábigos. */
    fun normalizar(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace("&", " and ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .split(' ')
            .filter { it.isNotEmpty() }
            .joinToString(" ") { ROMANOS[it] ?: it }

    private fun palabras(s: String) = s.split(' ').filter { it.isNotEmpty() && it !in VACIAS }.toSet()

    /**
     * Parecido entre dos títulos ya normalizados (0..1). Mezcla:
     * - palabras en común (sin «the», «de», «la»…),
     * - cuántas palabras de lo buscado aparecen en el nombre (para subtítulos y nombres largos),
     * - pares de letras en común (para erratas).
     */
    fun parecido(a: String, b: String): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (a == b) return 1.0
        val pa = palabras(a).ifEmpty { a.split(' ').toSet() }
        val pb = palabras(b).ifEmpty { b.split(' ').toSet() }
        val comunes = (pa intersect pb).size.toDouble()
        val jaccard = comunes / (pa union pb).size
        val cubiertas = comunes / pa.size
        fun bigramas(s: String) = s.replace(" ", "").windowed(2).groupingBy { it }.eachCount()
        val ba = bigramas(a)
        val bb = bigramas(b)
        val enComun = ba.entries.sumOf { (k, v) -> minOf(v, bb[k] ?: 0) }
        val dice = 2.0 * enComun / (ba.values.sum() + bb.values.sum()).coerceAtLeast(1)
        return (0.3 * jaccard + 0.3 * cubiertas + 0.4 * dice).coerceAtMost(0.99)
    }

    /** Fichas ordenadas por parecido con el texto. */
    fun buscar(cat: Catalogo, texto: String, max: Int = 40): List<Ficha> {
        val q = normalizar(texto)
        if (q.isBlank()) return cat.fichas.sortedBy { it.nombre }.take(max)
        return cat.fichas
            .map { it to parecido(q, normalizar(it.nombre)) }
            .filter { it.second > 0.25 }
            .sortedByDescending { it.second }
            .take(max)
            .map { it.first }
    }
}
