package es.retrocoleccion.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Estado
import es.retrocoleccion.ui.ColoresSerie
import es.retrocoleccion.ui.FiltroFechas
import es.retrocoleccion.ui.GraficaLineas
import es.retrocoleccion.ui.Punto
import es.retrocoleccion.ui.SelectorFechas
import es.retrocoleccion.ui.Serie
import es.retrocoleccion.ui.app

/** Orden fijo de colores por estado: el color sigue al estado en todas las gráficas. */
private val ORDEN_ESTADOS = listOf(Estado.COMPLETO, Estado.SUELTO, Estado.PRECINTADO)

/** Evolución del precio (fuente de precios) de un juego (sus tres estados) con filtro de fechas. */
@Composable
fun TarjetaHistorial(plataforma: String, slug: String) {
    val repo = app().repo
    var filtro by remember { mutableStateOf(FiltroFechas()) }
    val datos = ORDEN_ESTADOS.map { e ->
        val h by remember(plataforma, slug, e) { repo.historial(plataforma, slug, e) }.collectAsState(initial = emptyList())
        e to h
    }
    val series = datos.mapIndexed { i, (e, h) ->
        Serie(e.etiqueta, ColoresSerie.de(i), h.filter { filtro.contiene(it.fecha) }.map { Punto(it.fecha, it.cent) })
    }.filter { it.puntos.isNotEmpty() }
    val totalPuntos = datos.sumOf { it.second.size }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Evolución del precio", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            if (totalPuntos < 2) {
                Text(
                    "Aún hay pocos datos. El precio se guarda cada noche y cada vez que calculas el valor, " +
                        "así que la gráfica se irá llenando sola.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            SelectorFechas(filtro) { filtro = it }
            Spacer(Modifier.height(8.dp))
            if (series.isEmpty()) {
                Text("Sin datos en este periodo.", style = MaterialTheme.typography.bodySmall)
            } else {
                GraficaLineas(series, alto = 180.dp)
            }
        }
    }
}
