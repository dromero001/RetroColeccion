package es.retrocoleccion

import es.retrocoleccion.ai.LineaLeida
import es.retrocoleccion.ai.ReconocedorLocal
import es.retrocoleccion.data.ResultadoCodigo
import es.retrocoleccion.data.Upcitemdb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Respuestas con el formato documentado por UPCitemdb (no se ha podido consultar la API real desde el
 * entorno de desarrollo) y búsqueda en RetroIndex con nombres de ese estilo.
 */
class PruebaCodigosExternos {
    @Test
    fun leeLosNombresDeLaRespuesta() {
        val ok = """{"code":"OK","total":2,"offset":0,"items":[
            {"ean":"0045496472580","title":"Pac-Man Party 3D (Nintendo 3DS)","brand":"Namco"},
            {"ean":"0045496472580","title":"Pac-Man Party 3D - Nintendo 3DS"}]}"""
        assertEquals(
            ResultadoCodigo.Encontrado(listOf("Pac-Man Party 3D (Nintendo 3DS)", "Pac-Man Party 3D - Nintendo 3DS")),
            Upcitemdb.leer(ok),
        )
        assertEquals(ResultadoCodigo.NoEncontrado, Upcitemdb.leer("""{"code":"OK","total":0,"offset":0,"items":[]}"""))
        assertEquals(ResultadoCodigo.Limite, Upcitemdb.leer("""{"code":"TOO_FAST","message":"..."}"""))
        assertEquals(ResultadoCodigo.Limite, Upcitemdb.leer("""{"code":"EXCEED_LIMIT","message":"..."}"""))
    }

    @Test
    fun normalizaUpcAEan13() {
        assertEquals("0045496472580", es.retrocoleccion.data.normalizarEan("045496472580"))
        assertEquals("0045496472580", es.retrocoleccion.data.normalizarEan("0045496472580"))
        assertEquals("8410101", es.retrocoleccion.data.normalizarEan("8410101"))
        assertEquals("0045496472580", es.retrocoleccion.data.normalizarEan(" 0045 4964 72580 "))
    }

    private val catalogo get() = CatalogoDePrueba.tresDS

    private fun sugerir(nombre: String) = ReconocedorLocal.sugerir(listOf(LineaLeida(nombre, 1.0)), catalogo)

    @Test
    fun elNombreDelCodigoEncuentraLaFicha() {
        val pacman = sugerir("Pac-Man Party 3D (Nintendo 3DS)")
        assertEquals("pac-man-party-3d", pacman.first().ficha.slug)
        assertTrue(ReconocedorLocal.claro(pacman))

        val zelda = sugerir("The Legend of Zelda: Ocarina of Time 3D - Nintendo 3DS")
        assertTrue(zelda.first().ficha.slug.startsWith("zelda-ocarina-of-time"))

        // En inglés «Ultra Sun» no coincide con «Ultra Sol»: propone las ediciones Ultra para elegir.
        val ultra = sugerir("Pokemon Ultra Sun (Nintendo 3DS)").map { it.ficha.slug }
        assertTrue(ultra.toString(), "pokemon-ultra-sol" in ultra.take(3))
    }
}
