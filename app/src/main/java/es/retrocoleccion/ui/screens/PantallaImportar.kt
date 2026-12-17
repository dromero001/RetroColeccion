package es.retrocoleccion.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.CompraImportable
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Importacion
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.data.Tipo
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.fecha
import es.retrocoleccion.ui.Miniatura
import es.retrocoleccion.ui.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Importar compras (v3): el fichero «compras_retrocoleccion.zip» que prepara el ordenador con las compras de Vinted y
 * Wallapop. Se revisa la lista (cada línea es una copia), se corrige lo que haga falta (tipo, plataforma, estado,
 * ficha, si hay fuente de precios) y se importan las marcadas. Lo ya importado no vuelve a salir; lo que quizá ya diste de alta a
 * mano sale como «posible duplicado» y sin marcar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaImportar(volver: () -> Unit) {
    val app = app()
    val repo = app.repo
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val compras = remember { mutableStateListOf<CompraImportable>() }
    val marcadas = remember { mutableStateMapOf<String, Boolean>() }
    val duplicados = remember { mutableStateMapOf<String, Juego>() }
    var carpeta by remember { mutableStateOf<File?>(null) }
    var yaImportadas by remember { mutableStateOf(0) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var progreso by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var hechas by remember { mutableStateOf<Int?>(null) }
    var editando by remember { mutableStateOf<CompraImportable?>(null) }

    fun cargar(uri: Uri) {
        cargando = true
        error = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val tmp = File(ctx.cacheDir, "importar").apply { deleteRecursively(); mkdirs() }
                    ctx.contentResolver.openInputStream(uri)!!.use { entrada ->
                        ZipInputStream(entrada.buffered()).use { zip ->
                            var e = zip.nextEntry
                            while (e != null) {
                                val f = File(tmp, e.name)
                                require(f.canonicalPath.startsWith(tmp.canonicalPath + File.separator)) { "Fichero no válido" }
                                if (e.isDirectory) f.mkdirs() else { f.parentFile?.mkdirs(); f.outputStream().use { zip.copyTo(it) } }
                                e = zip.nextEntry
                            }
                        }
                    }
                    val json = File(tmp, "compras.json")
                    require(json.exists()) { "Este fichero no es un fichero de compras para importar" }
                    val todas = Importacion.leer(json.readText())
                    val pendientes = Importacion.pendientes(todas, repo.origenesImportados())
                    Triple(tmp, todas.size - pendientes.size, pendientes to Importacion.posiblesDuplicados(pendientes, repo.todosAhora()))
                }
            }.onSuccess { (tmp, ya, datos) ->
                val (pendientes, dup) = datos
                carpeta = tmp
                yaImportadas = ya
                compras.clear(); compras.addAll(pendientes)
                duplicados.clear(); duplicados.putAll(dup)
                marcadas.clear(); pendientes.forEach { marcadas[it.origen] = it.origen !in dup }
            }.onFailure { error = "No se ha podido leer el fichero: ${it.message}" }
            cargando = false
        }
    }

    val elegirFichero = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { cargar(it) } }

    fun importar() {
        val elegidas = compras.filter { marcadas[it.origen] == true }
        val dir = carpeta ?: return
        scope.launch {
            progreso = "Empezando…" to 0f
            val n = runCatching { repo.importar(elegidas, dir) { m, f -> progreso = m to f } }
                .onFailure { error = "No se ha podido importar: ${it.message}" }.getOrNull()
            progreso = null
            if (n != null) {
                hechas = n
                // 3.3: con lo importado, se recalcula el valor de la colección (como «Calcular valor actual»).
                if (n > 0) app.valorador.valorar()
                val importadas = elegidas.map { it.origen }.toSet()
                compras.removeAll { it.origen in importadas }
            }
        }
    }

    BackHandler(enabled = progreso != null) { /* no se sale a mitad de la importación */ }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importar compras") },
                navigationIcon = {
                    IconButton(onClick = volver, enabled = progreso == null) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                },
            )
        },
        bottomBar = {
            val n = compras.count { marcadas[it.origen] == true }
            if (compras.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    progreso?.let { (m, f) ->
                        Text(m, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LinearProgressIndicator(progress = { f }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                    }
                    Button(onClick = ::importar, enabled = n > 0 && progreso == null, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Importar $n ${if (n == 1) "copia" else "copias"}")
                    }
                }
            }
        },
    ) { relleno ->
        LazyColumn(
            Modifier.fillMaxSize().padding(relleno),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "Elige el fichero «compras_retrocoleccion.zip» que prepara el ordenador con tus compras de Vinted y " +
                        "Wallapop. Cada línea es una copia (los lotes vienen partidos en sus juegos) con el precio que pagaste " +
                        "de verdad (artículo + envío + protección). Toca una línea para corregirla antes de importar.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { elegirFichero.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    enabled = !cargando && progreso == null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (carpeta == null) "Elegir el fichero" else "Elegir otro fichero") }
                if (cargando) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp))
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                hechas?.let {
                    Text(
                        "Importadas $it ${if (it == 1) "copia" else "copias"}. Las fotos son las del anuncio: cámbialas por las tuyas " +
                            "cuando puedas.",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (carpeta != null) {
                    val nRevisar = compras.count { it.revisar || it.slug == null && it.tipo == Tipo.JUEGO }
                    Text(
                        buildString {
                            append("${compras.size} compras por importar")
                            if (yaImportadas > 0) append(" ($yaImportadas ya importadas antes)")
                            if (duplicados.isNotEmpty()) append(" · ${duplicados.size} posibles duplicados sin marcar")
                            if (nRevisar > 0) append(" · $nRevisar para revisar")
                            append(".")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (compras.isNotEmpty()) Row {
                        TextButton(onClick = { compras.forEach { marcadas[it.origen] = true } }) { Text("Marcar todas") }
                        TextButton(onClick = { compras.forEach { marcadas[it.origen] = false } }) { Text("Ninguna") }
                    }
                }
            }
            items(compras, key = { it.origen }) { c ->
                FilaCompra(
                    c = c,
                    carpeta = carpeta,
                    marcada = marcadas[c.origen] == true,
                    duplicado = duplicados[c.origen],
                    marcar = { marcadas[c.origen] = it },
                    abrir = { editando = c },
                )
            }
        }
    }

    editando?.let { c ->
        DialogoCompra(
            c = c,
            cerrar = { editando = null },
            guardar = { nueva ->
                val i = compras.indexOfFirst { it.origen == c.origen }
                if (i >= 0) compras[i] = nueva
                editando = null
            },
        )
    }
}

@Composable
private fun FilaCompra(
    c: CompraImportable,
    carpeta: File?,
    marcada: Boolean,
    duplicado: Juego?,
    marcar: (Boolean) -> Unit,
    abrir: () -> Unit,
) {
    val avisar = duplicado != null || c.revisar || (app().fuente != null && c.tipo == Tipo.JUEGO && c.slug == null)
    Card(
        Modifier.fillMaxWidth().clickable(onClick = abrir),
        colors = if (avisar) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
        else CardDefaults.cardColors(),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = marcada, onCheckedChange = marcar)
            Miniatura(c.fotos.firstOrNull()?.let { carpeta?.let { d -> File(d, it).absolutePath } }, tam = 56.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(c.titulo, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (c.tituloAnuncio.isNotBlank() && c.tituloAnuncio != c.titulo) {
                    Text("Anuncio: «${c.tituloAnuncio}»", style = MaterialTheme.typography.bodySmall, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    listOf(
                        c.tipo.etiqueta, Plataformas.nombre(c.plataforma),
                        if (c.tipo == Tipo.JUEGO) c.estado.etiqueta else if (c.estado == Estado.SUELTO) "sin caja" else "con caja",
                        euros(c.precioCent), fecha(c.fecha), c.sitio,
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (duplicado != null) {
                    Text(
                        "Posible duplicado: ya tienes «${duplicado.titulo}»" +
                            (duplicado.precioCompraCent?.let { " comprado por ${euros(it)}" } ?: "") +
                            (duplicado.fechaCompra?.let { " el ${fecha(it)}" } ?: "") + ".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (app().fuente != null && c.tipo == Tipo.JUEGO && c.slug == null) {
                    Text("Sin ficha de ${app().fuente?.nombre}: tócalo para buscarla.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error)
                } else if (c.revisar) {
                    Text("Revísalo: no está claro qué es.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/** Corregir una compra antes de importarla: tipo, plataforma, estado, nombre y ficha (si hay fuente de precios). */
@Composable
private fun DialogoCompra(c: CompraImportable, cerrar: () -> Unit, guardar: (CompraImportable) -> Unit) {
    var tipo by remember { mutableStateOf(c.tipo) }
    var plataforma by remember { mutableStateOf(c.plataforma) }
    var estado by remember { mutableStateOf(c.estado) }
    var titulo by remember { mutableStateOf(c.titulo) }
    var slug by remember { mutableStateOf(c.slug) }
    var buscar by remember { mutableStateOf(false) }
    val fuente = app().fuente
    val plataformas = remember { fuente?.plataformasGuardadas() ?: es.retrocoleccion.data.Plataformas.conocidas }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Revisar la compra") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.tituloAnuncio.isNotBlank()) Text("Anuncio: «${c.tituloAnuncio}»", style = MaterialTheme.typography.bodySmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Tipo.entries.forEachIndexed { i, t ->
                        SegmentedButton(
                            selected = tipo == t,
                            onClick = { tipo = t; if (t != Tipo.JUEGO) slug = null },
                            shape = SegmentedButtonDefaults.itemShape(i, Tipo.entries.size),
                            label = { Text(t.etiqueta, maxLines = 1) },
                        )
                    }
                }
                SelectorPlataforma(plataforma, plataformas, etiqueta = if (tipo == Tipo.PERIFERICO) "Para" else "Plataforma") {
                    if (it != plataforma) { plataforma = it; slug = null }
                }
                OutlinedTextField(
                    value = titulo, onValueChange = { titulo = it }, singleLine = true,
                    label = { Text(if (tipo == Tipo.JUEGO) "Título" else "Nombre") }, modifier = Modifier.fillMaxWidth(),
                )
                if (tipo == Tipo.JUEGO) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        Estado.entries.forEachIndexed { i, e ->
                            SegmentedButton(
                                selected = estado == e,
                                onClick = { estado = e },
                                shape = SegmentedButtonDefaults.itemShape(i, Estado.entries.size),
                                label = { Text(e.etiqueta, maxLines = 1) },
                            )
                        }
                    }
                    if (fuente != null) Text(
                        if (slug == null) "Sin ficha de ${fuente.nombre}." else "Ficha: ${fuente.urlFicha(plataforma, slug!!)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (fuente != null) Row {
                        TextButton(onClick = { buscar = true }) { Text(if (slug == null) "Buscar ficha" else "Cambiar ficha") }
                        if (slug != null) TextButton(onClick = { slug = null }) { Text("Quitar ficha") }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = estado != Estado.SUELTO, onCheckedChange = { estado = if (it) Estado.COMPLETO else Estado.SUELTO })
                        Text("Con su caja")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    guardar(c.copy(tipo = tipo, plataforma = plataforma, estado = estado, titulo = titulo.trim(),
                        slug = if (tipo == Tipo.JUEGO) slug else null, revisar = false))
                },
                enabled = titulo.isNotBlank(),
            ) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
    )

    if (buscar) {
        DialogoBuscarFicha(
            plataforma = plataforma,
            tituloInicial = titulo.ifBlank { c.tituloAnuncio },
            estado = estado,
            sugerenciasFotos = null,
            cerrar = { buscar = false },
            elegir = { plat, s -> buscar = false; plataforma = plat; slug = s },
        )
    }
}
