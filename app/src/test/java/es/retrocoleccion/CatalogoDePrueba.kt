package es.retrocoleccion

import es.retrocoleccion.precios.Catalogo
import es.retrocoleccion.precios.Ficha

/** Catálogo sintético de 3DS (letras P y Z, solo nombres) para las pruebas de búsqueda y reconocimiento. */
object CatalogoDePrueba {
    val tresDS: Catalogo by lazy {
        val texto = javaClass.classLoader!!.getResource("catalogo_3ds.tsv").readText()
        Catalogo("3ds", 0, leer(texto))
    }

    fun leer(texto: String): List<Ficha> = texto.lines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .map { l -> l.split('\t').let { (slug, nombre) -> Ficha(slug, nombre, emptyMap()) } }
}
