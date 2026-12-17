package es.retrocoleccion.precios

import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Plataformas
import java.net.URLEncoder

/** Un sitio donde consultar el precio de un juego: solo se abre el enlace en el navegador (la app no lee esas webs). */
data class EnlacePrecio(val sitio: String, val url: String)

/**
 * Enlaces «Consultar precio en…» para un juego: búsqueda por título y plataforma (y estado cuando el sitio lo
 * entiende) en PriceCharting, eBay (vendidos, eBay España), Wallapop, Vinted y retroindex.es.
 */
object EnlacesPrecio {

    private fun cod(s: String) = URLEncoder.encode(s.trim().replace(Regex("\\s+"), " "), "UTF-8")

    /** Palabra que suelen usar los vendedores para el estado (en «solo cartucho» no se añade nada para no filtrar de más). */
    private fun palabraEstado(e: Estado?) = when (e) {
        Estado.COMPLETO -> "completo"
        Estado.PRECINTADO -> "precintado"
        else -> ""
    }

    fun para(titulo: String, plataforma: String, estado: Estado? = null, region: String = "", slug: String? = null): List<EnlacePrecio> {
        val nombrePlataforma = Plataformas.nombre(plataforma)
        val base = "$titulo $nombrePlataforma"
        val conEstado = "$base ${palabraEstado(estado)}"
        // PriceCharting separa las versiones PAL («PAL Nintendo 3DS»); su ficha muestra todos los estados.
        val pricecharting = (if (region.startsWith("PAL")) "$titulo PAL $nombrePlataforma" else base)
        return listOf(
            EnlacePrecio("PriceCharting", "https://www.pricecharting.com/search-products?type=prices&q=${cod(pricecharting)}"),
            EnlacePrecio("eBay (vendidos)", "https://www.ebay.es/sch/i.html?_nkw=${cod(conEstado)}&LH_Sold=1&LH_Complete=1"),
            EnlacePrecio("Wallapop", "https://es.wallapop.com/search?keywords=${cod(conEstado)}"),
            EnlacePrecio("Vinted", "https://www.vinted.es/catalog?search_text=${cod(conEstado)}"),
            // retroindex.es: su ficha si se conoce; si no, la página de la plataforma (su buscador no se enlaza).
            EnlacePrecio(
                "RetroIndex",
                if (slug != null) "https://retroindex.es/$plataforma/$slug" else "https://retroindex.es/$plataforma",
            ),
        )
    }
}
