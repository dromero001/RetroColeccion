package es.retrocoleccion

import es.retrocoleccion.data.Avisos
import es.retrocoleccion.data.Copia
import es.retrocoleccion.data.Deseo
import es.retrocoleccion.data.Estadisticas
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Juego
import es.retrocoleccion.ui.screens.Filtro
import es.retrocoleccion.ui.screens.Orden
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class PruebasV2 {
    private fun ms(a: Int, m: Int, d: Int) = LocalDate.of(a, m, d).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun avisoDeJuegoSaltaUnaVezYSeRearmaAlBajar() {
        val j = Juego(id = 1, titulo = "Pokémon Sol", precioCompraCent = 1500, alertaPrecioCent = 3000, valorCent = 3200)
        val (j1, a1) = Avisos.revisarJuego(j)
        assertNotNull(a1)
        assertEquals(3200L, j1.alertaAvisadaCent)
        // La noche siguiente sigue alto: no repite
        assertNull(Avisos.revisarJuego(j1.copy(valorCent = 3300)).second)
        // Baja: se rearma; vuelve a subir: avisa otra vez
        val (j2, a2) = Avisos.revisarJuego(j1.copy(valorCent = 2500))
        assertNull(a2); assertNull(j2.alertaAvisadaCent)
        assertNotNull(Avisos.revisarJuego(j2.copy(valorCent = 3100)).second)
        // Sin umbral o vendido: nunca avisa
        assertNull(Avisos.revisarJuego(j.copy(alertaPrecioCent = null)).second)
        assertNull(Avisos.revisarJuego(j.copy(vendido = true)).second)
    }

    @Test
    fun avisoDeDeseoCuandoBajaDelMaximo() {
        val d = Deseo(id = 2, titulo = "Zelda", precioMaxCent = 2000, valorCent = 2500)
        assertNull(Avisos.revisarDeseo(d).second)
        val (d1, a) = Avisos.revisarDeseo(d.copy(valorCent = 1900))
        assertNotNull(a); assertEquals(1900L, d1.avisadoCent)
        assertNull(Avisos.revisarDeseo(d1.copy(valorCent = 1800)).second)
    }

    @Test
    fun sinPrecioRetroIndexCuentaElPrecioDeCompra() {
        assertEquals(1200L, Juego(titulo = "x", precioCompraCent = 1200).valorColeccionCent)
        assertEquals(3000L, Juego(titulo = "x", precioCompraCent = 1200, valorCent = 3000).valorColeccionCent)
        assertEquals(0L, Juego(titulo = "x").valorColeccionCent)
        assertNull(Juego(titulo = "x", precioCompraCent = 1200).gananciaPotencialCent)
    }

    @Test
    fun gananciaRestaLosGastosDeVenta() {
        val j = Juego(titulo = "x", precioCompraCent = 1000, vendido = true, precioVentaCent = 2500, gastosVentaCent = 350)
        assertEquals(1150L, j.gananciaCent)
        assertEquals("Caja, manual y cartucho", Juego(titulo = "x").contenido)
        assertEquals("Solo cartucho", Juego(titulo = "x", tieneCaja = false, tieneManual = false).contenido)
    }

    @Test
    fun estadisticasPorPeriodoYMes() {
        val juegos = listOf(
            Juego(titulo = "A", plataforma = "3ds", precioCompraCent = 1000, fechaCompra = ms(2026, 10, 5), valorCent = 1500, rareza = "6/10 · Raro"),
            Juego(titulo = "B", plataforma = "ds", precioCompraCent = 500, fechaCompra = ms(2026, 11, 2), valorCent = 400, aLaVenta = true),
            Juego(titulo = "C", plataforma = "3ds", precioCompraCent = 800, fechaCompra = ms(2026, 9, 1), vendido = true,
                precioVentaCent = 2000, fechaVenta = ms(2026, 11, 20), gastosVentaCent = 200),
            Juego(titulo = "Viejo", plataforma = "3ds", precioCompraCent = 300, fechaCompra = ms(2025, 1, 1), valorCent = 900),
            // Sin ficha en RetroIndex: cuenta por lo que pagaste
            Juego(titulo = "Sin ficha", plataforma = "gba", precioCompraCent = 700, fechaCompra = ms(2024, 5, 1)),
        )
        val e = Estadisticas.calcular(juegos, ms(2026, 10, 1), ms(2026, 12, 31), ZoneOffset.UTC)
        assertEquals(4, e.enColeccion)
        assertEquals(3500L, e.valorActual)        // 1500 + 400 + 900 + 700 (precio de compra)
        assertEquals(2500L, e.invertidoActual)
        assertEquals(700L, e.porPlataforma.first { it.plataforma == "gba" }.valor)
        assertEquals(1, e.aLaVenta)
        assertEquals(2, e.comprados)        // A y B (C y Viejo se compraron antes)
        assertEquals(1500L, e.gastado)
        assertEquals(1, e.vendidos)
        assertEquals(2000L, e.cobrado)
        assertEquals(1000L, e.gananciaVentas) // 2000 - 800 - 200
        assertEquals(listOf("Octubre 2026", "Noviembre 2026"), e.meses.map { it.nombre })
        assertEquals(2000L, e.meses[1].cobrado)
        assertEquals("3ds", e.porPlataforma.first().plataforma)
        assertEquals("A", e.masRaros.single().titulo)
    }

    @Test
    fun csvParaExcelEnEspanol() {
        val csv = Copia.csv(listOf(
            Juego(titulo = "Pokémon; edición \"especial\"", precioCompraCent = 1250, valorCent = 8500, notas = "línea1\nlínea2"),
            Juego(titulo = "B", vendido = true, precioCompraCent = 2000, precioVentaCent = 1850),
        ))
        assertTrue(csv.startsWith("﻿Título;Plataforma;"))
        val lineas = csv.trim('﻿').split("\r\n")
        assertTrue(lineas[1], lineas[1].startsWith("\"Pokémon; edición \"\"especial\"\"\";Nintendo 3DS;Completo"))
        assertTrue(lineas[1].contains(";12,50;") && lineas[1].contains(";85,00;"))
        assertTrue(csv.contains(";-1,50;")) // ganancia negativa de B
    }

    @Test
    fun filtrosYOrden() {
        val l = listOf(
            Juego(id = 1, titulo = "b", plataforma = "3ds", valorCent = 100, etiquetas = "rpg, nintendo", rareza = "2/10"),
            Juego(id = 2, titulo = "a", plataforma = "ds", valorCent = 900, aLaVenta = true, rareza = "8/10"),
            Juego(id = 3, titulo = "c", plataforma = "3ds", estado = Estado.SUELTO, slugRetroIndex = null),
        )
        assertEquals(listOf(2L, 1L, 3L), Filtro().aplicar(l).map { it.id })
        assertEquals(listOf(2L, 1L, 3L), Filtro(orden = Orden.VALOR).aplicar(l).map { it.id })
        assertEquals(listOf(2L, 1L, 3L), Filtro(orden = Orden.RAREZA).aplicar(l).map { it.id })
        assertEquals(listOf(2L), Filtro(soloALaVenta = true).aplicar(l).map { it.id })
        assertEquals(listOf(1L, 3L), Filtro(plataforma = "3ds").aplicar(l).map { it.id })
        assertEquals(listOf(1L), Filtro(etiqueta = "rpg").aplicar(l).map { it.id })
        assertEquals(listOf(3L), Filtro(estado = Estado.SUELTO).aplicar(l).map { it.id })
        assertEquals(listOf(1L), Filtro(texto = "B").aplicar(l).map { it.id })
    }
}
