package es.retrocoleccion

import es.retrocoleccion.data.Anuncios
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Juego
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PruebaAnuncios {
    private val juego = Juego(
        titulo = "Pokémon Luna Especial", plataforma = "3ds", estado = Estado.COMPLETO,
        lanzamiento = "2016", genero = "RPG", valorCent = 8500, precioCompraCent = 4000,
    )

    @Test
    fun generaTituloDescripcionYPrecio() {
        val a = Anuncios.generar(juego)
        assertEquals("Pokémon Luna Especial - Nintendo 3DS completo", a.titulo)
        assertTrue(a.descripcion, a.descripcion.contains("Completo: con caja e instrucciones"))
        assertTrue(a.descripcion.contains("Lanzamiento: 2016") && a.descripcion.contains("Género: RPG"))
        assertTrue(a.descripcion.contains("#3ds") && a.descripcion.contains("#nintendo"))
        assertEquals(8500L, a.precioCent)
    }

    @Test
    fun recortaTitulosLargosYUsaElEstado() {
        val a = Anuncios.generar(juego.copy(titulo = "Professor Layton y el Legado de los Ashalanti Edición Especial", estado = Estado.SUELTO))
        assertTrue(a.titulo, a.titulo.length <= Anuncios.MAX_TITULO && a.titulo.endsWith("…"))
        assertTrue(a.descripcion.contains("Solo el cartucho"))
    }
}
