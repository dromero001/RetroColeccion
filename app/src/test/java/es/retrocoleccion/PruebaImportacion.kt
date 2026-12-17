package es.retrocoleccion

import es.retrocoleccion.data.CompraImportable
import es.retrocoleccion.data.Copia
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Importacion
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Tipo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Importar compras (v3) y tipos de artículo: consolas y periféricos. */
class PruebaImportacion {

    private val json = """
        {"app": "RetroColeccion-compras", "formato": 1, "generado": 1797000000000, "compras": [
          {"origen": "vinted:1000000001:0:0", "tipo": "juego", "titulo": "Tomodachi Life", "tituloAnuncio": "Tomodachi Life 3DS",
           "plataforma": "3ds", "slug": "tomodachi-life", "estado": "completo", "precioCent": 850, "fecha": 1796385600000,
           "sitio": "Vinted", "vendedor": "vendedor_prueba_1", "notas": "Comprado en Vinted a vendedor_prueba_1", "fotos": ["fotos/a_1.jpg"],
           "revisar": false},
          {"origen": "wallapop:abc:0", "tipo": "consola", "titulo": "PS Vita negra", "tituloAnuncio": "PS Vita negra",
           "plataforma": "vita", "slug": null, "estado": "suelto", "precioCent": 4000, "fecha": null,
           "sitio": "Wallapop", "vendedor": "x", "notas": "", "fotos": [], "revisar": false},
          {"origen": "vinted:1:0", "tipo": "juego", "titulo": "Pack juegos Nintendo", "tituloAnuncio": "Pack juegos Nintendo",
           "plataforma": "3ds", "slug": null, "estado": "completo", "precioCent": 6500, "fecha": 1796000000000,
           "sitio": "Vinted", "vendedor": "y", "notas": "", "fotos": [], "revisar": true}
        ]}
    """.trimIndent()

    @Test
    fun leeElFicheroDeCompras() {
        val l = Importacion.leer(json)
        assertEquals(3, l.size)
        val t = l[0]
        assertEquals("vinted:1000000001:0:0", t.origen)
        assertEquals(Tipo.JUEGO, t.tipo)
        assertEquals("tomodachi-life", t.slug)
        assertEquals(Estado.COMPLETO, t.estado)
        assertEquals(850L, t.precioCent)
        assertEquals(listOf("fotos/a_1.jpg"), t.fotos)
        val vita = l[1]
        assertEquals(Tipo.CONSOLA, vita.tipo)
        assertNull(vita.slug)
        assertNull(vita.fecha)
        assertEquals(Estado.SUELTO, vita.estado)
        assertTrue(l[2].revisar)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaOtrosFicheros() {
        Importacion.leer("""{"app": "otra", "compras": []}""")
    }

    @Test
    fun loYaImportadoNoVuelveASalir() {
        val l = Importacion.leer(json)
        assertEquals(listOf("wallapop:abc:0", "vinted:1:0"), Importacion.pendientes(l, listOf("vinted:1000000001:0:0")).map { it.origen })
    }

    private fun compra(origen: String, fecha: Long, precio: Long, estado: Estado = Estado.COMPLETO) = CompraImportable(
        origen = origen, tipo = Tipo.JUEGO, titulo = "Spirit Camera", tituloAnuncio = "Spirit Camera 3DS", plataforma = "3ds",
        slug = "spirit-camera", estado = estado, precioCent = precio, fecha = fecha, sitio = "Wallapop", vendedor = "Vendedor de prueba",
        notas = "", fotos = emptyList(), revisar = false,
    )

    @Test
    fun unaCopiaTuyaSoloCubreUnaCompra() {
        val dia = 86_400_000L
        val c1 = compra("w:1", 100 * dia, 2000)
        val c2 = compra("w:2", 101 * dia, 2050)
        val mia = Juego(titulo = "Spirit Camera", plataforma = "3ds", slugRetroIndex = "spirit-camera", precioCompraCent = 2050,
            fechaCompra = 101 * dia)
        val dup = Importacion.posiblesDuplicados(listOf(c1, c2), listOf(mia))
        assertEquals(setOf("w:2"), dup.keys) // la de fecha y precio más parecidos
        // Otro estado, otra plataforma o una copia ya importada no cuentan.
        assertTrue(Importacion.posiblesDuplicados(listOf(compra("w:3", 0, 1000, Estado.SUELTO)), listOf(mia)).isEmpty())
        assertTrue(Importacion.posiblesDuplicados(listOf(c1), listOf(mia.copy(plataforma = "ds"))).isEmpty())
        assertTrue(Importacion.posiblesDuplicados(listOf(c1), listOf(mia.copy(origenCompra = "w:9"))).isEmpty())
    }

    @Test
    fun sinFichaSeComparaPorTitulo() {
        val c = compra("w:1", 0, 1000).copy(slug = null, titulo = "Pokémon Y")
        val mia = Juego(titulo = "pokemon y", plataforma = "3ds")
        assertEquals(setOf("w:1"), Importacion.posiblesDuplicados(listOf(c), listOf(mia)).keys)
    }

    @Test
    fun laCompraPasaAJuegoConSuOrigenYPrecioTotal() {
        val l = Importacion.leer(json)
        val j = Importacion.aJuego(l[0], listOf("/fotos/x.jpg"))
        assertEquals("Tomodachi Life", j.titulo)
        assertEquals("tomodachi-life", j.slugRetroIndex)
        assertEquals(850L, j.precioCompraCent)
        assertEquals("vinted:1000000001:0:0", j.origenCompra)
        assertEquals(listOf("/fotos/x.jpg"), j.fotos)
        assertEquals("Vinted", j.etiquetas)
        assertTrue(j.notas.contains("Anuncio: «Tomodachi Life 3DS»"))
        assertTrue(j.tieneCaja && j.tieneManual && j.tieneCartucho)

        val vita = Importacion.aJuego(l[1], emptyList())
        assertEquals(Tipo.CONSOLA, vita.tipo)
        assertNull(vita.slugRetroIndex)
        assertFalse(vita.tieneCaja || vita.tieneManual || vita.tieneCartucho)
        assertEquals("Sin caja", vita.contenido)
        assertEquals(4000L, vita.valorColeccionCent) // sin precio RetroIndex cuenta lo que pagaste
    }

    @Test
    fun consolasYPerifericosEnElCsv() {
        val csv = Copia.csv(listOf(
            Juego(titulo = "Nintendo 3DS XL", tipo = Tipo.CONSOLA, modelo = "3DS XL", color = "Negro", numeroSerie = "SN123", tieneCaja = true),
        ))
        val lineas = csv.trim('﻿').split("\r\n")
        assertTrue(lineas[0].endsWith(";Tipo;Modelo;Color;Número de serie"))
        assertTrue(lineas[1].endsWith(";Consola;3DS XL;Negro;SN123"))
    }
}
