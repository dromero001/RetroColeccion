package es.retrocoleccion.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import es.retrocoleccion.ui.Iconos
import es.retrocoleccion.Notificaciones
import es.retrocoleccion.PreciosNocturnos
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import es.retrocoleccion.data.fechaHora
import es.retrocoleccion.data.Plataformas
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import es.retrocoleccion.data.Copia
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import es.retrocoleccion.ui.app

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAjustes(importar: () -> Unit = {}, ayuda: () -> Unit = {}, verGuia: () -> Unit = {}) {
    val app = app()
    val fuente = app.fuente
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var icono by remember { mutableStateOf(Iconos.actual(ctx)) }
    var nocturno by remember { mutableStateOf(app.preferencias.nocturno) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var trabajandoCopia by remember { mutableStateOf<String?>(null) }
    var restaurarDe by remember { mutableStateOf<android.net.Uri?>(null) }
    fun hoy() = java.text.SimpleDateFormat("yyyy-MM-dd").format(java.util.Date())

    val crearCopia = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        trabajandoCopia = "Haciendo la copia…"
        scope.launch {
            aviso = runCatching { Copia.exportar(ctx, app.bd, uri) }
                .fold({ n -> app.preferencias.ultimaCopia = System.currentTimeMillis(); "Copia hecha ($n ficheros)." },
                    { "No se ha podido hacer la copia: ${it.message}" })
            trabajandoCopia = null
        }
    }
    val abrirCopia = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restaurarDe = uri }
    val crearCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            aviso = runCatching { Copia.exportarCsv(ctx, app.repo.todos.first(), uri) { j -> j.slugRetroIndex?.let { fuente?.urlFicha(j.plataforma, it) } } }
                .fold({ "Exportado a CSV. Ábrelo con Excel o Google Sheets." }, { "No se ha podido exportar: ${it.message}" })
        }
    }
    var iconoPendiente by remember { mutableStateOf<Iconos.Icono?>(null) }

    var catalogos by remember { mutableStateOf(fuente?.catalogosGuardados().orEmpty()) }

    Scaffold(topBar = { TopAppBar(title = { Text("Ajustes") }) }) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Ayuda", style = MaterialTheme.typography.titleMedium)
            Text(
                "Cómo se usa la app: primeros pasos y una explicación corta de cada función.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = ayuda, modifier = Modifier.fillMaxWidth()) { Text("Ver la ayuda") }
            OutlinedButton(onClick = verGuia, modifier = Modifier.fillMaxWidth()) { Text("Ver la guía de inicio") }

            HorizontalDivider()

            Text("Reconocimiento de juegos", style = MaterialTheme.typography.titleMedium)
            Text(
                "Al pulsar «Reconocer el juego por las fotos», la app lee el texto de tus fotos en el propio móvil " +
                    "(sin internet y sin enviar las fotos a ningún sitio) y " +
                    (fuente?.let { "te propone las fichas de ${it.nombre} que mejor encajan." } ?: "pone como título lo que parece el nombre.") +
                    " Funciona mejor si una foto muestra el título en letra normal (contraportada, lomo o cartucho).",
                style = MaterialTheme.typography.bodyMedium,
            )

            HorizontalDivider()

            if (fuente == null) {
                Text("Precios", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Esta versión no lee precios automáticamente. En cada juego, «Consultar precio en…» abre en el navegador " +
                        "su búsqueda en PriceCharting, eBay, Wallapop, Vinted y RetroIndex; después escribe su valor de " +
                        "mercado al editarlo. «Calcular valor actual» suma esos valores (o lo que pagaste).",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
            Text("Actualización automática", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Actualizar precios cada noche")
                    Text(
                        "Hacia las 4:00, con internet, consulta los precios de tu colección y tu lista de deseos, " +
                            "guarda el historial para las gráficas y te avisa si salta alguna alerta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = nocturno, onCheckedChange = { v ->
                    nocturno = v
                    app.preferencias.nocturno = v
                    if (v) PreciosNocturnos.programar(ctx, reprogramar = true) else PreciosNocturnos.cancelar(ctx)
                })
            }
            val ultima = app.preferencias.ultimaNocturna
            Text(
                if (ultima == 0L) "Aún no se ha hecho ninguna consulta automática."
                else "Última: ${fechaHora(ultima)}. ${app.preferencias.resultadoNocturna}",
                style = MaterialTheme.typography.bodySmall,
            )
            if (!Notificaciones.permitidas(ctx)) {
                Text(
                    "Las notificaciones están desactivadas: no te llegarán los avisos de precio. Actívalas en los ajustes de Android.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            HorizontalDivider()

            Text("Precios (${fuente.nombre})", style = MaterialTheme.typography.titleMedium)
            Text(fuente.descripcion, style = MaterialTheme.typography.bodyMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    if (catalogos.isEmpty()) {
                        Text("Listas guardadas: ninguna todavía")
                    } else {
                        Text("Listas de búsqueda guardadas:")
                        catalogos.forEach { (p, f) ->
                            Text("• ${Plataformas.nombre(p)} (${fechaHora(f)})", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            fuente.borrarCatalogos()
                            catalogos = fuente.catalogosGuardados()
                            aviso = "Listas borradas: se volverán a descargar al buscar."
                        }) { Text("Borrar listas (se descargan de nuevo al buscar)") }
                    }
                }
            }
            TextButton(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, fuente.web.toUri())) }) {
                Text("Abrir ${fuente.nombre}")
            }
            }

            HorizontalDivider()
            Text("Copia de seguridad", style = MaterialTheme.typography.titleMedium)
            Text(
                "Tus juegos y fotos solo están en este móvil. Haz copias de vez en cuando y guárdalas fuera " +
                    "(Google Drive, el ordenador…): si cambias de móvil o se borra la app, la restauras y lo recuperas todo.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (app.preferencias.ultimaCopia > 0) {
                Text("Última copia: ${fechaHora(app.preferencias.ultimaCopia)}", style = MaterialTheme.typography.bodySmall)
            }
            if (trabajandoCopia != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("  $trabajandoCopia", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Button(onClick = { crearCopia.launch("RetroColeccion_${hoy()}.zip") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Hacer copia de seguridad (ZIP)")
                }
                OutlinedButton(onClick = { abrirCopia.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    modifier = Modifier.fillMaxWidth()) { Text("Restaurar una copia") }
                OutlinedButton(onClick = { crearCsv.launch("RetroColeccion_${hoy()}.csv") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Exportar a Excel (CSV)")
                }
            }

            aviso?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }

            HorizontalDivider()
            Text("Importar compras", style = MaterialTheme.typography.titleMedium)
            Text(
                "Añade de golpe lo que has comprado en Vinted y Wallapop (juegos, consolas y periféricos) con el fichero " +
                    "que prepara el ordenador a partir de tus correos de compra. Antes de importar puedes revisar cada copia; " +
                    "lo ya importado no se repite.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = importar, modifier = Modifier.fillMaxWidth()) { Text("Importar compras") }

            HorizontalDivider()
            Text("Icono de la app", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Iconos.todos.forEach { i ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (i.alias != icono) iconoPendiente = i
                            }
                            .padding(4.dp),
                    ) {
                        Box(
                            Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(i.fondo)
                                .border(
                                    if (i.alias == icono) 3.dp else 0.dp,
                                    if (i.alias == icono) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(painterResource(i.dibujo), contentDescription = i.nombre, modifier = Modifier.size(84.dp))
                        }
                        Text(
                            i.nombre,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            fontWeight = if (i.alias == icono) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            HorizontalDivider()
            Text(
                "Tus juegos y fotos se guardan solo en este móvil. Si desinstalas la app se borran.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    iconoPendiente?.let { i ->
        AlertDialog(
            onDismissRequest = { iconoPendiente = null },
            title = { Text("Cambiar el icono a «${i.nombre}»") },
            text = {
                Text(
                    "Android cerrará la app para aplicar el icono nuevo; tus datos no se tocan. " +
                        "Después ábrela otra vez desde su nuevo icono (puede tardar unos segundos en aparecer)."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    iconoPendiente = null
                    icono = i.alias
                    Iconos.cambiar(ctx, i.alias)
                }) { Text("Cambiar") }
            },
            dismissButton = { TextButton(onClick = { iconoPendiente = null }) { Text("Cancelar") } },
        )
    }

    restaurarDe?.let { uri ->
        AlertDialog(
            onDismissRequest = { restaurarDe = null },
            title = { Text("¿Restaurar esta copia?") },
            text = { Text("Se sustituirán TODOS los juegos, fotos, deseos e historial actuales por los de la copia. Después la app se reiniciará.") },
            confirmButton = {
                TextButton(onClick = {
                    restaurarDe = null
                    trabajandoCopia = "Restaurando…"
                    scope.launch {
                        runCatching { Copia.restaurar(ctx, app.bd, uri) }
                            .onSuccess {
                                // Reinicia la app para abrir la base de datos restaurada.
                                ctx.startActivity(
                                    android.content.Intent(ctx, es.retrocoleccion.MainActivity::class.java)
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                )
                                Runtime.getRuntime().exit(0)
                            }
                            .onFailure { aviso = "No se ha podido restaurar: ${it.message}"; trabajandoCopia = null }
                    }
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { restaurarDe = null }) { Text("Cancelar") } },
        )
    }
}
