package es.retrocoleccion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.precios.Busqueda

enum class Orden(val texto: String) {
    NOMBRE("Nombre"),
    VALOR("Valor de mercado"),
    GANANCIA("Ganancia si lo vendes"),
    RAREZA("Rareza"),
    COMPRA_RECIENTE("Compra más reciente"),
    PRECIO_COMPRA("Precio de compra"),
    PLATAFORMA("Plataforma"),
}

/** Filtros de la lista de la colección (null = todos). */
data class Filtro(
    val texto: String = "",
    val orden: Orden = Orden.NOMBRE,
    val plataforma: String? = null,
    val estado: Estado? = null,
    val etiqueta: String? = null,
    val soloALaVenta: Boolean = false,
    val soloSinFicha: Boolean = false,
) {
    val activos: Int
        get() = listOf(plataforma != null, estado != null, etiqueta != null, soloALaVenta, soloSinFicha).count { it }

    fun aplicar(lista: List<Juego>): List<Juego> {
        val q = Busqueda.normalizar(texto)
        return lista
            .filter { q.isBlank() || Busqueda.normalizar(it.titulo).contains(q) }
            .filter { plataforma == null || it.plataforma == plataforma }
            .filter { estado == null || it.estado == estado }
            .filter { etiqueta == null || etiqueta in it.listaEtiquetas }
            .filter { !soloALaVenta || it.aLaVenta }
            .filter { !soloSinFicha || it.slugRetroIndex == null }
            .let { l ->
                when (orden) {
                    Orden.NOMBRE -> l.sortedBy { it.titulo.lowercase() }
                    Orden.VALOR -> l.sortedByDescending { it.valorCent ?: -1 }
                    Orden.GANANCIA -> l.sortedByDescending { it.gananciaPotencialCent ?: Long.MIN_VALUE }
                    Orden.RAREZA -> l.sortedByDescending { rarezaNumero(it.rareza) }
                    Orden.COMPRA_RECIENTE -> l.sortedByDescending { it.fechaCompra ?: it.creado }
                    Orden.PRECIO_COMPRA -> l.sortedByDescending { it.precioCompraCent ?: -1 }
                    Orden.PLATAFORMA -> l.sortedWith(compareBy({ Plataformas.nombre(it.plataforma) }, { it.titulo.lowercase() }))
                }
            }
    }

    companion object {
        /** "6/10 · Raro" → 6 */
        fun rarezaNumero(r: String): Int = r.substringBefore('/').trim().toIntOrNull() ?: -1
    }
}

/** Fila de chips: orden y filtros. */
@Composable
/** [conFicha]: hay fuente de precios, así que tiene sentido el filtro «Sin ficha». */
fun BarraFiltros(juegos: List<Juego>, filtro: Filtro, conEstado: Boolean = true, conFicha: Boolean = true, cambiar: (Filtro) -> Unit) {
    val plataformas = juegos.map { it.plataforma }.distinct().sortedBy { Plataformas.nombre(it) }
    val etiquetas = juegos.flatMap { it.listaEtiquetas }.distinct().sorted()
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            ChipMenu(
                texto = "Orden: ${filtro.orden.texto}",
                icono = true,
                opciones = Orden.entries.map { it.texto to { cambiar(filtro.copy(orden = it)) } },
                marcado = filtro.orden != Orden.NOMBRE,
            )
        }
        item {
            FilterChip(selected = filtro.soloALaVenta, onClick = { cambiar(filtro.copy(soloALaVenta = !filtro.soloALaVenta)) },
                label = { Text("A la venta") })
        }
        if (plataformas.size > 1) item {
            ChipMenu(
                texto = filtro.plataforma?.let { Plataformas.nombre(it) } ?: "Plataforma",
                opciones = listOf("Todas" to { cambiar(filtro.copy(plataforma = null)) }) +
                    plataformas.map { p -> Plataformas.nombre(p) to { cambiar(filtro.copy(plataforma = p)) } },
                marcado = filtro.plataforma != null,
            )
        }
        if (conEstado) item {
            ChipMenu(
                texto = filtro.estado?.etiqueta ?: "Estado",
                opciones = listOf("Todos" to { cambiar(filtro.copy(estado = null)) }) +
                    Estado.entries.map { e -> e.etiqueta to { cambiar(filtro.copy(estado = e)) } },
                marcado = filtro.estado != null,
            )
        }
        if (etiquetas.isNotEmpty()) item {
            ChipMenu(
                texto = filtro.etiqueta ?: "Etiqueta",
                opciones = listOf("Todas" to { cambiar(filtro.copy(etiqueta = null)) }) +
                    etiquetas.map { e -> e to { cambiar(filtro.copy(etiqueta = e)) } },
                marcado = filtro.etiqueta != null,
            )
        }
        if (conEstado && conFicha) item {
            FilterChip(selected = filtro.soloSinFicha, onClick = { cambiar(filtro.copy(soloSinFicha = !filtro.soloSinFicha)) },
                label = { Text("Sin ficha") })
        }
    }
}

@Composable
private fun ChipMenu(texto: String, opciones: List<Pair<String, () -> Unit>>, marcado: Boolean, icono: Boolean = false) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = marcado,
            onClick = { abierto = true },
            label = { Text(texto) },
            leadingIcon = if (icono) ({ Icon(Icons.AutoMirrored.Filled.Sort, null, Modifier.size(18.dp)) }) else null,
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { (t, accion) -> DropdownMenuItem(text = { Text(t) }, onClick = { abierto = false; accion() }) }
        }
    }
}
