package es.retrocoleccion.data

import android.content.Context
import es.retrocoleccion.precios.FichaCompleta
import es.retrocoleccion.precios.FuentePrecios
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

data class ResultadoValoracion(
    val valoracion: Valoracion,
    /** Juegos sin ficha en la fuente de precios, o cuyo estado no tiene precio, o cuya ficha no se pudo leer. */
    val sinPrecio: List<Juego>,
    /** Cuántos de [sinPrecio] no tienen ficha enlazada. */
    val sinEnlazar: Int,
    /** Juegos que han llegado a tu precio de aviso y deseos que han bajado de tu máximo. */
    val avisos: List<AvisoPrecio> = emptyList(),
)

/** [fuente]: fuente automática de precios, o null (versión pública: el valor de mercado se escribe a mano). */
class Repositorio(context: Context, db: BaseDatos, val fuente: FuentePrecios?) {

    private val dao = db.juegos()
    private val carpetaFotos = File(context.filesDir, "fotos").apply { mkdirs() }
    private val carpetaCaratulas = File(context.filesDir, "caratulas").apply { mkdirs() }

    val coleccion = dao.coleccion()
    val vendidos = dao.vendidos()
    val valoraciones = dao.valoraciones()
    val todos = dao.todosFlow()
    val deseos = dao.deseos()

    fun historial(plataforma: String, slug: String, estado: Estado) = dao.historial(plataforma, slug, estado.clave)

    // ---- Deseos ----
    suspend fun obtenerDeseo(id: Long) = dao.deseo(id)
    suspend fun guardarDeseo(d: Deseo): Long = if (d.id == 0L) dao.insertarDeseo(d) else { dao.actualizarDeseo(d); d.id }
    suspend fun borrarDeseo(d: Deseo) = dao.borrarDeseo(d)

    // ---- Códigos de barras ----
    suspend fun recordarCodigo(ean: String, plataforma: String, slug: String, titulo: String) =
        dao.guardarCodigo(CodigoBarras(normalizarEan(ean), plataforma, slug, titulo))

    suspend fun buscarCodigo(ean: String): CodigoBarras? = dao.codigo(normalizarEan(ean))
    suspend fun juegosConCodigo(ean: String): List<Juego> = dao.porCodigo(normalizarEan(ean))

    fun observar(id: Long) = dao.observar(id)
    suspend fun obtener(id: Long) = dao.obtener(id)

    fun nuevaFoto(): File = File(carpetaFotos, "foto_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg")

    suspend fun guardar(j: Juego): Long =
        if (j.id == 0L) dao.insertar(j) else { dao.actualizar(j); j.id }

    private val _borrado = MutableStateFlow<Juego?>(null)
    /** Último juego borrado, que aún se puede recuperar con [deshacerBorrado]. */
    val borrado: StateFlow<Juego?> = _borrado.asStateFlow()

    /** Borra el juego. Sus fotos se conservan hasta que ya no se pueda deshacer. */
    suspend fun borrar(j: Juego) = withContext(Dispatchers.IO) {
        confirmarBorrado()
        dao.borrar(j)
        _borrado.value = j
    }

    /** Recupera el último juego borrado, con sus fotos. */
    suspend fun deshacerBorrado() = withContext(Dispatchers.IO) {
        val j = _borrado.value ?: return@withContext
        _borrado.value = null
        dao.insertar(j)
    }

    /** Ya no se va a deshacer: se borran las fotos del último juego borrado. */
    suspend fun confirmarBorrado() = withContext(Dispatchers.IO) {
        val j = _borrado.value ?: return@withContext
        _borrado.value = null
        j.fotos.forEach { File(it).delete() }
        // La carátula puede estar compartida con otras copias del mismo juego: se deja.
    }

    /** Borra fotos que no pertenecen a ningún juego (p. ej. si la app se cerró antes de confirmar un borrado). */
    suspend fun limpiarFotosHuerfanas() = withContext(Dispatchers.IO) {
        val enUso = dao.todos().flatMap { it.fotos }.toSet()
        val haceUnDia = System.currentTimeMillis() - 24L * 3600 * 1000
        carpetaFotos.listFiles().orEmpty()
            .filter { it.absolutePath !in enUso && it.lastModified() < haceUnDia }
            .forEach { it.delete() }
    }

    /** Borra fotos hechas que al final no se guardaron con ningún juego. */
    suspend fun borrarFotos(rutas: Collection<String>) = withContext(Dispatchers.IO) {
        rutas.forEach { File(it).delete() }
    }

    suspend fun vender(j: Juego, precioVentaCent: Long, fechaVenta: Long, gastosCent: Long?) =
        dao.actualizar(
            j.copy(vendido = true, precioVentaCent = precioVentaCent, fechaVenta = fechaVenta, gastosVentaCent = gastosCent, aLaVenta = false)
        )

    suspend fun deshacerVenta(j: Juego) =
        dao.actualizar(j.copy(vendido = false, precioVentaCent = null, fechaVenta = null, gastosVentaCent = null))

    // ---- Importar compras (v3) ----
    suspend fun origenesImportados(): List<String> = dao.origenesImportados()
    suspend fun todosAhora(): List<Juego> = dao.todos()

    /**
     * Guarda las compras elegidas: copia las fotos del anuncio a la carpeta de fotos y, en los juegos con ficha,
     * descarga la ficha de la fuente de precios (nombre, género, carátula, rareza y precio para su estado). Si la ficha no se
     * puede leer (sin conexión), el juego se guarda igual y su precio llegará con la siguiente valoración.
     * Devuelve cuántas se han guardado.
     */
    suspend fun importar(
        compras: List<CompraImportable>,
        carpeta: File,
        progreso: (mensaje: String, fraccion: Float) -> Unit,
    ): Int = withContext(Dispatchers.IO) {
        val yaImportados = dao.origenesImportados().toSet()
        val fichas = mutableMapOf<Pair<String, String>, Pair<FichaCompleta, String?>?>()
        var n = 0
        compras.forEachIndexed { i, c ->
            progreso("Importando ${i + 1}/${compras.size}: ${c.titulo}", i.toFloat() / compras.size.coerceAtLeast(1))
            if (c.origen in yaImportados) return@forEachIndexed
            val fotos = c.fotos.mapNotNull { ruta ->
                val origen = File(carpeta, ruta)
                if (!origen.canonicalPath.startsWith(carpeta.canonicalPath + File.separator) || !origen.isFile) return@mapNotNull null
                val destino = nuevaFoto()
                runCatching { origen.copyTo(destino, overwrite = true); destino.absolutePath }.getOrNull()
            }
            var j = Importacion.aJuego(c, fotos)
            // Sin fuente de precios no hay fichas que enlazar.
            if (fuente == null) j = j.copy(slugRetroIndex = null)
            val slug = j.slugRetroIndex
            if (slug != null) {
                val clave = j.plataforma to slug
                val leida = if (clave in fichas) fichas[clave] else runCatching { descargarFicha(j.plataforma, slug) }.getOrNull()
                fichas[clave] = leida
                leida?.let { (f, caratula) ->
                    val precio = f.precio(j.estado)
                    j = j.copy(
                        titulo = f.nombre.ifBlank { j.titulo },
                        genero = f.genero, lanzamiento = f.lanzamiento, descripcion = f.descripcion, rareza = f.rareza,
                        caratula = caratula,
                        valorCent = precio?.cent, valorEstimado = precio?.estimado ?: false,
                        valorFecha = System.currentTimeMillis(),
                    )
                }
            }
            dao.insertar(j)
            n++
        }
        progreso("Listo", 1f)
        n
    }

    /** Descarga la ficha de la fuente de precios y su carátula (se guarda una vez por juego y plataforma). */
    suspend fun descargarFicha(plataforma: String, slug: String): Pair<FichaCompleta, String?> {
        val fuente = checkNotNull(fuente) { "no hay fuente de precios" }
        val ficha = fuente.descargarFicha(plataforma, slug)
        val destino = File(carpetaCaratulas, "${plataforma}_$slug.img")
        val caratula = when {
            destino.exists() && destino.length() > 0 -> destino.absolutePath
            ficha.caratulaUrl != null -> fuente.descargarCaratula(ficha.caratulaUrl, destino)
            else -> null
        }
        return ficha to caratula
    }

    /**
     * Consulta en la fuente de precios, en este momento, la ficha de cada juego de la colección y guarda su
     * precio según el estado (solo cartucho / completo / precintado). Guarda el total como valoración.
     * Sin fuente (versión pública) cuenta el valor de mercado escrito a mano de cada copia.
     */
    suspend fun valorarColeccion(
        progreso: (mensaje: String, fraccion: Float) -> Unit,
    ): ResultadoValoracion = coroutineScope {
        val juegos = dao.coleccionAhora()
        val deseos = dao.deseosAhora()
        // Solo se consultan los juegos enlazados con su ficha; los demás se avisan para enlazarlos a mano
        // (enlazar por parecido podría coger un juego distinto con un nombre similar).

        // Una petición por ficha: las copias y los deseos del mismo juego la comparten.
        val claves = if (fuente == null) emptyList() else (juegos.mapNotNull { j -> j.slugRetroIndex?.let { j.plataforma to it } } +
            deseos.mapNotNull { d -> d.slugRetroIndex?.let { d.plataforma to it } }).distinct()
        val limite = Semaphore(3)
        val hechas = AtomicInteger(0)
        val fichas: Map<Pair<String, String>, FichaCompleta?> = claves.map { clave ->
            async(Dispatchers.IO) {
                limite.withPermit {
                    val f = runCatching { fuente!!.descargarFicha(clave.first, clave.second) }.getOrNull()
                    val n = hechas.incrementAndGet()
                    progreso("Consultando ${fuente!!.nombre} ($n/${claves.size}): ${f?.nombre ?: clave.second}", 0.95f * n / claves.size)
                    clave to f
                }
            }
        }.awaitAll().toMap()

        if (claves.isNotEmpty() && fichas.values.all { it == null }) {
            error("no se ha podido leer ninguna ficha de ${fuente!!.nombre}")
        }

        val ahora = System.currentTimeMillis()
        val dia = java.time.LocalDate.now().toEpochDay()

        // Historial: los tres estados de cada ficha leída hoy.
        for ((clave, ficha) in fichas) {
            ficha ?: continue
            for ((estado, precio) in ficha.precios) {
                dao.guardarPrecio(
                    PrecioHistorico(
                        plataforma = clave.first, slug = clave.second, estado = estado.clave,
                        dia = dia, fecha = ahora, cent = precio.cent, estimado = precio.estimado,
                    )
                )
            }
        }

        // Colección: precio y rareza de cada copia, avisos y total.
        val avisos = mutableListOf<AvisoPrecio>()
        val sinPrecio = mutableListOf<Juego>()
        var total = 0L
        var invertido = 0L
        for (j in juegos) {
            invertido += j.precioCompraCent ?: 0
            val slug = j.slugRetroIndex
            val ficha = slug?.let { fichas[j.plataforma to it] }
            val precio = ficha?.precio(j.estado)
            // Sin precio de la fuente cuenta lo que pagaste. Si la ficha no se pudo leer ahora (sin conexión),
            // cuenta el último precio guardado.
            val valor = when {
                fuente == null -> j.valorCent // valor de mercado escrito a mano
                precio != null -> precio.cent
                slug != null && ficha == null && j.valorCent != null -> j.valorCent
                else -> null
            }
            // Las consolas y los periféricos no tienen precio de mercado: cuentan por lo que pagaste (y no se avisan).
            if (valor == null && j.esJuego) sinPrecio += j
            total += valor ?: (j.precioCompraCent ?: 0)
            if (ficha == null) continue // sin ficha o no se pudo leer: se conserva lo guardado
            val (actualizado, aviso) = Avisos.revisarJuego(
                j.copy(
                    valorCent = precio?.cent,
                    valorEstimado = precio?.estimado ?: false,
                    valorFecha = ahora,
                    rareza = ficha.rareza.ifEmpty { j.rareza },
                )
            )
            aviso?.let { avisos += it }
            dao.actualizar(actualizado)
        }

        // Deseos: precio de hoy y aviso si baja de tu máximo.
        for (d in deseos) {
            val ficha = d.slugRetroIndex?.let { fichas[d.plataforma to it] } ?: continue
            val precio = ficha.precio(d.estado)
            val (actualizado, aviso) = Avisos.revisarDeseo(
                d.copy(
                    valorCent = precio?.cent,
                    valorEstimado = precio?.estimado ?: false,
                    valorFecha = ahora,
                    rareza = ficha.rareza.ifEmpty { d.rareza },
                )
            )
            aviso?.let { avisos += it }
            dao.actualizarDeseo(actualizado)
        }

        val v = Valoracion(
            fecha = ahora,
            totalCent = total,
            invertidoCent = invertido,
            juegosConPrecio = juegos.count { it.esJuego } - sinPrecio.size,
            juegosSinPrecio = sinPrecio.size,
        )
        if (juegos.isNotEmpty()) dao.insertarValoracion(v)
        progreso("Listo", 1f)
        ResultadoValoracion(v, sinPrecio, sinEnlazar = if (fuente == null) 0 else juegos.count { it.esJuego && it.slugRetroIndex == null }, avisos = avisos)
    }
}
