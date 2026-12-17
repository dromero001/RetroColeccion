package es.retrocoleccion.data

import es.retrocoleccion.precios.Busqueda
import org.json.JSONObject

/**
 * Una compra que se puede importar (fichero «compras_retrocoleccion.zip» que genera el ordenador a partir de los
 * correos de compra de Vinted y Wallapop). Cada entrada es UNA copia: un lote ya viene partido en sus juegos.
 */
data class CompraImportable(
    /** Identificador de la compra (sitio:pedido:artículo[:juego]); se guarda en el juego para no importarla dos veces. */
    val origen: String,
    val tipo: Tipo,
    val titulo: String,
    /** Título del anuncio tal como lo puso el vendedor (para ver si el juego reconocido cuadra). */
    val tituloAnuncio: String,
    val plataforma: String,
    val slug: String?,
    val estado: Estado,
    /** Lo que pagaste de verdad por esta copia: artículo + envío + protección (en un lote, su parte). */
    val precioCent: Long?,
    val fecha: Long?,
    val sitio: String,
    val vendedor: String,
    val notas: String,
    /** Rutas de las fotos del anuncio dentro del ZIP. */
    val fotos: List<String>,
    /** El ordenador no ha reconocido bien qué es (lote sin nombres, juego sin ficha…): conviene revisarlo. */
    val revisar: Boolean,
)

object Importacion {
    const val APP = "RetroColeccion-compras"

    /** Lee el `compras.json` del fichero de importación. Lanza una excepción si no es un fichero de compras. */
    fun leer(json: String): List<CompraImportable> {
        val raiz = JSONObject(json)
        require(raiz.optString("app") == APP) { "Este fichero no es un fichero de compras para importar" }
        val lista = raiz.getJSONArray("compras")
        return List(lista.length()) { i ->
            val o = lista.getJSONObject(i)
            val fotos = o.optJSONArray("fotos")
            CompraImportable(
                origen = o.getString("origen"),
                tipo = Tipo.deClave(o.optString("tipo")),
                titulo = o.optString("titulo").trim(),
                tituloAnuncio = o.optString("tituloAnuncio").trim(),
                plataforma = o.optString("plataforma").ifBlank { "3ds" },
                slug = o.optString("slug").takeIf { !o.isNull("slug") && it.isNotBlank() },
                estado = Estado.deClave(o.optString("estado")) ?: Estado.COMPLETO,
                precioCent = if (o.isNull("precioCent")) null else o.optLong("precioCent"),
                fecha = if (o.isNull("fecha")) null else o.optLong("fecha"),
                sitio = o.optString("sitio"),
                vendedor = o.optString("vendedor"),
                notas = o.optString("notas"),
                fotos = if (fotos == null) emptyList() else List(fotos.length()) { fotos.getString(it) },
                revisar = o.optBoolean("revisar"),
            )
        }
    }

    /** Las compras que aún no están importadas (por su origen). */
    fun pendientes(compras: List<CompraImportable>, yaImportados: Collection<String>): List<CompraImportable> {
        val ya = yaImportados.toSet()
        return compras.filter { it.origen !in ya }
    }

    /**
     * Posibles duplicados: compras que quizá ya diste de alta a mano. Una copia tuya (no importada) del mismo artículo
     * (misma ficha, o mismo título si no tiene) y estado «cubre» una compra; si tienes 1 copia y hay 2 compras, solo
     * una sale como posible duplicado (la de fecha y precio más parecidos).
     */
    fun posiblesDuplicados(compras: List<CompraImportable>, existentes: List<Juego>): Map<String, Juego> {
        val tuyos = existentes.filter { it.origenCompra == null }
        // Todas las parejas posibles, de la más parecida (fecha y precio) a la menos; cada copia y cada compra, una vez.
        val parejas = compras.flatMap { c -> tuyos.filter { mismoArticulo(c, it) }.map { j -> Triple(c, j, distancia(c, j)) } }
            .sortedBy { it.third }
        val resultado = mutableMapOf<String, Juego>()
        val usados = mutableSetOf<Long>()
        val usadosSinId = mutableSetOf<Juego>()
        for ((c, j, _) in parejas) {
            if (c.origen in resultado) continue
            val libre = if (j.id != 0L) usados.add(j.id) else usadosSinId.add(j)
            if (libre) resultado[c.origen] = j
        }
        return resultado
    }

    private fun distancia(c: CompraImportable, j: Juego): Long {
        val dias = if (c.fecha != null && j.fechaCompra != null) kotlin.math.abs(c.fecha - j.fechaCompra) / 86_400_000L else 60
        val euros = if (c.precioCent != null && j.precioCompraCent != null) kotlin.math.abs(c.precioCent - j.precioCompraCent) / 100 else 20
        return dias + euros
    }

    private fun mismoArticulo(c: CompraImportable, j: Juego): Boolean {
        if (j.tipo != c.tipo || j.plataforma != c.plataforma) return false
        val mismo = if (c.slug != null && j.slugRetroIndex != null) c.slug == j.slugRetroIndex
        else Busqueda.normalizar(c.titulo) == Busqueda.normalizar(j.titulo)
        return mismo && (c.tipo != Tipo.JUEGO || c.estado == j.estado)
    }

    /** La copia que se guarda en la colección. [fotos]: rutas ya copiadas a la carpeta de fotos de la app. */
    fun aJuego(c: CompraImportable, fotos: List<String>): Juego {
        val suelto = c.estado == Estado.SUELTO
        val esJuego = c.tipo == Tipo.JUEGO
        return Juego(
            titulo = c.titulo.ifBlank { c.tituloAnuncio },
            plataforma = c.plataforma,
            slugRetroIndex = if (esJuego) c.slug else null,
            estado = c.estado,
            fotos = fotos,
            precioCompraCent = c.precioCent,
            fechaCompra = c.fecha,
            notas = buildString {
                append(c.notas)
                if (c.tituloAnuncio.isNotBlank() && c.tituloAnuncio != c.titulo) append("\nAnuncio: «${c.tituloAnuncio}».")
                if (fotos.isNotEmpty()) append("\nLas fotos son las del anuncio: cámbialas por las tuyas.")
            }.trim(),
            tieneCaja = !suelto,
            tieneManual = esJuego && !suelto,
            tieneCartucho = esJuego,
            etiquetas = c.sitio,
            tipo = c.tipo,
            origenCompra = c.origen,
        )
    }
}
