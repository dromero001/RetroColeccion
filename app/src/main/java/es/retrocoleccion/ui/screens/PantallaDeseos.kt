package es.retrocoleccion.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Deseo
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.data.centAEditable
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.fechaHora
import es.retrocoleccion.data.parsearEuros
import es.retrocoleccion.precios.FichaCompleta
import es.retrocoleccion.ui.ConsultarPrecio
import es.retrocoleccion.ui.Miniatura
import es.retrocoleccion.ui.app
import es.retrocoleccion.ui.theme.ColoresDinero
import kotlinx.coroutines.launch

/** Lista de deseos: juegos que buscas, con su precio de mercado (si hay fuente) y tu precio máximo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDeseos(abrir: (Long) -> Unit, anadir: () -> Unit) {
    val deseos by app().repo.deseos.collectAsState(initial = null)
    Scaffold(
        topBar = { TopAppBar(title = { Text("Lista de deseos") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = anadir, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Añadir deseo") })
        },
    ) { relleno ->
        val lista = deseos ?: return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(relleno),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (lista.isEmpty()) {
                item {
                    Text(
                        "Apunta aquí los juegos que buscas y el precio máximo que pagarías." +
                            (app().fuente?.let { " Si el precio de ${it.nombre} baja de ese máximo, te llegará un aviso por la noche." }
                                ?: " Con «Consultar precio en…» ves en un momento cuánto se pide por él."),
                        Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    val bajo = lista.count { d -> d.precioMaxCent != null && d.valorCent != null && d.valorCent <= d.precioMaxCent }
                    Text(
                        "${lista.size} juegos" + if (bajo > 0) " · $bajo por debajo de tu máximo" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(lista, key = { it.id }) { d -> FilaDeseo(d) { abrir(d.id) } }
        }
    }
}

@Composable
private fun FilaDeseo(d: Deseo, onClick: () -> Unit) {
    val barato = d.precioMaxCent != null && d.valorCent != null && d.valorCent <= d.precioMaxCent
    Card(Modifier.fillMaxWidth().combinedClickable(onClick = onClick)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Miniatura(d.caratula)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Plataformas.nombre(d.plataforma)} · ${d.estado.etiqueta}" + if (d.rareza.isNotBlank()) " · Rareza ${d.rareza}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (app().fuente != null) Text(
                    "${app().fuente?.nombre} ${d.valorCent?.let { (if (d.valorEstimado) "≈" else "") + euros(it) } ?: "—"}" +
                        "  ·  Máximo ${d.precioMaxCent?.let { euros(it) } ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (barato) {
                    Text("✓ Por debajo de tu máximo", style = MaterialTheme.typography.labelMedium, color = ColoresDinero.ganancia())
                }
            }
        }
    }
}

/** Añadir o editar un deseo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDeseo(id: Long, volver: () -> Unit, comprado: (Long) -> Unit) {
    val repo = app().repo
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<Deseo?>(null) }
    var cargado by rememberSaveable { mutableStateOf(id == 0L) }
    var plataforma by rememberSaveable { mutableStateOf("3ds") }
    var titulo by rememberSaveable { mutableStateOf("") }
    var slug by rememberSaveable { mutableStateOf<String?>(null) }
    var estado by rememberSaveable { mutableStateOf(Estado.COMPLETO) }
    var maximo by rememberSaveable { mutableStateOf("") }
    var notas by rememberSaveable { mutableStateOf("") }
    var caratula by rememberSaveable { mutableStateOf<String?>(null) }
    var rareza by rememberSaveable { mutableStateOf("") }
    var ficha by remember { mutableStateOf<FichaCompleta?>(null) }
    var descargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var buscar by remember { mutableStateOf(false) }
    var borrar by remember { mutableStateOf(false) }
    val fuente = app().fuente
    val plataformas = remember { fuente?.plataformasGuardadas() ?: Plataformas.conocidas }

    fun descargar(plat: String, s: String) {
        descargando = true
        error = null
        scope.launch {
            runCatching { repo.descargarFicha(plat, s) }
                .onSuccess { (f, c) ->
                    ficha = f; slug = f.slug; plataforma = plat; titulo = f.nombre; rareza = f.rareza
                    if (c != null) caratula = c
                }
                .onFailure { error = "No se ha podido descargar la ficha (${it.message ?: "sin conexión"})." }
            descargando = false
        }
    }

    LaunchedEffect(id) {
        if (id == 0L) return@LaunchedEffect
        val d = repo.obtenerDeseo(id) ?: return@LaunchedEffect
        original = d
        if (!cargado) {
            plataforma = d.plataforma; titulo = d.titulo; slug = d.slugRetroIndex; estado = d.estado
            maximo = centAEditable(d.precioMaxCent); notas = d.notas; caratula = d.caratula; rareza = d.rareza
            cargado = true
        }
        d.slugRetroIndex?.let { descargar(d.plataforma, it) }
    }

    val maxCent = parsearEuros(maximo)
    val valido = titulo.isNotBlank() && (maximo.isBlank() || maxCent != null)
    val precio = ficha?.precio(estado)

    fun guardar(despues: (Long) -> Unit = { volver() }) {
        scope.launch {
            val base = original ?: Deseo(titulo = titulo)
            val nuevoValor = precio?.cent ?: if (ficha == null && base.estado == estado) base.valorCent else null
            val d = base.copy(
                titulo = titulo.trim(), plataforma = plataforma, slugRetroIndex = slug, estado = estado,
                precioMaxCent = maxCent, notas = notas.trim(), caratula = caratula, rareza = rareza,
                valorCent = nuevoValor,
                valorEstimado = precio?.estimado ?: base.valorEstimado,
                valorFecha = if (ficha != null) System.currentTimeMillis() else base.valorFecha,
                avisadoCent = if (maxCent != base.precioMaxCent) null else base.avisadoCent,
            )
            despues(repo.guardarDeseo(d))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (id == 0L) "Añadir deseo" else "Deseo") },
                navigationIcon = { IconButton(onClick = volver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                actions = {
                    if (id != 0L) IconButton(onClick = { borrar = true }) { Icon(Icons.Filled.Delete, "Borrar") }
                    TextButton(onClick = { guardar() }, enabled = valido) { Text("Guardar") }
                },
            )
        },
    ) { relleno ->
        if (!cargado) {
            CircularProgressIndicator(Modifier.padding(relleno).padding(32.dp))
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(relleno).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SelectorPlataforma(plataforma, plataformas) { if (it != plataforma) { plataforma = it; slug = null; ficha = null } }
            OutlinedTextField(
                value = titulo, onValueChange = { titulo = it }, label = { Text("Título") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            if (fuente != null) Button(onClick = { buscar = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Search, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (slug == null) "Buscar en ${fuente.nombre}" else "Cambiar ficha de ${fuente.nombre}")
            }
            if (slug != null) {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp)) {
                        Miniatura(caratula, tam = 72.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(ficha?.nombre ?: titulo, fontWeight = FontWeight.Medium)
                            if (rareza.isNotBlank()) Text("Rareza: $rareza", style = MaterialTheme.typography.bodySmall)
                            if (descargando) Text("Consultando…", style = MaterialTheme.typography.bodySmall)
                            ficha?.let { f ->
                                Text(
                                    Estado.entries.joinToString("\n") { e ->
                                        "${e.etiqueta}: " + (f.precio(e)?.let { (if (it.estimado) "≈" else "") + euros(it.cent) } ?: "sin dato")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            Text("¿En qué estado lo buscas?", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Estado.entries.forEachIndexed { i, e ->
                    SegmentedButton(
                        selected = estado == e, onClick = { estado = e },
                        shape = SegmentedButtonDefaults.itemShape(i, Estado.entries.size),
                    ) { Text(e.etiqueta, maxLines = 1) }
                }
            }
            OutlinedTextField(
                value = maximo, onValueChange = { maximo = it }, label = { Text("Lo máximo que pagarías (€)") },
                singleLine = true, isError = maximo.isNotBlank() && maxCent == null,
                supportingText = { if (fuente != null) Text("Si el precio ${fuente.nombre} baja a esta cantidad o menos, te avisa por la noche.") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
            )
            val p = precio?.cent ?: original?.valorCent
            if (p != null && maxCent != null) {
                val dif = maxCent - p
                Text(
                    if (dif >= 0) "${fuente?.nombre} (${euros(p)}) está por debajo de tu máximo." else "${fuente?.nombre} (${euros(p)}) está ${euros(-dif)} por encima de tu máximo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (dif >= 0) ColoresDinero.ganancia() else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            original?.valorFecha?.let {
                Text("Precio consultado el ${fechaHora(it)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ConsultarPrecio(titulo, plataforma, estado, slug = slug)
            OutlinedTextField(
                value = notas, onValueChange = { notas = it }, label = { Text("Notas (opcional)") },
                modifier = Modifier.fillMaxWidth(),
            )
            slug?.let { TarjetaHistorial(plataforma, it) }
            if (id != 0L) {
                OutlinedButton(
                    onClick = { guardar { comprado(it) } },
                    enabled = valido,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.ShoppingCart, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text("¡Lo he comprado! Pasarlo a la colección")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (buscar) {
        DialogoBuscarFicha(
            plataforma = plataforma, tituloInicial = titulo, estado = estado, sugerenciasFotos = null,
            cerrar = { buscar = false },
            elegir = { plat, s -> buscar = false; descargar(plat, s) },
        )
    }
    if (borrar) {
        AlertDialog(
            onDismissRequest = { borrar = false },
            title = { Text("¿Quitar «$titulo» de la lista de deseos?") },
            confirmButton = {
                TextButton(
                    onClick = { borrar = false; original?.let { d -> scope.launch { repo.borrarDeseo(d); volver() } } },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Quitar") }
            },
            dismissButton = { TextButton(onClick = { borrar = false }) { Text("Cancelar") } },
        )
    }
}
