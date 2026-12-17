package es.retrocoleccion.precios

import android.content.Context

/**
 * Sabor «publica»: sin fuente automática de precios. El valor de mercado de cada copia se escribe a mano, con ayuda
 * de los botones «Consultar precio en…» (ver [EnlacesPrecio]). Una fuente opcional se puede añadir en otro sabor
 * implementando [FuentePrecios].
 */
object FuenteDelSabor {
    fun crear(ctx: Context): FuentePrecios? = null
}
