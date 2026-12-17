package es.retrocoleccion.demo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import es.retrocoleccion.RetroApp
import es.retrocoleccion.data.Deseo
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Tipo
import es.retrocoleccion.data.Valoracion
import java.io.File
import kotlin.math.roundToLong

/**
 * Datos de ejemplo INVENTADOS para la variante demo (capturas del README): títulos ficticios, precios inventados y
 * portadas sintéticas (un color y el título en texto; sin logotipos ni personajes).
 */
object DatosDemo {

    private const val DIA = 86_400_000L

    private data class Ejemplo(
        val titulo: String,
        val plataforma: String,
        val estado: Estado,
        val compra: Int,
        val valor: Int?,
        val haceDias: Int,
        val genero: String,
        val color: Int,
        val etiquetas: String = "",
        val region: String = "PAL España",
        val aLaVenta: Int? = null,
        val venta: Int? = null,
        val gastos: Int? = null,
        val fotos: Int = 1,
    )

    private val juegos = listOf(
        Ejemplo("Aventura en la Isla Perdida", "3ds", Estado.COMPLETO, 18, 32, 20, "Aventura", 0xFF1E88E5.toInt(), "favoritos", fotos = 2),
        Ejemplo("Carreras Turbo", "ds", Estado.SUELTO, 6, 9, 35, "Carreras", 0xFFE53935.toInt()),
        Ejemplo("Puzles del Bosque", "3ds", Estado.COMPLETO, 12, 15, 50, "Puzles", 0xFF43A047.toInt()),
        Ejemplo("Leyendas del Dragón Azul", "3ds", Estado.PRECINTADO, 35, 60, 64, "RPG", 0xFF3949AB.toInt(), "rpg, favoritos"),
        Ejemplo("Granja Feliz 3D", "3ds", Estado.COMPLETO, 10, 14, 80, "Simulación", 0xFF7CB342.toInt()),
        Ejemplo("Robots en Órbita", "ds", Estado.COMPLETO, 9, 16, 95, "Acción", 0xFF546E7A.toInt()),
        Ejemplo("Misterio en la Mansión", "3ds", Estado.COMPLETO, 14, 22, 110, "Aventura", 0xFF6D4C41.toInt(), aLaVenta = 24),
        Ejemplo("Fútbol Estrella", "3ds", Estado.SUELTO, 2, 3, 125, "Deportes", 0xFF00897B.toInt()),
        Ejemplo("Cocina Rápida", "ds", Estado.COMPLETO, 5, 7, 140, "Simulación", 0xFFFB8C00.toInt()),
        Ejemplo("Pequeños Exploradores", "3ds", Estado.COMPLETO, 11, 19, 160, "Aventura", 0xFF00ACC1.toInt()),
        Ejemplo("Caballeros de Cristal", "3ds", Estado.COMPLETO, 25, 42, 175, "RPG", 0xFF5E35B1.toInt(), "rpg"),
        Ejemplo("Ritmo Total", "ds", Estado.SUELTO, 4, 6, 190, "Música", 0xFFD81B60.toInt()),
        Ejemplo("Safari Salvaje", "3ds", Estado.COMPLETO, 8, 12, 210, "Aventura", 0xFF8D6E63.toInt(), region = "PAL Europa"),
        Ejemplo("Torre de los Hechizos", "gba", Estado.SUELTO, 15, 24, 230, "RPG", 0xFF8E24AA.toInt(), "rpg"),
        Ejemplo("Piratas del Viento", "gba", Estado.COMPLETO, 30, 55, 250, "Aventura", 0xFF0277BD.toInt(), "favoritos"),
        Ejemplo("Saltos Galácticos", "megadrive", Estado.SUELTO, 12, 18, 270, "Plataformas", 0xFF283593.toInt()),
        Ejemplo("Ninja de Medianoche", "ps2", Estado.COMPLETO, 10, 15, 290, "Acción", 0xFF212121.toInt()),
        Ejemplo("Rally de Montaña", "ps2", Estado.COMPLETO, 6, 8, 300, "Carreras", 0xFFF4511E.toInt(), aLaVenta = 10),
        Ejemplo("Academia de Magia", "3ds", Estado.PRECINTADO, 20, 38, 320, "RPG", 0xFFAD1457.toInt()),
        Ejemplo("Detective Bigotes", "ds", Estado.COMPLETO, 7, 13, 335, "Aventura", 0xFF455A64.toInt()),
        Ejemplo("Huerto Mágico", "3ds", Estado.COMPLETO, 9, null, 12, "Simulación", 0xFF9CCC65.toInt()),
        // Vendidos
        Ejemplo("Batalla de Bloques", "3ds", Estado.COMPLETO, 9, 15, 200, "Puzles", 0xFFFDD835.toInt(), venta = 16, gastos = 2),
        Ejemplo("Pesca Tranquila", "ds", Estado.SUELTO, 3, 5, 150, "Deportes", 0xFF26A69A.toInt(), venta = 6),
        Ejemplo("Estrellas del Circo", "3ds", Estado.COMPLETO, 12, 18, 120, "Acción", 0xFFEF6C00.toInt(), venta = 20, gastos = 3),
    )

    suspend fun cargarSiVacia(app: RetroApp) {
        val repo = app.repo
        if (repo.todosAhora().isNotEmpty()) return
        val ahora = System.currentTimeMillis()

        for (e in juegos) {
            val fotos = (1..e.fotos).map { n ->
                portada(repo.nuevaFoto(), if (n == 1) e.titulo else "Contraportada", e.color, contraportada = n > 1)
            }
            repo.guardar(
                Juego(
                    titulo = e.titulo,
                    plataforma = e.plataforma,
                    estado = e.estado,
                    fotos = fotos,
                    precioCompraCent = e.compra * 100L,
                    fechaCompra = ahora - e.haceDias * DIA,
                    genero = e.genero,
                    lanzamiento = "Ejemplo",
                    descripcion = "Juego ficticio de la variante demo: título, portada y precios son inventados.",
                    region = e.region,
                    tieneCaja = e.estado != Estado.SUELTO,
                    tieneManual = e.estado != Estado.SUELTO,
                    etiquetas = e.etiquetas,
                    valorCent = e.valor?.let { it * 100L },
                    valorFecha = e.valor?.let { ahora - 3 * DIA },
                    aLaVenta = e.aLaVenta != null,
                    precioAnuncioCent = e.aLaVenta?.let { it * 100L },
                    vendido = e.venta != null,
                    precioVentaCent = e.venta?.let { it * 100L },
                    fechaVenta = e.venta?.let { ahora - (e.haceDias / 3) * DIA },
                    gastosVentaCent = e.gastos?.let { it * 100L },
                    creado = ahora - e.haceDias * DIA,
                )
            )
        }

        // Una consola y un periférico (cuentan por su precio de compra).
        repo.guardar(
            Juego(
                titulo = "Consola portátil de doble pantalla", plataforma = "3ds", tipo = Tipo.CONSOLA,
                estado = Estado.COMPLETO, modelo = "Modelo XL", color = "Azul", tieneCaja = true,
                fotos = listOf(portada(repo.nuevaFoto(), "Consola de ejemplo", 0xFF1565C0.toInt())),
                precioCompraCent = 8500, fechaCompra = ahora - 240 * DIA, creado = ahora - 240 * DIA,
            )
        )
        repo.guardar(
            Juego(
                titulo = "Funda de transporte", plataforma = "3ds", tipo = Tipo.PERIFERICO, estado = Estado.SUELTO,
                tieneCaja = false, color = "Negro",
                fotos = listOf(portada(repo.nuevaFoto(), "Funda de ejemplo", 0xFF37474F.toInt())),
                precioCompraCent = 800, fechaCompra = ahora - 100 * DIA, creado = ahora - 100 * DIA,
            )
        )

        // Lista de deseos
        listOf(
            Triple("Leyendas del Dragón Rojo", Estado.COMPLETO, 3000L),
            Triple("Carreras Turbo 2", Estado.SUELTO, 800L),
            Triple("Isla Perdida: El Regreso", Estado.PRECINTADO, 4500L),
            Triple("Puzles del Desierto", Estado.COMPLETO, 1500L),
        ).forEachIndexed { i, (titulo, estado, maximo) ->
            repo.guardarDeseo(
                Deseo(
                    titulo = titulo, plataforma = if (i == 1) "ds" else "3ds", estado = estado, precioMaxCent = maximo,
                    caratula = portada(repo.nuevaFoto(), titulo, 0xFF78909C.toInt()),
                    notas = "Deseo de ejemplo", creado = ahora - i * 7 * DIA,
                )
            )
        }

        // Historial de valoraciones (para la gráfica): crece hasta el valor de hoy.
        val coleccion = repo.todosAhora().filter { !it.vendido }
        val total = coleccion.sumOf { it.valorColeccionCent }
        val invertido = coleccion.sumOf { it.precioCompraCent ?: 0 }
        val conPrecio = coleccion.count { it.esJuego && it.valorCent != null }
        val sinPrecio = coleccion.count { it.esJuego && it.valorCent == null }
        for (mes in 11 downTo 0) {
            val f = (12 - mes) / 12.0
            app.bd.juegos().insertarValoracion(
                Valoracion(
                    fecha = ahora - mes * 30L * DIA - DIA,
                    totalCent = (total * (0.35 + 0.65 * f) * (if (mes % 3 == 1) 0.97 else 1.0)).roundToLong(),
                    invertidoCent = (invertido * (0.4 + 0.6 * f)).roundToLong(),
                    juegosConPrecio = conPrecio, juegosSinPrecio = sinPrecio,
                )
            )
        }
        app.bd.juegos().insertarValoracion(
            Valoracion(fecha = ahora, totalCent = total, invertidoCent = invertido, juegosConPrecio = conPrecio, juegosSinPrecio = sinPrecio)
        )
    }

    /** Portada sintética: degradado de un color, formas simples y el título en texto. Devuelve la ruta. */
    private fun portada(destino: File, titulo: String, color: Int, contraportada: Boolean = false): String {
        val w = 600
        val h = 800
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val oscuro = Color.rgb(Color.red(color) * 6 / 10, Color.green(color) * 6 / 10, Color.blue(color) * 6 / 10)
        val fondo = Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), color, oscuro, Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fondo)
        val formas = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE; alpha = 40 }
        c.drawCircle(w * 0.75f, h * 0.68f, 190f, formas)
        c.drawCircle(w * 0.2f, h * 0.85f, 110f, formas)
        c.drawRoundRect(RectF(60f, 470f, 300f, 560f), 24f, 24f, formas)
        // Franja superior
        c.drawRect(0f, 0f, w.toFloat(), 70f, Paint().apply { this.color = Color.argb(160, 0, 0, 0) })
        val franja = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE; textSize = 30f; typeface = Typeface.DEFAULT_BOLD
        }
        c.drawText(if (contraportada) "CONTRAPORTADA" else "JUEGO DE EJEMPLO", 30f, 48f, franja)
        // Título
        val texto = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE; textSize = if (contraportada) 44f else 66f; typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(6f, 0f, 3f, Color.argb(120, 0, 0, 0))
        }
        val capa = StaticLayout.Builder.obtain(titulo.uppercase(), 0, titulo.length, texto, w - 80)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        c.save()
        c.translate(40f, 130f)
        capa.draw(c)
        c.restore()
        destino.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bmp.recycle()
        return destino.absolutePath
    }
}
