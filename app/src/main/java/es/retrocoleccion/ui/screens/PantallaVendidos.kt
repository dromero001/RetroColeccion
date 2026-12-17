package es.retrocoleccion.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.eurosConSigno
import es.retrocoleccion.data.fecha
import es.retrocoleccion.ui.Dato
import es.retrocoleccion.ui.Miniatura
import es.retrocoleccion.ui.app
import es.retrocoleccion.ui.theme.ColoresDinero

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaVendidos(abrirJuego: (Long) -> Unit, editarJuego: (Long) -> Unit) {
    val vendidos by app().repo.vendidos.collectAsState(initial = emptyList())
    var aBorrar by remember { mutableStateOf<Juego?>(null) }
    aBorrar?.let { j -> DialogoAcciones(j, editar = { editarJuego(j.id) }) { aBorrar = null } }

    Scaffold(topBar = { TopAppBar(title = { Text("Vendidos") }) }) { relleno ->
        LazyColumn(
            Modifier.fillMaxSize().padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                val compra = vendidos.sumOf { it.precioCompraCent ?: 0 }
                val venta = vendidos.sumOf { it.precioVentaCent ?: 0 }
                val ganancia = venta - compra
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Ganancia total", style = MaterialTheme.typography.labelLarge)
                        Text(
                            eurosConSigno(ganancia),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = ColoresDinero.de(ganancia),
                        )
                        Spacer(Modifier.height(8.dp))
                        Dato("Juegos vendidos", "${vendidos.size}")
                        Dato("Pagado por ellos", euros(compra))
                        Dato("Cobrado al venderlos", euros(venta))
                    }
                }
            }
            if (vendidos.isEmpty()) {
                item {
                    Text(
                        "Aún no has vendido ningún juego. Cuando vendas uno, ábrelo en tu colección y pulsa «Marcar como vendido».",
                        Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(vendidos, key = { it.id }) { j -> FilaVendido(j, onLongClick = { aBorrar = j }) { abrirJuego(j.id) } }
        }
    }
}

@Composable
private fun FilaVendido(j: Juego, onLongClick: () -> Unit = {}, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Miniatura(j.imagen)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(j.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Plataformas.nombre(j.plataforma)} · vendido el ${fecha(j.fechaVenta)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Compra ${euros(j.precioCompraCent)}  →  Venta ${euros(j.precioVentaCent)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                eurosConSigno(j.gananciaCent),
                color = ColoresDinero.de(j.gananciaCent),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
