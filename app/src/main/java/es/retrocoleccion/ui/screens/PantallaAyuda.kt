package es.retrocoleccion.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Ayuda
import es.retrocoleccion.ui.app

/** Ayuda de la app: guía de inicio y secciones cortas por función (resumen de docs/MANUAL_USUARIO.md). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAyuda(volver: () -> Unit, verGuia: () -> Unit) {
    // La primera sección («Primeros pasos») empieza abierta.
    val abiertas = remember { mutableStateListOf(0) }
    val secciones = Ayuda.secciones(app().fuente?.nombre)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ayuda") },
                navigationIcon = { IconButton(onClick = volver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
    ) { relleno ->
        LazyColumn(
            Modifier.fillMaxSize().padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedButton(onClick = verGuia, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ver la guía de inicio")
                }
            }
            itemsIndexed(secciones) { i, s ->
                val abierta = i in abiertas
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { if (abierta) abiertas.remove(i) else abiertas.add(i) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.titulo, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Icon(if (abierta) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (abierta) "Cerrar" else "Abrir")
                    }
                    if (abierta) {
                        Column(
                            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            s.parrafos.forEach { p -> Text("• $p", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
            item {
                Text(
                    "El manual completo está en la documentación del proyecto (docs/MANUAL_USUARIO.md).",
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Guía breve de la primera vez: unas pocas páginas con «Saltar», «Anterior» y «Siguiente».
 * [terminar] se llama al saltarla, al acabarla o al cerrarla con Atrás.
 */
@Composable
fun GuiaInicial(terminar: () -> Unit) {
    var pagina by rememberSaveable { mutableIntStateOf(0) }
    val paginas = Ayuda.guia(app().fuente?.nombre)
    val p = paginas[pagina]
    val ultima = pagina == paginas.lastIndex
    AlertDialog(
        onDismissRequest = terminar,
        title = { Text(p.titulo, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(p.texto, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.padding(top = 12.dp))
                Text(
                    "${pagina + 1} de ${paginas.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pagina > 0) TextButton(onClick = { pagina-- }) { Text("Anterior") }
                Button(onClick = { if (ultima) terminar() else pagina++ }) { Text(if (ultima) "Empezar" else "Siguiente") }
            }
        },
        dismissButton = { if (!ultima) TextButton(onClick = terminar) { Text("Saltar") } },
    )
}
