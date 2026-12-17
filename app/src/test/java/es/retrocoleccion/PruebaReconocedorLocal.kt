package es.retrocoleccion

import es.retrocoleccion.ai.LineaLeida
import es.retrocoleccion.ai.ReconocedorLocal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprueba cómo se eligen las fichas a partir del texto leído en las fotos, con un catálogo de prueba de
 * 3DS (letras P y Z, solo nombres) y textos parecidos a los de carátulas reales.
 */
class PruebaReconocedorLocal {

    private val catalogo get() = CatalogoDePrueba.tresDS

    private fun primero(vararg lineas: Pair<String, Double>) =
        ReconocedorLocal.sugerir(lineas.map { LineaLeida(it.first, it.second) }, catalogo).first().ficha.slug

    /** Texto pequeño típico de una contraportada, que no debe confundir. */
    private val contraportada = arrayOf(
        "Explora un nuevo mundo bajo el sol de Alola" to 0.2,
        "Solo para Nintendo 3DS" to 0.15,
        "PEGI 7 www.pegi.info" to 0.1,
        "Nintendo 3DS" to 0.3,
    )

    @Test
    fun portadaConElTituloJunto() {
        // En la carátula española pone «Ultrasol» junto; en RetroIndex es «Pokémon Ultra Sol».
        assertEquals("pokemon-ultra-sol", primero("POKÉMON" to 1.0, "ULTRASOL" to 0.8, *contraportada))
    }

    @Test
    fun noConfundeSolConUltraSolNiLunaConSol() {
        assertEquals("pokemon-sol", primero("POKÉMON" to 1.0, "SOL" to 0.9, *contraportada))
        assertEquals("pokemon-luna", primero("POKÉMON" to 1.0, "LUNA" to 0.9, *contraportada))
    }

    @Test
    fun tituloEnVariasLineasConLogo() {
        val r = primero(
            "THE LEGEND OF" to 0.4, "ZELDA" to 1.0, "OCARINA OF TIME" to 0.55, "3D" to 0.6,
            "Vive la aventura de Link en 3D" to 0.15, *contraportada,
        )
        assertTrue(r, r.startsWith("zelda-ocarina-of-time"))
    }

    @Test
    fun ignoraElTextoPequenoDeLaContraportada() {
        assertEquals("pac-man-party-3d", primero("PAC-MAN" to 1.0, "PARTY 3D" to 0.7, *contraportada))
    }

    @Test
    fun sinTextoNoSugiereNada() {
        assertTrue(ReconocedorLocal.sugerir(emptyList(), catalogo).isEmpty())
        assertTrue(ReconocedorLocal.sugerir(listOf(LineaLeida("Nintendo 3DS", 1.0)), catalogo).isEmpty())
    }
}

/** Texto que ML Kit leyó de verdad en el dispositivo con carátulas reales (logotipos estilizados). */
class PruebaReconocedorTextoReal {
    private val catalogo get() = CatalogoDePrueba.tresDS

    private fun top3(vararg l: Pair<String, Double>) =
        ReconocedorLocal.sugerir(l.map { LineaLeida(it.first, it.second) }, catalogo, max = 3).map { it.ficha.slug }

    @Test
    fun zeldaConLogoMalLeido() {
        val r = top3(
            "12" to 0.70, "www.pegi.Iinfo" to 0.17, "THE LEGEND OF" to 0.20, "ELDA" to 1.00,
            "OCARINA OF TIME 3D" to 0.28, "Nintendo" to 0.23, "NINTENDgBDS." to 0.45,
        )
        assertTrue(r.toString(), r.first().startsWith("zelda-ocarina-of-time"))
    }

    @Test
    fun pokemonLunaEspecialConLogoMalLeido() {
        val r = top3(
            "iSteelBook incuido!" to 0.10, "The Pokémon Company" to 0.16, "POKCN" to 0.82, "7" to 0.23,
            "LUNAR" to 1.00, "ww.pegi.info" to 0.14, "(EDICIÓN ESPECIAL" to 0.19, "NINTINDO" to 0.08,
            "NINTENDg3DS." to 0.42, "COMPATIBLE" to 0.09, "CON" to 0.07, "(Nintendo MNTEG20S" to 0.19, "marcadeagua" to 0.28,
        )
        assertEquals(r.toString(), "pokemon-luna-especial", r.first())
    }

    @Test
    fun pokemonUltraSunEnIngles() {
        // Carátula inglesa («Ultra Sun»): RetroIndex lo llama «Ultra Sol». Debe proponer las ediciones Ultra.
        val r = top3(
            "7" to 0.25, "www.pegi.info" to 0.15, "The Pokémon Company" to 0.22, "PORGNOVK" to 1.00,
            "wLTRASUNN" to 0.80, "Nintendo" to 0.31, "inau" to 0.08, "NINTENDO" to 0.07, "NETAORN" to 0.07, "NINTENDg3DS." to 0.64,
        )
        assertTrue(r.toString(), "pokemon-ultra-sol" in r)
    }

    @Test
    fun eligeSoloCuandoUnaFichaDestaca() {
        fun s(vararg p: Double) = p.mapIndexed { i, x -> es.retrocoleccion.ai.Sugerencia(catalogo.fichas[i], x) }
        assertTrue(ReconocedorLocal.claro(s(1.78, 1.34, 0.82)))   // Luna Especial (real): se elige sola
        assertTrue(!ReconocedorLocal.claro(s(1.74, 1.65)))         // Zelda cartucho/coleccionista: pregunta
        assertTrue(!ReconocedorLocal.claro(s(0.70, 0.70)))         // Ultra Sol/Ultra Luna: pregunta
        assertTrue(ReconocedorLocal.claro(s(1.5)))                 // una sola y buena
        assertTrue(!ReconocedorLocal.claro(s()))
    }

    @Test
    fun parecidoDePalabras() {
        assertTrue(ReconocedorLocal.parecidoPalabra("zelda", "elda") >= 0.74)
        assertTrue(ReconocedorLocal.parecidoPalabra("luna", "lunar") >= 0.74)
        assertTrue(ReconocedorLocal.parecidoPalabra("ultra", "wltrasunn") >= 0.65)
        assertTrue(ReconocedorLocal.parecidoPalabra("sol", "console") < 0.74)
    }
}
