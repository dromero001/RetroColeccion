package es.retrocoleccion

import es.retrocoleccion.data.Ayuda
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * La ayuda nombra los botones con sus textos reales: cada «…» debe existir como texto en el código de la app
 * (común y de los dos sabores). Se comprueban las dos variantes: con fuente de precios y sin ella.
 */
class PruebaAyuda {

    /** Textos que en las pantallas se construyen con variables (p. ej. "Añadir ${tipo…}"). */
    private val compuestos = setOf("Añadir juego")

    private val codigo by lazy {
        listOf("src/main/java", "src/publica/java").map(::File).filter { it.isDirectory }
            .flatMap { d -> d.walkTopDown().filter { it.extension == "kt" && it.name != "Ayuda.kt" }.toList() }
            .joinToString("\n") { it.readText() }
    }

    private fun textos(fuente: String?) =
        Ayuda.guia(fuente).flatMap { listOf(it.titulo, it.texto) } + Ayuda.secciones(fuente).flatMap { listOf(it.titulo) + it.parrafos }

    @Test
    fun losBotonesDeLaAyudaExistenEnLaApp() {
        for (fuente in listOf("RetroIndex", null)) {
            val nombres = textos(fuente).flatMap { t -> Regex("«([^«»]+)»").findAll(t).map { it.groupValues[1] }.toList() }.toSet()
            assertTrue("la ayuda debería nombrar botones", nombres.size > 25)
            val faltan = nombres.filter { it !in compuestos && "\"$it\"" !in codigo && "\"$it" !in codigo }
            assertTrue("Textos de la ayuda ($fuente) que no aparecen en las pantallas: $faltan", faltan.isEmpty())
        }
    }

    @Test
    fun sinFuenteNoSeHablaDeFichas() {
        val sin = textos(null).joinToString("\n")
        assertTrue(!sin.contains("«Sin ficha»") && !sin.contains("Buscar en") && sin.contains("«Valor de mercado (€)»"))
        assertTrue(textos("RetroIndex").joinToString("\n").contains("precio RetroIndex"))
    }

    @Test
    fun guiaCortaYSeccionesConContenido() {
        for (fuente in listOf("RetroIndex", null)) {
            assertTrue(Ayuda.guia(fuente).size in 3..6)
            assertTrue(Ayuda.secciones(fuente).first().titulo == "Primeros pasos")
            assertTrue(Ayuda.secciones(fuente).all { it.titulo.isNotBlank() && it.parrafos.isNotEmpty() })
        }
    }
}
