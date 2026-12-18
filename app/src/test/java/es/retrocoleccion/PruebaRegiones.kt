package es.retrocoleccion

import es.retrocoleccion.data.REGIONES
import es.retrocoleccion.data.VERSIONES_DE_CAJA
import es.retrocoleccion.data.conCodigo
import es.retrocoleccion.data.regionDe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Versiones de la caja con el triángulo de color de Nintendo of Europe (18/12/2026). */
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
    fun cadaVersionEuropeaTieneSuCodigoYSuTriangulo() {
        val pal = VERSIONES_DE_CAJA.filter { it.nombre.startsWith("PAL") }
        assertTrue(pal.size >= 10)
        pal.forEach {
            assertNotNull(it.nombre, it.codigo)
            assertNotNull(it.nombre, it.colorTriangulo)
            assertTrue(it.nombre, it.idiomas.isNotBlank())
        }
        assertEquals(pal.size, pal.map { it.codigo }.toSet().size)
        assertEquals("ESP", regionDe("PAL España")?.codigo)
        assertEquals("EAP", regionDe("PAL España y Portugal")?.codigo)
        assertEquals("EUR", regionDe("PAL Europa")?.codigo)
        assertEquals(0xFFFF8498, regionDe("PAL España")?.colorTriangulo)
    }

    @Test
    fun fueraDeEuropaNoHayTrianguloYUnTextoDesconocidoNoRompe() {
        assertNull(regionDe("NTSC-J (Japón)")?.colorTriangulo)
        assertNull(regionDe("algo raro de una copia antigua"))
        assertEquals("PAL Italia (ITA)", regionDe("PAL Italia")!!.conCodigo())
        assertEquals("Otra", regionDe("Otra")!!.conCodigo())
    }
}
