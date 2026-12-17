package es.retrocoleccion.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Copia de seguridad completa (base de datos + fotos + carátulas) en un ZIP, y exportación a CSV.
 */
object Copia {
    private const val INFO = "info.json"
    private const val BD = "coleccion.db"
    private val CARPETAS = listOf("fotos", "caratulas")

    /** Escribe la copia en [destino] (un documento elegido por el usuario). Devuelve cuántos ficheros incluye. */
    suspend fun exportar(
        ctx: Context,
        db: BaseDatos,
        destino: Uri,
        nombreBd: String = BaseDatos.NOMBRE,
        base: File = ctx.filesDir,
    ): Int = withContext(Dispatchers.IO) {
        // Vuelca a disco lo pendiente para que el fichero de la base de datos esté completo.
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val bd = ctx.getDatabasePath(nombreBd)
        var n = 0
        ctx.contentResolver.openOutputStream(destino)!!.use { salida ->
            ZipOutputStream(salida.buffered()).use { zip ->
                val info = JSONObject()
                    .put("app", "RetroColeccion")
                    .put("fecha", System.currentTimeMillis())
                    .put("ruta", base.absolutePath)
                    .put("version_bd", db.openHelper.readableDatabase.version)
                zip.putNextEntry(ZipEntry(INFO)); zip.write(info.toString(2).toByteArray()); zip.closeEntry()
                zip.putNextEntry(ZipEntry(BD)); bd.inputStream().use { it.copyTo(zip) }; zip.closeEntry(); n++
                for (c in CARPETAS) {
                    File(base, c).listFiles().orEmpty().filter { it.isFile }.forEach { f ->
                        zip.putNextEntry(ZipEntry("$c/${f.name}")); f.inputStream().use { it.copyTo(zip) }; zip.closeEntry(); n++
                    }
                }
            }
        }
        n
    }

    /**
     * Sustituye todos los datos por los de la copia. Después hay que reiniciar la app.
     * Lanza una excepción (sin tocar nada) si el fichero no es una copia de RetroColección.
     */
    suspend fun restaurar(
        ctx: Context,
        db: BaseDatos,
        origen: Uri,
        nombreBd: String = BaseDatos.NOMBRE,
        base: File = ctx.filesDir,
    ) = withContext(Dispatchers.IO) {
        // 1) Descomprimir a una carpeta temporal y comprobar que es una copia válida.
        val tmp = File(ctx.cacheDir, "restaurar").apply { deleteRecursively(); mkdirs() }
        ctx.contentResolver.openInputStream(origen)!!.use { entrada ->
            ZipInputStream(entrada.buffered()).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    val f = File(tmp, e.name)
                    // Protección: ningún fichero puede salir de la carpeta temporal.
                    require(f.canonicalPath.startsWith(tmp.canonicalPath + File.separator)) { "Copia no válida" }
                    if (e.isDirectory) f.mkdirs() else { f.parentFile?.mkdirs(); f.outputStream().use { zip.copyTo(it) } }
                    e = zip.nextEntry
                }
            }
        }
        val info = File(tmp, INFO).takeIf { it.exists() }?.let { JSONObject(it.readText()) }
        require(info?.optString("app") == "RetroColeccion" && File(tmp, BD).exists()) {
            "Este fichero no es una copia de RetroColección"
        }
        val rutaAntigua = info!!.getString("ruta")

        // 2) Sustituir base de datos, fotos y carátulas.
        db.close()
        val bd = ctx.getDatabasePath(nombreBd)
        listOf(bd, File(bd.path + "-wal"), File(bd.path + "-shm"), File(bd.path + "-journal")).forEach { it.delete() }
        File(tmp, BD).copyTo(bd, overwrite = true)
        for (c in CARPETAS) {
            val dest = File(base, c).apply { deleteRecursively(); mkdirs() }
            File(tmp, c).listFiles().orEmpty().forEach { it.copyTo(File(dest, it.name), overwrite = true) }
        }
        tmp.deleteRecursively()

        // 3) Las rutas de las fotos guardadas apuntan a la carpeta del móvil de origen: se corrigen.
        val nueva = base.absolutePath
        if (rutaAntigua != nueva) {
            SQLiteDatabase.openDatabase(bd.path, null, SQLiteDatabase.OPEN_READWRITE).use { s ->
                // La lista de fotos se guarda en JSON, que escribe las barras escapadas («\/»): se sustituyen las dos formas.
                s.execSQL("UPDATE juegos SET fotos = REPLACE(fotos, ?, ?)", arrayOf(rutaAntigua, nueva))
                s.execSQL(
                    "UPDATE juegos SET fotos = REPLACE(fotos, ?, ?)",
                    arrayOf(rutaAntigua.replace("/", "\\/"), nueva.replace("/", "\\/")),
                )
                s.execSQL("UPDATE juegos SET caratula = REPLACE(caratula, ?, ?) WHERE caratula IS NOT NULL", arrayOf(rutaAntigua, nueva))
                val hayDeseos = s.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='deseos'", null)
                    .use { it.moveToFirst() }
                if (hayDeseos) {
                    s.execSQL("UPDATE deseos SET caratula = REPLACE(caratula, ?, ?) WHERE caratula IS NOT NULL", arrayOf(rutaAntigua, nueva))
                }
            }
        }
    }

    suspend fun exportarCsv(ctx: Context, juegos: List<Juego>, destino: Uri, urlFicha: (Juego) -> String? = { null }) =
        withContext(Dispatchers.IO) {
            ctx.contentResolver.openOutputStream(destino)!!.use { it.write(csv(juegos, urlFicha).toByteArray(Charsets.UTF_8)) }
        }

    /** CSV para Excel en español: separado por «;», coma decimal y BOM para que reconozca los acentos. */
    fun csv(juegos: List<Juego>, urlFicha: (Juego) -> String? = { null }): String {
        val cab = listOf(
            "Título", "Plataforma", "Estado", "Incluye", "Extras", "Región", "Edición", "Etiquetas", "Código de barras",
            "Precio compra", "Fecha compra", "Valor de mercado", "Fecha valor", "Rareza", "A la venta", "Precio anuncio",
            "Vendido", "Precio venta", "Fecha venta", "Gastos venta", "Ganancia", "Ficha", "Notas",
            "Tipo", "Modelo", "Color", "Número de serie",
        )
        fun c(cent: Long?) = cent?.let {
            val a = kotlin.math.abs(it)
            (if (it < 0) "-" else "") + "%d,%02d".format(a / 100, a % 100)
        }.orEmpty()
        fun f(ms: Long?) = ms?.let { java.text.SimpleDateFormat("dd/MM/yyyy").format(java.util.Date(it)) }.orEmpty()
        fun esc(s: String) = if (s.any { it == ';' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        val filas = juegos.sortedWith(compareBy({ it.vendido }, { it.tipo }, { it.titulo.lowercase() })).map { j ->
            listOf(
                j.titulo, Plataformas.nombre(j.plataforma), j.estado.etiqueta, j.contenido, j.extras, j.region, j.edicion,
                j.etiquetas, j.codigoBarras.orEmpty(), c(j.precioCompraCent), f(j.fechaCompra), c(j.valorCent), f(j.valorFecha),
                j.rareza, if (j.aLaVenta) "Sí" else "No", c(j.precioAnuncioCent), if (j.vendido) "Sí" else "No",
                c(j.precioVentaCent), f(j.fechaVenta), c(j.gastosVentaCent), c(j.gananciaCent), urlFicha(j).orEmpty(), j.notas,
                j.tipo.etiqueta, j.modelo, j.color, j.numeroSerie,
            ).joinToString(";") { esc(it) }
        }
        return "﻿" + (listOf(cab.joinToString(";")) + filas).joinToString("\r\n") + "\r\n"
    }
}
