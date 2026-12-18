package es.retrocoleccion

import es.retrocoleccion.data.Anuncios
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.REGIONES
import es.retrocoleccion.data.VERSIONES_DE_CAJA
import es.retrocoleccion.data.conCodigo
import es.retrocoleccion.data.regionDe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Versiones de la caja con el triángulo de color de Nintendo of Europe (3.7) y las genéricas de siempre (3.8). */
class PruebaRegiones {

    @Test
    fun losValoresGuardadosDeSiempreSiguenSiendoValidos() {
        // Las copias que ya tiene el usuario guardan estos textos: no pueden cambiar (no hay migración).
        for (antiguo in listOf("PAL España", "PAL Europa", "NTSC-U (América)", "NTSC-J (Japón)", "Otra")) {
            assertTrue(antiguo, antiguo in REGIONES)
        }
        assertEquals("PAL España", REGIONES.first())
    }

    @Test
    fun lasGenericasDeSiempreNoDicenUnaVersionQueNadieEligio() {
        // 3.8: antes de la 3.7, «PAL Europa» era cualquier copia europea no española y «PAL España» cualquier copia
        // española: no pueden mostrarse ni anunciarse como EUR o ESP.
        for (generica in listOf("PAL España", "PAL Europa")) {
            val r = regionDe(generica)!!
            assertNull(generica, r.codigo)
            assertNull(generica, r.colorTriangulo)
            assertEquals(generica, r.conCodigo())
        }
    }

    @Test
    fun cadaVersionTieneSuCodigoYSuColorExactos() {
        val tabla = VERSIONES_DE_CAJA.mapNotNull { r -> r.codigo?.let { Triple(r.nombre, it, r.colorTriangulo) } }
        assertEquals(
            listOf(
                Triple("PAL España, solo español", "ESP", 0xFFFF8498),
                Triple("PAL España y Portugal", "EAP", 0xFFF4D529),
                Triple("PAL Europa multilingüe", "EUR", 0xFF7E3D5D),
                Triple("PAL Italia", "ITA", 0xFF3D7DAB),
                Triple("PAL Francia", "FRA", 0xFFF73427),
                Triple("PAL Alemania", "NOE", 0xFF211E75),
                Triple("PAL Reino Unido", "UKV", 0xFF44AC55),
                Triple("PAL Holanda", "HOL", 0xFF21A8D8),
                Triple("PAL Portugal", "POR", 0xFF4A808B),
                Triple("PAL nórdica", "SCN", 0xFFD7DB1A),
            ),
            tabla,
        )
        VERSIONES_DE_CAJA.filter { it.codigo != null }.forEach { assertTrue(it.nombre, it.idiomas.isNotBlank()) }
    }

    @Test
    fun fueraDeEuropaNoHayTrianguloYUnTextoDesconocidoNoRompe() {
        assertNull(regionDe("NTSC-J (Japón)")?.colorTriangulo)
        assertNull(regionDe("algo raro de una copia antigua"))
        assertEquals("PAL Italia (ITA)", regionDe("PAL Italia")!!.conCodigo())
        assertEquals("Otra", regionDe("Otra")!!.conCodigo())
    }

    @Test
    fun elAnuncioDiceElCodigoSoloSiSeEligioUnaVersion() {
        val juego = Juego(titulo = "Pokémon Sol", plataforma = "3ds", estado = Estado.COMPLETO)
        fun lineaRegion(region: String) =
            Anuncios.generar(juego.copy(region = region)).descripcion.lines().first { "Región:" in it }
        assertEquals("• Región: PAL Italia (ITA)", lineaRegion("PAL Italia"))
        assertEquals("• Región: PAL Europa", lineaRegion("PAL Europa"))
        assertEquals("• Región: PAL España", lineaRegion("PAL España"))
        assertEquals("• Región: algo raro de una copia antigua", lineaRegion("algo raro de una copia antigua"))
    }
}
