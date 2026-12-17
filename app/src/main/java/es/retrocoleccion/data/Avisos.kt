package es.retrocoleccion.data

/** Aviso que se muestra como notificación. */
data class AvisoPrecio(val titulo: String, val texto: String, val idJuego: Long? = null, val idDeseo: Long? = null)

/**
 * Reglas de los avisos de precio. Un aviso salta una vez al cruzar el umbral; no se repite cada noche
 * mientras siga por encima (o por debajo), y vuelve a poder saltar si el precio vuelve a cruzarlo.
 */
object Avisos {

    /** Juego de la colección: avisa cuando el precio de la fuente llega a [Juego.alertaPrecioCent]. */
    fun revisarJuego(j: Juego): Pair<Juego, AvisoPrecio?> {
        val umbral = j.alertaPrecioCent ?: return j to null
        val valor = j.valorCent ?: return j to null
        if (j.vendido) return j to null
        return if (valor >= umbral) {
            if (j.alertaAvisadaCent != null) j to null
            else j.copy(alertaAvisadaCent = valor) to AvisoPrecio(
                titulo = "${j.titulo} vale ${euros(valor)}",
                texto = "Ha llegado a tu precio de aviso (${euros(umbral)}). Lo compraste por ${euros(j.precioCompraCent)}: " +
                    "ganarías ${eurosConSigno(j.gananciaPotencialCent)}.",
                idJuego = j.id,
            )
        } else {
            j.copy(alertaAvisadaCent = null) to null
        }
    }

    /** Deseo: avisa cuando el precio de la fuente baja a tu máximo o menos. */
    fun revisarDeseo(d: Deseo): Pair<Deseo, AvisoPrecio?> {
        val maximo = d.precioMaxCent ?: return d to null
        val valor = d.valorCent ?: return d to null
        return if (valor <= maximo) {
            if (d.avisadoCent != null) d to null
            else d.copy(avisadoCent = valor) to AvisoPrecio(
                titulo = "${d.titulo} a ${euros(valor)}",
                texto = "El precio de mercado ha bajado a tu máximo (${euros(maximo)}). Buen momento para buscarlo.",
                idDeseo = d.id,
            )
        } else {
            d.copy(avisadoCent = null) to null
        }
    }
}
