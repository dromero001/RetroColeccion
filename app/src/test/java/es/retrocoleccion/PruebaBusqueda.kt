package es.retrocoleccion

import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.parsearEuros
import es.retrocoleccion.precios.Busqueda
import es.retrocoleccion.precios.EnlacesPrecio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder

/** Búsqueda aproximada de títulos, importes en euros y enlaces «Consultar precio en…» (código común). */
class PruebaBusqueda {

    /** Las [n] primeras sugerencias para un título, como en el buscador de la app. */
    private fun sugerencias(titulo: String, n: Int = 3): List<String> {
        val q = Busqueda.normalizar(titulo)
        return CatalogoDePrueba.tresDS.fichas
            .sortedByDescending { Busqueda.parecido(q, Busqueda.normalizar(it.nombre)) }
            .take(n).map { it.slug }
    }

    @Test
    fun sugiereLaFichaAunqueElTituloNoSeaIgual() {
        assertEquals("pokemon-luna-especial", sugerencias("pokemon luna especial")[0])
        assertEquals("pokemon-sol", sugerencias("Pokémon Sol")[0])
        // Distingue Sol de Ultra Sol
        assertEquals("pokemon-ultra-sol", sugerencias("Pokemon Ultrasol")[0])
        // Nombre completo con «The Legend of» y signos: debe proponer las versiones de Ocarina of Time 3D
        val zelda = sugerencias("The Legend of Zelda: Ocarina of Time 3D")
        assertTrue(zelda.toString(), zelda[0].startsWith("zelda-ocarina-of-time"))
        assertEquals("pac-man-party-3d", sugerencias("Pac-Man Party")[0])
        // Número romano / árabe
        assertEquals("pac-man-aventuras-fantasmales-2-nintendo", sugerencias("Pac-Man y las Aventuras Fantasmales II")[0])
        // El buscador de la app
        assertEquals("pokemon-sol", Busqueda.buscar(CatalogoDePrueba.tresDS, "pokemon sol").first().slug)
    }

    @Test
    fun entiendeImportesEnEuros() {
        assertEquals(1250L, parsearEuros("12,50"))
        assertEquals(1250L, parsearEuros("12.50"))
        assertEquals(1200L, parsearEuros("12"))
        assertEquals(123456L, parsearEuros("1.234,56"))
        assertEquals(123400L, parsearEuros("1.234 €"))
        assertEquals(8500L, parsearEuros("85 €"))
        assertEquals(1150L, parsearEuros("11,50 €"))
        assertNull(parsearEuros(""))
        assertNull(parsearEuros("abc"))
        assertNull(parsearEuros("Sin dato"))
    }

    @Test
    fun enlacesParaConsultarPrecio() {
        val e = EnlacesPrecio.para("Pokémon Sol", "3ds", Estado.COMPLETO, "PAL España", slug = null).associateBy { it.sitio }
        assertEquals(setOf("PriceCharting", "eBay (vendidos)", "Wallapop", "Vinted", "RetroIndex"), e.keys)
        assertTrue(e.getValue("PriceCharting").url.startsWith("https://www.pricecharting.com/"))
        assertEquals("Pokémon Sol PAL Nintendo 3DS", URLDecoder.decode(e.getValue("PriceCharting").url.substringAfter("&q="), "UTF-8"))
        val ebay = e.getValue("eBay (vendidos)").url
        assertTrue(ebay, ebay.startsWith("https://www.ebay.es/") && "LH_Sold=1" in ebay && "LH_Complete=1" in ebay)
        assertEquals("Pokémon Sol Nintendo 3DS completo", URLDecoder.decode(ebay.substringAfter("_nkw=").substringBefore("&"), "UTF-8"))
        assertEquals("Pokémon Sol Nintendo 3DS completo", URLDecoder.decode(e.getValue("Vinted").url.substringAfter("search_text="), "UTF-8"))
        assertEquals("Pokémon Sol Nintendo 3DS completo", URLDecoder.decode(e.getValue("Wallapop").url.substringAfter("keywords="), "UTF-8"))
        // Sin ficha, RetroIndex se abre en la página de la plataforma (su buscador no se enlaza); con ficha, en la ficha.
        assertEquals("https://retroindex.es/3ds", e.getValue("RetroIndex").url)
        assertEquals("https://retroindex.es/3ds/pokemon-sol", EnlacesPrecio.para("Pokémon Sol", "3ds", slug = "pokemon-sol").last().url)
        // Solo cartucho: no se añade palabra de estado; región no PAL: sin «PAL».
        val suelto = EnlacesPrecio.para("Zelda", "3ds", Estado.SUELTO, "NTSC-U (América)").associateBy { it.sitio }
        assertEquals("Zelda Nintendo 3DS", URLDecoder.decode(suelto.getValue("Vinted").url.substringAfter("search_text="), "UTF-8"))
        assertEquals("Zelda Nintendo 3DS", URLDecoder.decode(suelto.getValue("PriceCharting").url.substringAfter("&q="), "UTF-8"))
    }
}
