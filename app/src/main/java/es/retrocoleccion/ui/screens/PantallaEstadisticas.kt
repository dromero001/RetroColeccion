package es.retrocoleccion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Estadisticas
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.eurosConSigno
import es.retrocoleccion.ui.ColoresSerie
import es.retrocoleccion.ui.Dato
import es.retrocoleccion.ui.FilaBarra
import es.retrocoleccion.ui.FiltroFechas
import es.retrocoleccion.ui.GraficaLineas
import es.retrocoleccion.ui.Punto
import es.retrocoleccion.ui.SelectorFechas
import es.retrocoleccion.ui.Serie
import es.retrocoleccion.ui.app
import es.retrocoleccion.ui.theme.ColoresDinero

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaEstadisticas() {
    val repo = app().repo
    val juegos by repo.todos.collectAsState(initial = emptyList())
    val valoraciones by repo.valoraciones.collectAsState(initial = emptyList())
    var filtro by remember { mutableStateOf(FiltroFechas(rango = es.retrocoleccion.ui.Rango.ANIO)) }
    val (desde, hasta) = filtro.intervalo()
    val est = remember(juegos, desde, hasta) { Estadisticas.calcular(juegos, desde, hasta) }

    Scaffold(topBar = { TopAppBar(title = { Text("Estadísticas") }) }) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SelectorFechas(filtro) { filtro = it }

            // ---- Evolución del valor ----
            Tarjeta("Valor de la colección") {
                val puntos = valoraciones.filter { filtro.contiene(it.fecha) }.sortedBy { it.fecha }
                if (puntos.size < 2) {
                    Texto(
                        "Aún hay pocos datos en este periodo. El valor se guarda cada noche y cada vez que pulsas " +
                            "«Calcular valor actual», así que la gráfica se irá llenando sola."
                    )
                } else {
                    GraficaLineas(
                        listOf(
                            Serie("Valor", ColoresSerie.de(0), puntos.map { Punto(it.fecha, it.totalCent) }),
                            Serie("Invertido", ColoresSerie.de(1), puntos.map { Punto(it.fecha, it.invertidoCent) }),
                        ),
                    )
                    val primero = puntos.first().totalCent
                    val ultimo = puntos.last().totalCent
                    Spacer(Modifier.height(6.dp))
                    Dato("Cambio en el periodo", eurosConSigno(ultimo - primero), ColoresDinero.de(ultimo - primero))
                }
            }

            // ---- Ahora mismo ----
            Tarjeta("Ahora mismo") {
                Dato("Juegos en la colección", "${est.enColeccion}")
                Dato("Valor de mercado", euros(est.valorActual))
                Dato("Invertido en ellos", euros(est.invertidoActual))
                Dato("Ganancia si vendieras todo", eurosConSigno(est.valorActual - est.invertidoActual),
                    ColoresDinero.de(est.valorActual - est.invertidoActual), destacado = true)
                if (est.aLaVenta > 0) Dato("A la venta", "${est.aLaVenta} juegos")
            }

            // ---- En el periodo ----
            Tarjeta("En el periodo (${filtro.descripcion})") {
                Dato("Juegos comprados", "${est.comprados}")
                Dato("Gastado en compras", euros(est.gastado))
                Dato("Juegos vendidos", "${est.vendidos}")
                Dato("Cobrado por ventas", euros(est.cobrado))
                Dato("Ganancia de las ventas", eurosConSigno(est.gananciaVentas), ColoresDinero.de(est.gananciaVentas), destacado = true)
            }

            // ---- Por mes ----
            if (est.meses.isNotEmpty()) {
                Tarjeta("Compras y ventas por mes") {
                    val maximo = est.meses.maxOf { maxOf(it.gastado, it.cobrado) }.coerceAtLeast(1)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        es.retrocoleccion.ui.Leyenda(
                            listOf(Serie("Gastado", ColoresSerie.de(1), emptyList()), Serie("Cobrado", ColoresSerie.de(2), emptyList()))
                        )
                    }
                    est.meses.takeLast(12).reversed().forEach { m ->
                        Spacer(Modifier.height(8.dp))
                        Text(m.nombre, style = MaterialTheme.typography.labelLarge)
                        FilaBarra("Gastado", euros(m.gastado), m.gastado.toFloat() / maximo, ColoresSerie.de(1))
                        FilaBarra("Cobrado", euros(m.cobrado) + "  (ganancia ${eurosConSigno(m.ganancia)})",
                            m.cobrado.toFloat() / maximo, ColoresSerie.de(2))
                    }
                }
            }

            // ---- Por plataforma ----
            if (est.porPlataforma.isNotEmpty()) {
                Tarjeta("Valor por plataforma") {
                    val maximo = est.porPlataforma.maxOf { it.valor }.coerceAtLeast(1)
                    est.porPlataforma.forEach { p ->
                        FilaBarra(
                            "${Plataformas.nombre(p.plataforma)} · ${p.juegos} ${if (p.juegos == 1) "juego" else "juegos"}",
                            euros(p.valor), p.valor.toFloat() / maximo, ColoresSerie.de(0),
                        )
                    }
                }
            }

            // ---- Rankings ----
            if (est.mejoresVentas.isNotEmpty()) {
                Tarjeta("Mejores ventas del periodo") {
                    est.mejoresVentas.forEach { j -> Dato(j.titulo, eurosConSigno(j.gananciaCent), ColoresDinero.de(j.gananciaCent)) }
                }
            }
            if (est.masRevalorizados.isNotEmpty()) {
                Tarjeta("Los que más se han revalorizado") {
                    est.masRevalorizados.forEach { j ->
                        Dato(j.titulo, eurosConSigno(j.gananciaPotencialCent), ColoresDinero.de(j.gananciaPotencialCent))
                    }
                }
            }
            if (est.masRaros.isNotEmpty()) {
                Tarjeta("Los más raros de tu colección") {
                    est.masRaros.forEach { j -> Dato(j.titulo, j.rareza) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Tarjeta(titulo: String, contenido: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            contenido()
        }
    }
}

@Composable
private fun Texto(t: String) =
    Text(t, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
