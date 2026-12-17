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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.data.Tipo
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.eurosConSigno
import es.retrocoleccion.data.fechaHora
import es.retrocoleccion.precios.Busqueda
import es.retrocoleccion.ui.nombrePrecio
import es.retrocoleccion.ui.Dato
import es.retrocoleccion.ui.Miniatura
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import es.retrocoleccion.ui.app
import es.retrocoleccion.ui.escanearCodigo
import es.retrocoleccion.ui.theme.ColoresDinero

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaColeccion(
    abrirJuego: (Long) -> Unit,
    anadir: (Tipo) -> Unit,
    editarJuego: (Long) -> Unit,
    anadirConCodigo: (String) -> Unit,
    ayuda: () -> Unit = {},
) {
    val repo = app().repo
    val juegos by repo.coleccion.collectAsState(initial = null)
    val valoraciones by repo.valoraciones.collectAsState(initial = emptyList())
    val valorador = app().valorador
    val ev by valorador.estado.collectAsState()
    var verHistorial by remember { mutableStateOf(false) }
    var aBorrar by remember { mutableStateOf<Juego?>(null) }
    var filtro by remember { mutableStateOf(Filtro()) }
    var buscando by rememberSaveable { mutableStateOf(false) }
    // v3: la colección se ve por tipo (juegos, consolas, periféricos)
    var tipo by rememberSaveable { mutableStateOf(Tipo.JUEGO) }
    var variosConCodigo by remember { mutableStateOf<List<Juego>>(emptyList()) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi colección") },
                actions = {
                    IconButton(onClick = {
                        escanearCodigo(ctx) { ean ->
                            scope.launch {
                                val mios = repo.juegosConCodigo(ean)
                                when (mios.size) {
                                    0 -> anadirConCodigo(ean)
                                    1 -> abrirJuego(mios[0].id)
                                    else -> variosConCodigo = mios
                                }
                            }
                        }
                    }) { Icon(Icons.Filled.QrCodeScanner, "Escanear código de barras") }
                    IconButton(onClick = { buscando = !buscando; if (!buscando) filtro = filtro.copy(texto = "") }) {
                        Icon(Icons.Filled.Search, "Buscar")
                    }
                    IconButton(onClick = { verHistorial = true }) { Icon(Icons.Filled.History, "Historial de valoraciones") }
                    IconButton(onClick = ayuda) { Icon(Icons.AutoMirrored.Filled.HelpOutline, "Ayuda") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { anadir(tipo) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Añadir ${tipo.etiqueta.lowercase()}") },
            )
        },
    ) { relleno ->
        val lista = juegos
        if (lista == null) {
            Column(Modifier.fillMaxSize().padding(relleno), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(Modifier.padding(32.dp))
            }
            return@Scaffold
        }
        val todosLosTipos = lista
        val delTipo = lista.filter { it.tipo == tipo }
        val visibles = filtro.aplicar(delTipo)

        LazyColumn(
            Modifier.fillMaxSize().padding(relleno),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Resumen(
                    juegos = todosLosTipos,
                    ultima = valoraciones.firstOrNull(),
                    valorando = ev.enCurso,
                    mensaje = ev.mensaje,
                    fraccion = ev.fraccion,
                    valorar = valorador::valorar,
                )
            }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Tipo.entries.forEachIndexed { i, t ->
                        val n = todosLosTipos.count { it.tipo == t }
                        SegmentedButton(
                            selected = tipo == t,
                            onClick = { if (tipo != t) { tipo = t; filtro = Filtro(texto = filtro.texto) } },
                            shape = SegmentedButtonDefaults.itemShape(i, Tipo.entries.size),
                            label = { Text(if (n > 0) "${t.plural} ($n)" else t.plural, maxLines = 1) },
                        )
                    }
                }
            }
            if (buscando) {
                item {
                    OutlinedTextField(
                        value = filtro.texto,
                        onValueChange = { filtro = filtro.copy(texto = it) },
                        label = { Text("Buscar en mi colección") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (delTipo.isNotEmpty()) {
                item { BarraFiltros(delTipo, filtro, conEstado = tipo == Tipo.JUEGO, conFicha = app().fuente != null) { filtro = it } }
                if (visibles.size != delTipo.size) item {
                    Text(
                        "Mostrando ${visibles.size} de ${delTipo.size} · valor ${euros(visibles.sumOf { it.valorColeccionCent })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (delTipo.isEmpty()) {
                item {
                    Text(
                        when (tipo) {
                            Tipo.JUEGO -> "Aún no tienes juegos. Pulsa «Añadir juego»" + (app().fuente?.let { ", busca su ficha en ${it.nombre}" } ?: "") + " y hazle sus fotos."
                            Tipo.CONSOLA -> "Aún no tienes consolas. Pulsa «Añadir consola», elige su plataforma y modelo y hazle sus fotos."
                            Tipo.PERIFERICO -> "Aún no tienes periféricos (mandos, lectores, cargadores…). Pulsa «Añadir periférico»."
                        },
                        Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val copias = lista.groupingBy { claveCopia(it) }.eachCount()
            items(visibles, key = { it.id }) { j -> FilaJuego(j, copias[claveCopia(j)] ?: 1, onLongClick = { aBorrar = j }) { abrirJuego(j.id) } }
        }
    }

    ev.resultado?.let { r ->
        AlertDialog(
            onDismissRequest = valorador::descartarAviso,
            confirmButton = { TextButton(onClick = valorador::descartarAviso) { Text("Vale") } },
            title = { Text("Valor de la colección") },
            text = {
                Column {
                    Text(euros(r.valoracion.totalCent), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Precios ${nombrePrecio()} a ${fechaHora(r.valoracion.fecha)}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Dato("Invertido", euros(r.valoracion.invertidoCent))
                    val g = r.valoracion.totalCent - r.valoracion.invertidoCent
                    Dato("Ganancia si vendieras todo", eurosConSigno(g), ColoresDinero.de(g))
                    Dato("Con precio ${nombrePrecio()}", "${r.valoracion.juegosConPrecio}")
                    if (r.sinPrecio.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Sin precio ${nombrePrecio()} (cuentan por su precio de compra):", fontWeight = FontWeight.Medium)
                        r.sinPrecio.take(10).forEach {
                            Text(
                                "• ${it.titulo} (${it.estado.etiqueta.lowercase()}): ${euros(it.precioCompraCent ?: 0)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (r.sinPrecio.size > 10) Text("… y ${r.sinPrecio.size - 10} más", style = MaterialTheme.typography.bodySmall)
                        Text(
                            (if (r.sinEnlazar > 0) "${r.sinEnlazar} no tienen ficha enlazada. " else "") +
                                "Si quieres su precio de mercado, abre el juego y enlaza su ficha (sugerencias o enlace) o revisa su estado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
    }

    ev.error?.let {
        AlertDialog(
            onDismissRequest = valorador::descartarAviso,
            confirmButton = { TextButton(onClick = valorador::descartarAviso) { Text("Vale") } },
            title = { Text("Error") },
            text = { Text(it) },
        )
    }

    if (variosConCodigo.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { variosConCodigo = emptyList() },
            confirmButton = { TextButton(onClick = { variosConCodigo = emptyList() }) { Text("Cerrar") } },
            title = { Text("Tienes ${variosConCodigo.size} copias con ese código") },
            text = {
                Column {
                    variosConCodigo.forEach { j ->
                        TextButton(onClick = { variosConCodigo = emptyList(); abrirJuego(j.id) }) {
                            Text("${j.titulo} · ${j.estado.etiqueta}" + if (j.vendido) " (vendido)" else "")
                        }
                    }
                }
            },
        )
    }

    aBorrar?.let { j -> DialogoAcciones(j, editar = { editarJuego(j.id) }) { aBorrar = null } }

    if (verHistorial) {
        AlertDialog(
            onDismissRequest = { verHistorial = false },
            confirmButton = { TextButton(onClick = { verHistorial = false }) { Text("Cerrar") } },
            title = { Text("Historial de valoraciones") },
            text = {
                if (valoraciones.isEmpty()) {
                    Text("Aún no has calculado el valor de la colección.")
                } else {
                    LazyColumn {
                        items(valoraciones) { v ->
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(fechaHora(v.fecha), style = MaterialTheme.typography.bodySmall)
                                Row {
                                    Text(euros(v.totalCent), fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(8.dp))
                                    Text("(${v.juegosConPrecio} juegos, invertido ${euros(v.invertidoCent)})",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun Resumen(
    juegos: List<Juego>,
    ultima: es.retrocoleccion.data.Valoracion?,
    valorando: Boolean,
    mensaje: String,
    fraccion: Float,
    valorar: () -> Unit,
) {
    val invertido = juegos.sumOf { it.precioCompraCent ?: 0 }
    val fuente = app().fuente
    // 3.3: el valor es siempre el de la colección de ahora (último valor de mercado guardado de cada copia o, si no
    // tiene, lo que pagaste). Antes se enseñaba el total del último cálculo y no cambiaba al añadir o importar.
    val valorAhora = juegos.sumOf { it.valorColeccionCent }
    val desactualizado = ultima != null && (ultima.totalCent != valorAhora || ultima.invertidoCent != invertido)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Valor de la colección", style = MaterialTheme.typography.labelLarge)
            if (juegos.isNotEmpty()) {
                Text(euros(valorAhora), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        ultima == null -> if (fuente != null) "Con los precios guardados. Pulsa «Calcular valor actual» para consultar ${fuente.nombre}."
                            else "Con el valor de mercado que has escrito en cada copia (o lo que pagaste)."
                        desactualizado -> "Con los últimos precios guardados (la colección ha cambiado desde el cálculo " +
                            "del ${fechaHora(ultima.fecha)}: pulsa «Calcular valor actual» para actualizarlos)."
                        else -> if (fuente != null) "Según ${fuente.nombre} el ${fechaHora(ultima.fecha)}" else "Calculado el ${fechaHora(ultima.fecha)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                Text("Sin calcular", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Dato("Juegos en la colección", "${juegos.count { it.tipo == Tipo.JUEGO }}")
            juegos.count { it.tipo == Tipo.CONSOLA }.takeIf { it > 0 }?.let { Dato("Consolas", "$it") }
            juegos.count { it.tipo == Tipo.PERIFERICO }.takeIf { it > 0 }?.let { Dato("Periféricos", "$it") }
            Dato("Invertido", euros(invertido))
            if (juegos.isNotEmpty()) {
                val g = valorAhora - invertido
                Dato("Ganancia si vendieras todo", eurosConSigno(g), ColoresDinero.de(g))
            }
            Spacer(Modifier.height(8.dp))
            if (valorando) {
                Text(mensaje, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(progress = { fraccion }, modifier = Modifier.fillMaxWidth())
            } else {
                Button(onClick = valorar, enabled = juegos.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.TrendingUp, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Calcular valor actual")
                }
            }
        }
    }
}

private fun claveCopia(j: Juego) = j.tipo.clave + "/" + j.plataforma + "/" + (j.slugRetroIndex ?: Busqueda.normalizar(j.titulo))

@Composable
private fun FilaJuego(j: Juego, copias: Int, onLongClick: () -> Unit = {}, onClick: () -> Unit) {
    val conFuente = app().fuente != null
    Card(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Miniatura(j.imagen)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(j.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    (if (!j.esJuego) listOf(Plataformas.nombre(j.plataforma), j.modelo, j.contenido.lowercase())
                        .filter { it.isNotBlank() }.joinToString(" · ") +
                        (if (copias > 1) " · $copias iguales" else "")
                    else "${Plataformas.nombre(j.plataforma)} · ${j.estado.etiqueta}" +
                        (if (copias > 1) " · $copias copias" else "") +
                        (if (j.rareza.isNotBlank()) " · Rareza ${j.rareza}" else "") +
                        (if (conFuente && j.slugRetroIndex == null) " · sin ficha" else "")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    Text("Compra ${euros(j.precioCompraCent)}", style = MaterialTheme.typography.bodySmall)
                    if (j.valorCent != null) {
                        Text("  ·  ${if (conFuente) nombrePrecio() else "Mercado"} ${if (j.valorEstimado) "≈" else ""}${euros(j.valorCent)}",
                            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
            }
            j.gananciaPotencialCent?.let { g ->
                Text(eurosConSigno(g), color = ColoresDinero.de(g), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
