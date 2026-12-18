package es.retrocoleccion.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import es.retrocoleccion.ai.LineaLeida
import es.retrocoleccion.ai.ReconocedorLocal
import es.retrocoleccion.data.ResultadoCodigo
import es.retrocoleccion.data.Upcitemdb
import es.retrocoleccion.data.normalizarEan
import es.retrocoleccion.ai.Sugerencia
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Tipo
import es.retrocoleccion.data.REGIONES
import es.retrocoleccion.data.VERSIONES_DE_CAJA
import es.retrocoleccion.data.conCodigo
import es.retrocoleccion.data.regionDe
import es.retrocoleccion.ui.TrianguloRegion
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.data.centAEditable
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.eurosConSigno
import es.retrocoleccion.data.fecha
import es.retrocoleccion.data.parsearEuros
import es.retrocoleccion.precios.Busqueda
import es.retrocoleccion.precios.Catalogo
import es.retrocoleccion.precios.Ficha
import es.retrocoleccion.precios.FichaCompleta
import es.retrocoleccion.precios.Precio
import es.retrocoleccion.ui.ConsultarPrecio
import es.retrocoleccion.ui.nombrePrecio
import es.retrocoleccion.ui.CampoCodigo
import es.retrocoleccion.ui.Miniatura
import es.retrocoleccion.ui.rememberRecorteAutomatico
import es.retrocoleccion.ui.app
import kotlinx.coroutines.launch
import java.io.File

/** Fotos recomendadas por copia (3.4: ya no es obligatorio; si hay menos, solo se avisa). */
private const val MIN_FOTOS = 3

private val guardarLista = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)

/**
 * Añadir o editar un juego. `id = 0` es un juego nuevo; con `copiaDe` se crea otra copia de ese juego
 * (misma ficha, pero fotos, estado y precios propios).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaEditar(
    id: Long,
    copiaDe: Long,
    codigoInicial: String = "",
    deseo: Long = 0L,
    tipoInicial: Tipo = Tipo.JUEGO,
    volver: () -> Unit,
    guardado: (id: Long, eraNuevo: Boolean) -> Unit,
) {
    val app = app()
    val repo = app.repo
    // Fuente automática de precios (null en la versión pública: el valor de mercado se escribe a mano).
    val fuente = app.fuente
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var original by remember { mutableStateOf<Juego?>(null) }
    var cargado by rememberSaveable { mutableStateOf(id == 0L && copiaDe == 0L) }

    val fotos = rememberSaveable(saver = guardarLista) { mutableStateListOf<String>() }
    val fotosNuevas = rememberSaveable(saver = guardarLista) { mutableStateListOf<String>() }
    var plataforma by rememberSaveable { mutableStateOf("3ds") }
    var slug by rememberSaveable { mutableStateOf<String?>(null) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var genero by rememberSaveable { mutableStateOf("") }
    var lanzamiento by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var rareza by rememberSaveable { mutableStateOf("") }
    var caratula by rememberSaveable { mutableStateOf<String?>(null) }
    var estado by rememberSaveable { mutableStateOf(Estado.COMPLETO) }
    var precioCompra by rememberSaveable { mutableStateOf("") }
    var fechaCompra by rememberSaveable { mutableStateOf<Long?>(null) }
    var precioVenta by rememberSaveable { mutableStateOf("") }
    var fechaVenta by rememberSaveable { mutableStateOf<Long?>(null) }
    var notas by rememberSaveable { mutableStateOf("") }
    var region by rememberSaveable { mutableStateOf(REGIONES.first()) }
    var edicion by rememberSaveable { mutableStateOf("") }
    var tieneCaja by rememberSaveable { mutableStateOf(true) }
    var tieneManual by rememberSaveable { mutableStateOf(true) }
    var tieneCartucho by rememberSaveable { mutableStateOf(true) }
    var extras by rememberSaveable { mutableStateOf("") }
    var etiquetas by rememberSaveable { mutableStateOf("") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var aLaVenta by rememberSaveable { mutableStateOf(false) }
    var precioAnuncio by rememberSaveable { mutableStateOf("") }
    var gastosVenta by rememberSaveable { mutableStateOf("") }
    var alertaPrecio by rememberSaveable { mutableStateOf("") }
    // Sin fuente de precios: valor de mercado escrito a mano (con ayuda de «Consultar precio en…»).
    var valorManual by rememberSaveable { mutableStateOf("") }
    // v3: consolas y periféricos
    var tipo by rememberSaveable { mutableStateOf(tipoInicial) }
    var modelo by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf("") }
    var numeroSerie by rememberSaveable { mutableStateOf("") }
    val todosLosJuegos by repo.todos.collectAsState(initial = emptyList())
    val etiquetasUsadas = remember(todosLosJuegos) { todosLosJuegos.flatMap { it.listaEtiquetas }.distinct().sorted() }
    // Precio de la fuente guardado (no editable); se sustituye por el de la ficha si se descarga.
    var valorGuardado by remember { mutableStateOf<Precio?>(null) }
    var valorGuardadoEstado by remember { mutableStateOf<Estado?>(null) }

    var plataformas by remember { mutableStateOf(fuente?.plataformasGuardadas() ?: Plataformas.conocidas) }
    var ficha by remember { mutableStateOf<FichaCompleta?>(null) }
    var descargandoFicha by remember { mutableStateOf(false) }
    var errorFicha by remember { mutableStateOf<String?>(null) }
    var buscar by remember { mutableStateOf(false) }
    var sugerenciasFotos by remember { mutableStateOf<List<Sugerencia>?>(null) }
    var reconociendo by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<Pair<String, String>?>(null) }
    var elegirFechaCompra by remember { mutableStateOf(false) }
    var elegirFechaVenta by remember { mutableStateOf(false) }
    var confirmarSalir by remember { mutableStateOf(false) }
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    // Foto que se está girando/recortando y fichero donde se guardará el resultado.
    var editandoFoto by rememberSaveable { mutableStateOf<String?>(null) }
    var destinoEdicion by rememberSaveable { mutableStateOf<String?>(null) }

    fun aplicarFicha(f: FichaCompleta, rutaCaratula: String?, rellenarTodo: Boolean) {
        ficha = f
        slug = f.slug
        plataforma = f.plataforma
        if (rellenarTodo || titulo.isBlank()) titulo = f.nombre
        if (rellenarTodo || genero.isBlank()) genero = f.genero
        if (rellenarTodo || lanzamiento.isBlank()) lanzamiento = f.lanzamiento
        if (rellenarTodo || descripcion.isBlank()) descripcion = f.descripcion
        rareza = f.rareza
        if (rutaCaratula != null) caratula = rutaCaratula
    }

    fun descargarFicha(plat: String, s: String, rellenarTodo: Boolean) {
        if (fuente == null) return
        descargandoFicha = true
        errorFicha = null
        scope.launch {
            runCatching { repo.descargarFicha(plat, s) }
                .onSuccess { (f, c) -> aplicarFicha(f, c, rellenarTodo) }
                .onFailure { errorFicha = "No se ha podido descargar la ficha de ${fuente.nombre} (${it.message ?: "sin conexión"})." }
            descargandoFicha = false
        }
    }

    LaunchedEffect(Unit) { fuente?.let { plataformas = it.actualizarPlataformas() } }

    LaunchedEffect(id, copiaDe) {
        val origen = when {
            id != 0L -> repo.obtener(id)
            copiaDe != 0L -> repo.obtener(copiaDe)
            else -> null
        }
        if (id != 0L) original = origen
        if (!cargado && origen != null) {
            plataforma = origen.plataforma
            slug = origen.slugRetroIndex
            titulo = origen.titulo
            genero = origen.genero
            lanzamiento = origen.lanzamiento
            descripcion = origen.descripcion
            rareza = origen.rareza
            caratula = origen.caratula
            estado = origen.estado
            region = origen.region
            edicion = origen.edicion
            tieneCaja = origen.tieneCaja
            tieneManual = origen.tieneManual
            tieneCartucho = origen.tieneCartucho
            extras = origen.extras
            etiquetas = origen.etiquetas
            codigo = origen.codigoBarras.orEmpty()
            tipo = origen.tipo
            modelo = origen.modelo
            color = origen.color
            if (id != 0L) {
                numeroSerie = origen.numeroSerie
                aLaVenta = origen.aLaVenta
                precioAnuncio = centAEditable(origen.precioAnuncioCent)
                gastosVenta = centAEditable(origen.gastosVentaCent)
                alertaPrecio = centAEditable(origen.alertaPrecioCent)
                if (fuente == null) valorManual = centAEditable(origen.valorCent)
                fotos.addAll(origen.fotos)
                precioCompra = centAEditable(origen.precioCompraCent)
                fechaCompra = origen.fechaCompra
                precioVenta = centAEditable(origen.precioVentaCent)
                fechaVenta = origen.fechaVenta
                notas = origen.notas
            }
            cargado = true
        }
        origen?.let {
            valorGuardado = it.valorCent?.let { c -> Precio(c, it.valorEstimado) }
            valorGuardadoEstado = it.estado
        }
        // Precios de hoy: se lee la ficha al abrir (bajo demanda).
        val s = slug
        if (s != null && ficha == null) descargarFicha(plataforma, s, rellenarTodo = false)
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val ruta = fotoPendiente
        fotoPendiente = null
        if (ruta != null) {
            if (ok && File(ruta).length() > 0) {
                fotos += ruta; fotosNuevas += ruta
            } else File(ruta).delete()
        }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris: List<Uri> ->
        uris.forEach { uri ->
            val destino = repo.nuevaFoto()
            runCatching {
                ctx.contentResolver.openInputStream(uri)!!.use { i -> destino.outputStream().use { i.copyTo(it) } }
            }.onSuccess { fotos += destino.absolutePath; fotosNuevas += destino.absolutePath }
        }
    }

    var reconocerTrasEscanear by rememberSaveable { mutableStateOf(false) }
    // Escáner con recorte automático de la caja o el cartucho
    val recorteAutomatico = rememberRecorteAutomatico { uris ->
        uris.forEach { uri ->
            val destino = repo.nuevaFoto()
            runCatching {
                ctx.contentResolver.openInputStream(uri)!!.use { i -> destino.outputStream().use { i.copyTo(it) } }
            }.onSuccess { fotos += destino.absolutePath; fotosNuevas += destino.absolutePath }
        }
        // Tras escanear, se busca automáticamente el código de barras en las fotos (el texto, solo a mano).
        if ((slug == null || codigo.isEmpty()) && uris.isNotEmpty()) reconocerTrasEscanear = true
    }

    val editor = rememberLauncherForActivityResult(CropImageContract()) { resultado ->
        val original = editandoFoto
        val destino = destinoEdicion
        editandoFoto = null
        destinoEdicion = null
        if (original == null || destino == null) return@rememberLauncherForActivityResult
        val i = fotos.indexOf(original)
        if (resultado.isSuccessful && File(destino).length() > 0 && i >= 0) {
            fotos[i] = destino
            fotosNuevas += destino
            // Si la original aún no estaba guardada, se borra ya; si lo estaba, al guardar el juego.
            if (original in fotosNuevas) { fotosNuevas.remove(original); File(original).delete() }
        } else {
            File(destino).delete()
        }
    }

    fun editarFoto(ruta: String) {
        val destino = repo.nuevaFoto()
        editandoFoto = ruta
        destinoEdicion = destino.absolutePath
        editor.launch(
            CropImageContractOptions(
                Uri.fromFile(File(ruta)),
                CropImageOptions(
                    guidelines = CropImageView.Guidelines.ON_TOUCH,
                    allowRotation = true,
                    allowCounterRotation = true,
                    allowFlipping = true,
                    autoZoomEnabled = true,
                    outputCompressFormat = Bitmap.CompressFormat.JPEG,
                    outputCompressQuality = 90,
                    customOutputUri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fotos", destino),
                    activityTitle = "Girar y recortar",
                    cropMenuCropButtonTitle = "Hecho",
                ),
            )
        )
    }

    fun hacerFoto() {
        val f = repo.nuevaFoto()
        fotoPendiente = f.absolutePath
        camara.launch(FileProvider.getUriForFile(ctx, "${ctx.packageName}.fotos", f))
    }

    fun salir() {
        scope.launch { repo.borrarFotos(fotosNuevas.toList()) }
        volver()
    }

    val hayCambios = fotosNuevas.isNotEmpty() ||
        (original == null && (titulo.isNotBlank() || precioCompra.isNotBlank())) ||
        (original != null && (titulo != original!!.titulo || fotos.toList() != original!!.fotos ||
            precioCompra != centAEditable(original!!.precioCompraCent) || estado != original!!.estado))
    BackHandler { if (hayCambios) confirmarSalir = true else salir() }

    /** Lee el texto de las fotos en el móvil y propone las fichas del catálogo que mejor encajan. */
    /**
     * Reconoce el juego. Con [soloCodigo] (automático tras escanear) solo usa el código de barras de las
     * fotos; el texto de las fotos solo se lee al pulsar «Reconocer el juego por las fotos».
     */
    fun reconocer(soloCodigo: Boolean = false) {
        reconociendo = true
        scope.launch {
            try {
                // 1) Código de barras en las fotos: si ya lo conocemos, es la identificación más fiable.
                val ean = app.reconocedor.leerCodigos(fotos.toList()).firstOrNull()
                var notaCodigo = ""
                if (ean != null) {
                    if (codigo.isEmpty()) codigo = ean
                    val copias = repo.juegosConCodigo(ean).filter { it.id != id }
                    val textoCopias = if (copias.isEmpty()) "" else
                        "\n\nYa tienes ${copias.size} ${if (copias.size == 1) "copia" else "copias"} con este código" +
                            copias.count { it.vendido }.let { v -> if (v > 0) " ($v vendida${if (v > 1) "s" else ""})." else "." }
                    val conocido = repo.buscarCodigo(ean)
                    if (conocido != null && slug == null) {
                        descargarFicha(conocido.plataforma, conocido.slug, rellenarTodo = true)
                        aviso = "Código de barras reconocido" to "He leído el código $ean en las fotos: es «${conocido.titulo}». " +
                            "Se ha cargado su ficha de ${fuente?.nombre}.$textoCopias"
                        return@launch
                    }
                    notaCodigo = "\n\nHe leído el código de barras $ean; al guardar, la app lo recordará para la próxima vez.$textoCopias"
                }
                // Automático: sin código en las fotos, o el juego ya tiene ficha, no se hace nada más.
                if (soloCodigo && (ean == null || slug != null)) return@launch

                // 2) Código desconocido: su nombre en la base de datos pública de códigos (si hay internet).
                val nombresCodigo = if (ean != null) {
                    when (val r = Upcitemdb.buscar(ean)) {
                        is ResultadoCodigo.Encontrado -> r.nombres.take(2).also {
                            notaCodigo += "\n\nSegún la base de datos de códigos es «${it.first()}»."
                        }
                        ResultadoCodigo.Limite -> emptyList<String>().also {
                            notaCodigo += "\n\n(Hoy ya no quedan consultas gratuitas a la base de datos de códigos.)"
                        }
                        else -> emptyList()
                    }
                } else emptyList()

                // 3) Texto de las fotos (solo si lo pides) y el nombre del código, comparados con los títulos del catálogo.
                val lineas = (if (soloCodigo) emptyList() else app.reconocedor.leerFotos(fotos.toList())) +
                    nombresCodigo.map { LineaLeida(it, 1.0) }
                if (soloCodigo && lineas.isEmpty()) {
                    aviso = "Código de barras" to ("Código $ean nuevo y no aparece en la base de datos de códigos (o no hay internet)." +
                        notaCodigo + "\n\nBusca su ficha a mano o pulsa «Reconocer el juego por las fotos».").trim()
                    return@launch
                }
                if (lineas.isEmpty()) {
                    aviso = "No se ha leído texto" to "No he podido leer texto en las fotos. Prueba con una foto más " +
                        "cercana y con luz de la contraportada, el lomo o el cartucho, o busca el título a mano." + notaCodigo
                    return@launch
                }
                if (fuente == null) {
                    // Sin fuente de precios no hay catálogo con el que comparar: se propone el título leído.
                    val leido = ReconocedorLocal.tituloProbable(lineas)
                    if (leido != null && titulo.isBlank()) titulo = leido
                    aviso = "Título leído" to (if (leido != null) "Parece «$leido». Lo he puesto como título si estaba vacío; revísalo."
                        else "No he podido leer un título claro en las fotos. Escríbelo a mano.") + notaCodigo
                    return@launch
                }
                val cat = runCatching { fuente.catalogo(plataforma) }.getOrNull()
                if (cat == null) {
                    ReconocedorLocal.tituloProbable(lineas)?.let { if (titulo.isBlank()) titulo = it }
                    aviso = "Sin conexión" to "He leído el texto de las fotos, pero sin internet no puedo descargar la lista " +
                        "de juegos de ${fuente.nombre} para compararlo. He puesto como título lo que parece el nombre; revísalo."
                    return@launch
                }
                val s = ReconocedorLocal.sugerir(lineas, cat)
                if (s.isEmpty()) {
                    ReconocedorLocal.tituloProbable(lineas)?.let { if (titulo.isBlank()) titulo = it }
                    aviso = "Sin coincidencias" to (if (soloCodigo) "El nombre del código de barras" else "He leído texto en las fotos pero") +
                        " no encaja con ningún juego de " +
                        "${Plataformas.nombre(plataforma)} en ${fuente.nombre}. ¿Es la plataforma correcta? También puedes buscar a mano o pegar el enlace." +
                        notaCodigo
                } else if (ReconocedorLocal.claro(s) && slug == null) {
                    // Una ficha destaca claramente: se enlaza directamente.
                    val f = s.first().ficha
                    descargarFicha(plataforma, f.slug, rellenarTodo = true)
                    aviso = "Juego reconocido" to "Parece «${f.nombre}» y se ha cargado su ficha de ${fuente.nombre}.\n\n" +
                        "Si no es este, pulsa «Cambiar ficha de ${fuente.nombre}»" +
                        (if (s.size > 1) " (otra opción: «${s[1].ficha.nombre}»)." else ".") + notaCodigo
                } else {
                    sugerenciasFotos = s
                    buscar = true
                }
            } catch (e: Exception) {
                aviso = "No se ha podido reconocer" to (e.message ?: e.javaClass.simpleName)
            } finally {
                reconociendo = false
            }
        }
    }

    /** Tras escanear: si ya conocemos el código, se descarga su ficha; también avisa si ya tienes copias. */
    fun buscarPorCodigo(ean: String) {
        scope.launch {
            val conocido = repo.buscarCodigo(ean)
            val copias = repo.juegosConCodigo(ean).filter { it.id != id }
            val partes = mutableListOf<String>()
            if (conocido != null) {
                if (slug != conocido.slug) descargarFicha(conocido.plataforma, conocido.slug, rellenarTodo = true)
                partes += "Código reconocido: «${conocido.titulo}». Se ha cargado su ficha."
            } else {
                when (val r = Upcitemdb.buscar(ean)) {
                    is ResultadoCodigo.Encontrado -> {
                        val nombre = r.nombres.first()
                        if (titulo.isBlank()) titulo = nombre
                        val cat = fuente?.let { f -> runCatching { f.catalogo(plataforma) }.getOrNull() }
                        val sug = cat?.let { c -> ReconocedorLocal.sugerir(r.nombres.take(2).map { LineaLeida(it, 1.0) }, c) }.orEmpty()
                        when {
                            slug != null || fuente == null -> partes += "Según la base de datos de códigos es «$nombre»."
                            ReconocedorLocal.claro(sug) -> {
                                descargarFicha(plataforma, sug.first().ficha.slug, rellenarTodo = true)
                                partes += "Según la base de datos de códigos es «$nombre»: se ha cargado la ficha " +
                                    "«${sug.first().ficha.nombre}». Si no es este, pulsa «Cambiar ficha de ${fuente.nombre}»."
                            }
                            sug.isNotEmpty() -> {
                                // Varias fichas posibles: se muestran para elegir.
                                sugerenciasFotos = sug
                                buscar = true
                                return@launch
                            }
                            else -> partes += "Según la base de datos de códigos es «$nombre», pero no lo encuentro en " +
                                "${Plataformas.nombre(plataforma)} en ${fuente.nombre}. Búscalo a mano o pega su enlace."
                        }
                    }
                    ResultadoCodigo.Limite -> partes += "Código $ean nuevo. Hoy ya no quedan consultas gratuitas a la base de " +
                        "datos de códigos." + (if (fuente != null) " Busca su ficha a mano. Al guardar, la app lo recordará." else "")
                    else -> partes += "Código $ean nuevo y no aparece en la base de datos de códigos (o no hay internet)." +
                        (fuente?.let { " Busca su ficha en ${it.nombre}; al guardar, la app lo recordará para la próxima vez." } ?: "")
                }
            }
            if (copias.isNotEmpty()) {
                val vendidas = copias.count { it.vendido }
                partes += "Ya tienes ${copias.size} ${if (copias.size == 1) "copia" else "copias"} con este código" +
                    (if (vendidas > 0) " ($vendidas vendida${if (vendidas > 1) "s" else ""})." else ".")
            }
            aviso = "Código de barras" to partes.joinToString("\n\n")
        }
    }

    // Al llegar desde «¡Lo he comprado!» de la lista de deseos: se rellena la ficha del deseo.
    LaunchedEffect(deseo) {
        if (deseo == 0L || id != 0L || titulo.isNotBlank()) return@LaunchedEffect
        val d = repo.obtenerDeseo(deseo) ?: return@LaunchedEffect
        plataforma = d.plataforma
        titulo = d.titulo
        estado = d.estado
        if (d.estado == Estado.SUELTO) { tieneCaja = false; tieneManual = false }
        caratula = d.caratula
        rareza = d.rareza
        if (d.notas.isNotBlank()) notas = d.notas
        d.slugRetroIndex?.let { descargarFicha(d.plataforma, it, rellenarTodo = true) }
    }

    // Al llegar desde el escáner de la colección con un código nuevo.
    LaunchedEffect(codigoInicial) {
        if (codigoInicial.isNotEmpty() && id == 0L && codigo.isEmpty()) {
            codigo = codigoInicial
            buscarPorCodigo(codigoInicial)
        }
    }

    LaunchedEffect(reconocerTrasEscanear) {
        if (reconocerTrasEscanear) {
            reconocerTrasEscanear = false
            reconocer(soloCodigo = true)
        }
    }

    // Precio de la fuente para el estado elegido: el de la ficha descargada ahora, o el último guardado.
    val precioRetro: Precio? = ficha?.precio(estado) ?: valorGuardado.takeIf { ficha == null && slug != null && valorGuardadoEstado == estado }
    val compraCent = parsearEuros(precioCompra)
    val ventaCent = parsearEuros(precioVenta)
    val compraValida = precioCompra.isBlank() || compraCent != null
    val ventaValida = precioVenta.isBlank() || ventaCent != null
    val gastosCent = parsearEuros(gastosVenta)
    val anuncioCent = parsearEuros(precioAnuncio)
    val alertaCent = parsearEuros(alertaPrecio)
    val valorManualCent = parsearEuros(valorManual)
    val restoValido = (gastosVenta.isBlank() || gastosCent != null) && (precioAnuncio.isBlank() || anuncioCent != null) &&
        (alertaPrecio.isBlank() || alertaCent != null) && (valorManual.isBlank() || valorManualCent != null)
    val puedeGuardar = titulo.isNotBlank() && compraValida && ventaValida && restoValido

    fun guardar() {
        scope.launch {
            val base = original ?: Juego(titulo = titulo)
            val vendido = ventaCent != null
            val esJuego = tipo == Tipo.JUEGO
            // Consolas y periféricos: sin ficha ni precio de la fuente; su «estado» es con o sin caja.
            val slug = if (esJuego) slug else null
            val estado = if (esJuego) estado else if (tieneCaja) Estado.COMPLETO else Estado.SUELTO
            val j = base.copy(
                tipo = tipo,
                modelo = if (esJuego) "" else modelo.trim(),
                color = if (esJuego) "" else color.trim(),
                numeroSerie = if (esJuego) "" else numeroSerie.trim(),
                titulo = titulo.trim(),
                plataforma = plataforma,
                slugRetroIndex = slug,
                estado = estado,
                fotos = fotos.toList(),
                precioCompraCent = compraCent,
                fechaCompra = fechaCompra,
                notas = notas.trim(),
                genero = genero.trim(),
                lanzamiento = lanzamiento.trim(),
                descripcion = descripcion.trim(),
                rareza = if (slug == null) "" else rareza,
                caratula = if (slug == null && original?.slugRetroIndex != null) null else caratula,
                region = region,
                edicion = edicion.trim(),
                tieneCaja = tieneCaja,
                tieneManual = esJuego && tieneManual,
                tieneCartucho = esJuego && tieneCartucho,
                extras = extras.trim(),
                etiquetas = etiquetas.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(", "),
                codigoBarras = normalizarEan(codigo).ifEmpty { null },
                gastosVentaCent = if (vendido) gastosCent else null,
                aLaVenta = aLaVenta && !vendido,
                precioAnuncioCent = anuncioCent,
                alertaPrecioCent = alertaCent,
                alertaAvisadaCent = if (alertaCent != base.alertaPrecioCent) null else base.alertaAvisadaCent,
                vendido = vendido,
                precioVentaCent = ventaCent,
                fechaVenta = if (vendido) (fechaVenta ?: base.fechaVenta ?: System.currentTimeMillis()) else null,
                valorCent = when {
                    fuente == null -> if (esJuego) valorManualCent else null
                    slug == null -> null
                    else -> precioRetro?.cent
                },
                valorEstimado = if (fuente == null) false else precioRetro?.estimado ?: false,
                valorFecha = when {
                    fuente == null -> if (esJuego && valorManualCent != null) {
                        if (valorManualCent != base.valorCent) System.currentTimeMillis() else base.valorFecha
                    } else null
                    slug == null -> null
                    ficha != null -> System.currentTimeMillis()
                    else -> base.valorFecha
                },
            )
            val nuevoId = repo.guardar(j)
            // Si venía de la lista de deseos, ya no es un deseo.
            if (deseo != 0L && original == null) repo.obtenerDeseo(deseo)?.let { repo.borrarDeseo(it) }
            // Recordar a qué ficha corresponde este código de barras.
            val ean = j.codigoBarras
            val s = j.slugRetroIndex
            if (ean != null && s != null) repo.recordarCodigo(ean, j.plataforma, s, j.titulo)
            original?.fotos?.filter { it !in fotos }?.let { repo.borrarFotos(it) }
            fotosNuevas.clear()
            guardado(nuevoId, original == null)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            id != 0L -> "Editar ${tipo.etiqueta.lowercase()}"
                            copiaDe != 0L -> "Añadir otra copia"
                            else -> "Añadir ${tipo.etiqueta.lowercase()}"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (hayCambios) confirmarSalir = true else salir() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = { TextButton(onClick = ::guardar, enabled = puedeGuardar) { Text("Guardar") } },
            )
        },
    ) { relleno ->
        if (!cargado) {
            Box(Modifier.fillMaxSize().padding(relleno), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- Tipo (v3) ----------
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Tipo.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = tipo == t,
                        onClick = {
                            if (t != tipo) {
                                tipo = t
                                // Las consolas y periféricos no tienen ficha.
                                if (t != Tipo.JUEGO) { slug = null; ficha = null; rareza = ""; caratula = null; valorGuardado = null }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(i, Tipo.entries.size),
                        label = { Text(t.etiqueta, maxLines = 1) },
                    )
                }
            }
            if (tipo != Tipo.JUEGO) {
                FichaArticulo(
                    tipo = tipo,
                    plataforma = plataforma,
                    plataformas = plataformas,
                    nombre = titulo,
                    modelo = modelo,
                    color = color,
                    numeroSerie = numeroSerie,
                    conCaja = tieneCaja,
                    cambiarPlataforma = { plataforma = it },
                    cambiarNombre = { titulo = it },
                    cambiarModelo = { modelo = it },
                    cambiarColor = { color = it },
                    cambiarSerie = { numeroSerie = it },
                    cambiarCaja = { tieneCaja = it },
                )
            } else {
            // ---------- Ficha (fuente de precios) ----------
            Text("Ficha del juego", style = MaterialTheme.typography.titleLarge)
            SelectorPlataforma(plataforma, plataformas) {
                if (it != plataforma) {
                    // Otra plataforma: la ficha, carátula y precio de la anterior ya no valen.
                    plataforma = it; slug = null; ficha = null; rareza = ""; caratula = null
                    valorGuardado = null; valorGuardadoEstado = null
                    // Se busca el mismo título en la nueva plataforma.
                    if (fuente != null && titulo.isNotBlank()) { sugerenciasFotos = null; buscar = true }
                }
            }
            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text("Título") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (fuente != null) Button(onClick = { buscar = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Search, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (slug == null) "Buscar en ${fuente.nombre}" else "Cambiar ficha de ${fuente.nombre}")
            }
            if (fuente != null) TarjetaFicha(
                plataforma = plataforma,
                slug = slug,
                ficha = ficha,
                caratula = caratula,
                rareza = rareza,
                estado = estado,
                descargando = descargandoFicha,
                error = errorFicha,
                recargar = { slug?.let { descargarFicha(plataforma, it, rellenarTodo = false) } },
                quitar = { slug = null; ficha = null; rareza = ""; caratula = null },
            )

            OutlinedTextField(
                value = genero, onValueChange = { genero = it }, label = { Text("Género") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = lanzamiento, onValueChange = { lanzamiento = it }, label = { Text("Lanzamiento") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = descripcion, onValueChange = { descripcion = it }, label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
            )

            // ---------- Estado ----------
            Text("Estado de esta copia", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                Estado.entries.forEachIndexed { i, e ->
                    SegmentedButton(
                        selected = estado == e,
                        onClick = {
                            estado = e
                            if (e == Estado.SUELTO) { tieneCaja = false; tieneManual = false; tieneCartucho = true }
                            else { tieneCaja = true; tieneManual = true }
                        },
                        shape = SegmentedButtonDefaults.itemShape(i, Estado.entries.size),
                        label = { Text(e.etiqueta, maxLines = 1) },
                    )
                }
            }
            Text(estado.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("¿Qué incluye?", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                listOf(
                    Triple("Caja", tieneCaja) { v: Boolean -> tieneCaja = v },
                    Triple("Manual", tieneManual) { v: Boolean -> tieneManual = v },
                    Triple("Cartucho", tieneCartucho) { v: Boolean -> tieneCartucho = v },
                ).forEach { (texto, marcado, cambiar) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(checked = marcado, onCheckedChange = { v ->
                            cambiar(v)
                            // Sin caja es «solo cartucho»; con caja, completo (salvo precintado).
                            if (texto == "Caja") estado = if (!v) Estado.SUELTO else if (estado == Estado.SUELTO) Estado.COMPLETO else estado
                        })
                        Text(texto)
                    }
                }
            }
            } // fin de la ficha de juego
            OutlinedTextField(
                value = extras, onValueChange = { extras = it },
                label = { Text(if (tipo == Tipo.JUEGO) "Extras (steelbook, insertos, pegatinas…)" else "Qué incluye (cargador, lápiz, tarjeta SD, manuales…)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            SelectorRegion(region) { region = it }
            OutlinedTextField(
                value = edicion, onValueChange = { edicion = it }, label = { Text("Edición (normal, especial, coleccionista…)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = etiquetas, onValueChange = { etiquetas = it }, label = { Text("Etiquetas (separadas por comas)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            val actuales = etiquetas.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            val sugeridas = etiquetasUsadas.filter { it !in actuales }
            if (sugeridas.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sugeridas) { e ->
                        AssistChip(onClick = { etiquetas = (actuales + e).joinToString(", ") }, label = { Text(e) })
                    }
                }
            }
            CampoCodigo(codigo, cambiar = { codigo = it }, encontrado = { ean -> codigo = ean; buscarPorCodigo(ean) })

            // ---------- Precios ----------
            Text("Precios", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = precioCompra,
                onValueChange = { precioCompra = it },
                label = { Text("Precio de compra (€)") },
                singleLine = true,
                isError = !compraValida,
                supportingText = { if (!compraValida) Text("Escribe un importe, p. ej. 12,50") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { elegirFechaCompra = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (fechaCompra == null) "Fecha de compra (opcional)" else "Comprado el ${fecha(fechaCompra)}")
            }
            OutlinedTextField(
                value = precioVenta,
                onValueChange = { precioVenta = it },
                label = { Text("Precio de venta (€)") },
                singleLine = true,
                isError = !ventaValida,
                supportingText = {
                    Text(
                        when {
                            !ventaValida -> "Escribe un importe, p. ej. 30"
                            ventaCent != null -> "Vendido: pasará a la sección Vendidos. Ganancia ${eurosConSigno(ventaCent - (compraCent ?: 0) - (gastosCent ?: 0))}"
                            else -> "Déjalo vacío si aún lo tienes."
                        }
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            if (ventaCent != null) {
                OutlinedButton(onClick = { elegirFechaVenta = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text("Vendido el ${fecha(fechaVenta ?: System.currentTimeMillis())}")
                }
                CampoEuros("Gastos de la venta: envío, comisión… (€)", gastosVenta) { gastosVenta = it }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Lo tengo a la venta", modifier = Modifier.weight(1f))
                    Switch(checked = aLaVenta, onCheckedChange = { aLaVenta = it })
                }
                if (aLaVenta) CampoEuros("Precio que pido en el anuncio (€)", precioAnuncio) { precioAnuncio = it }
            }
            // Precio de la fuente: solo lectura (las consolas y periféricos no tienen). Sin fuente, valor de mercado a mano.
            if (tipo == Tipo.JUEGO && fuente == null) {
                CampoEuros("Valor de mercado (€)", valorManual) { valorManual = it }
                Text(
                    "Lo que vale hoy en segunda mano. Consúltalo con los botones de abajo y escríbelo aquí; si lo dejas " +
                        "vacío, en el valor de la colección cuenta lo que pagaste.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (tipo == Tipo.JUEGO && fuente != null) OutlinedTextField(
                value = when {
                    precioRetro != null -> (if (precioRetro.estimado) "≈ " else "") + euros(precioRetro.cent)
                    slug == null -> "Sin ficha enlazada"
                    descargandoFicha -> "Consultando…"
                    else -> "${fuente.nombre} no tiene precio para «${estado.etiqueta}»"
                },
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = { Text("Precio ${fuente.nombre} (${estado.etiqueta.lowercase()})") },
                supportingText = { Text("Lo pone ${fuente.nombre}; no se puede editar.") },
                modifier = Modifier.fillMaxWidth(),
            )
            if (tipo == Tipo.JUEGO) ConsultarPrecio(titulo, plataforma, estado, region, slug)
            if (ventaCent == null && tipo == Tipo.JUEGO && fuente != null) {
                CampoEuros("Avisarme si ${fuente.nombre} llega a (€)", alertaPrecio) { alertaPrecio = it }
                Text(
                    "Cada noche se consultan los precios; si este juego llega a ese valor, te llega un aviso al móvil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            // ---------- Fotos ----------
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Fotos de esta copia", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                val faltan = MIN_FOTOS - fotos.size
                Text(
                    if (faltan > 0) "${fotos.size}/$MIN_FOTOS recomendadas" else "${fotos.size} fotos",
                    color = if (faltan > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            if (fotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(fotos.toList(), key = { it }) { ruta ->
                        Box {
                            Miniatura(ruta, tam = 104.dp, modifier = Modifier.clickable { editarFoto(ruta) })
                            FilledTonalIconButton(
                                onClick = { editarFoto(ruta) },
                                modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).size(28.dp),
                            ) { Icon(Icons.Filled.Crop, "Girar o recortar", Modifier.size(16.dp)) }
                            FilledTonalIconButton(
                                onClick = {
                                    fotos.remove(ruta)
                                    if (ruta in fotosNuevas) { fotosNuevas.remove(ruta); File(ruta).delete() }
                                },
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp),
                            ) { Icon(Icons.Filled.Close, "Quitar foto", Modifier.size(16.dp)) }
                        }
                    }
                }
            }
            Text(
                if (tipo == Tipo.JUEGO) "Recomendadas $MIN_FOTOS: portada, contraportada y cartucho (se puede guardar con menos). Toca una foto para girarla o recortarla."
                else "Recomendadas $MIN_FOTOS: por delante, por detrás y lo que incluye (se puede guardar con menos). Toca una foto para girarla o recortarla.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = recorteAutomatico, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.DocumentScanner, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text("Foto con recorte automático")
            }
            Text(
                "Detecta los bordes de la caja o del cartucho, lo recorta y lo endereza. Pon el juego sobre un fondo " +
                    "liso que contraste. Si no acierta, puedes mover las esquinas antes de aceptar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = ::hacerFoto, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.PhotoCamera, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Foto normal")
                }
                OutlinedButton(
                    onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Galería")
                }
            }
            if (tipo == Tipo.JUEGO) FilledTonalButton(
                onClick = { reconocer() },
                enabled = fotos.isNotEmpty() && !reconociendo,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (reconociendo) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp)); Text("Leyendo las fotos…")
                } else {
                    Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text("Reconocer el juego por las fotos")
                }
            }
            if (tipo == Tipo.JUEGO) Text(
                "Lee el texto de las fotos en el móvil (sin internet) y " +
                    (fuente?.let { "te propone su ficha de ${it.nombre}." } ?: "pone como título lo que parece el nombre."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = notas,
                onValueChange = { notas = it },
                label = { Text("Notas (opcional)") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
            )

            Button(onClick = ::guardar, enabled = puedeGuardar, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Guardar")
            }
            if (!puedeGuardar) {
                Text(
                    when {
                        titulo.isBlank() -> "Falta el título."
                        else -> "Revisa los precios."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (buscar) {
        DialogoBuscarFicha(
            plataforma = plataforma,
            tituloInicial = titulo,
            estado = estado,
            sugerenciasFotos = sugerenciasFotos,
            cerrar = { buscar = false; sugerenciasFotos = null },
            elegir = { plat, s ->
                buscar = false
                sugerenciasFotos = null
                if (plat != plataforma) { plataforma = plat }
                descargarFicha(plat, s, rellenarTodo = true)
            },
        )
    }

    if (elegirFechaCompra) {
        val st = rememberDatePickerState(initialSelectedDateMillis = fechaCompra ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { elegirFechaCompra = false },
            confirmButton = { TextButton(onClick = { fechaCompra = st.selectedDateMillis; elegirFechaCompra = false }) { Text("Aceptar") } },
            dismissButton = { TextButton(onClick = { fechaCompra = null; elegirFechaCompra = false }) { Text("Sin fecha") } },
        ) { DatePicker(st) }
    }
    if (elegirFechaVenta) {
        val st = rememberDatePickerState(initialSelectedDateMillis = fechaVenta ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { elegirFechaVenta = false },
            confirmButton = {
                TextButton(onClick = { st.selectedDateMillis?.let { fechaVenta = it }; elegirFechaVenta = false }) { Text("Aceptar") }
            },
        ) { DatePicker(st) }
    }

    aviso?.let { (t, m) ->
        AlertDialog(
            onDismissRequest = { aviso = null },
            confirmButton = { TextButton(onClick = { aviso = null }) { Text("Vale") } },
            title = { Text(t) },
            text = { Text(m) },
        )
    }
    if (confirmarSalir) {
        AlertDialog(
            onDismissRequest = { confirmarSalir = false },
            confirmButton = { TextButton(onClick = { confirmarSalir = false; salir() }) { Text("Descartar") } },
            dismissButton = { TextButton(onClick = { confirmarSalir = false }) { Text("Seguir editando") } },
            title = { Text("¿Descartar los cambios?") },
            text = { Text("Las fotos nuevas que no hayas guardado se borrarán.") },
        )
    }
}

/** Datos de una consola o un periférico (v3): no tienen ficha ni precio de la fuente de precios. */
@Composable
private fun FichaArticulo(
    tipo: Tipo,
    plataforma: String,
    plataformas: List<Pair<String, String>>,
    nombre: String,
    modelo: String,
    color: String,
    numeroSerie: String,
    conCaja: Boolean,
    cambiarPlataforma: (String) -> Unit,
    cambiarNombre: (String) -> Unit,
    cambiarModelo: (String) -> Unit,
    cambiarColor: (String) -> Unit,
    cambiarSerie: (String) -> Unit,
    cambiarCaja: (Boolean) -> Unit,
) {
    val consola = tipo == Tipo.CONSOLA
    Text(if (consola) "Ficha de la consola" else "Ficha del periférico", style = MaterialTheme.typography.titleLarge)
    SelectorPlataforma(plataforma, plataformas, etiqueta = if (consola) "Plataforma" else "Para", elegir = cambiarPlataforma)
    OutlinedTextField(
        value = nombre, onValueChange = cambiarNombre, singleLine = true, modifier = Modifier.fillMaxWidth(),
        label = { Text(if (consola) "Nombre (p. ej. Nintendo 3DS XL azul)" else "Nombre (p. ej. Lector NFC para 3DS)") },
    )
    OutlinedTextField(
        value = modelo, onValueChange = cambiarModelo, singleLine = true, modifier = Modifier.fillMaxWidth(),
        label = { Text(if (consola) "Modelo (3DS XL, New 2DS XL, PCH-1000…)" else "Modelo o referencia (opcional)") },
    )
    if (consola) {
        OutlinedTextField(
            value = color, onValueChange = cambiarColor, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text("Color (opcional)") },
        )
        OutlinedTextField(
            value = numeroSerie, onValueChange = cambiarSerie, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text("Número de serie (opcional)") },
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = conCaja, onCheckedChange = cambiarCaja)
        Text("Con su caja")
    }
    Text(
        "En el valor de la colección cuenta lo que pagaste.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun SelectorPlataforma(
    actual: String,
    plataformas: List<Pair<String, String>>,
    etiqueta: String = "Plataforma",
    elegir: (String) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$etiqueta: ${Plataformas.nombre(actual)}")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, modifier = Modifier.heightIn(max = 420.dp)) {
            plataformas.forEach { (slug, nombre) ->
                DropdownMenuItem(text = { Text(nombre) }, onClick = { abierto = false; elegir(slug) })
            }
        }
    }
}

@Composable
private fun TarjetaFicha(
    plataforma: String,
    slug: String?,
    ficha: FichaCompleta?,
    caratula: String?,
    rareza: String,
    estado: Estado,
    descargando: Boolean,
    error: String?,
    recargar: () -> Unit,
    quitar: () -> Unit,
) {
    val ctx = LocalContext.current
    val fuente = checkNotNull(app().fuente)
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(Modifier.padding(12.dp)) {
            if (slug != null) {
                Miniatura(caratula, tam = 84.dp)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                when {
                    slug == null -> Text(
                        "Sin ficha de ${fuente.nombre}. Búscala para descargar sus datos y su precio. " +
                            "Si no la encuentras, rellena los datos a mano: sin ficha no tendrá precio ${fuente.nombre} y en el valor de la colección contará lo que pagaste.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    else -> {
                        Text(ficha?.nombre ?: slug, fontWeight = FontWeight.Medium)
                        if (rareza.isNotBlank()) Text("Rareza: $rareza", style = MaterialTheme.typography.bodySmall)
                        if (descargando) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 6.dp))
                        ficha?.let { f ->
                            Text(
                                Estado.entries.joinToString("\n") { e ->
                                    val p = f.precio(e)
                                    (if (e == estado) "▸ " else "   ") + "${e.etiqueta}: " +
                                        (p?.let { (if (it.estimado) "≈" else "") + euros(it.cent) } ?: "sin dato")
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                        Row {
                            IconButton(onClick = recargar, enabled = !descargando) { Icon(Icons.Filled.Refresh, "Actualizar ficha") }
                            IconButton(onClick = {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, fuente.urlFicha(plataforma, slug).toUri()))
                            }) { Icon(Icons.AutoMirrored.Filled.OpenInNew, "Abrir en ${fuente.nombre}") }
                            TextButton(onClick = quitar) { Text("Quitar enlace") }
                        }
                    }
                }
            }
        }
    }
}

/** Sugerencias por parecido del título y opción de pegar el enlace de la ficha. */
@Composable
internal fun DialogoBuscarFicha(
    plataforma: String,
    tituloInicial: String,
    estado: Estado,
    sugerenciasFotos: List<Sugerencia>?,
    cerrar: () -> Unit,
    elegir: (plataforma: String, slug: String) -> Unit,
) {
    val retro = checkNotNull(app().fuente)
    // Si vienen de las fotos, se muestran esas hasta que escribas algo en el buscador.
    var texto by remember { mutableStateOf(if (sugerenciasFotos != null) "" else tituloInicial) }
    var enlace by remember { mutableStateOf("") }
    var catalogo by remember { mutableStateOf<Catalogo?>(null) }
    var progreso by remember { mutableStateOf("Descargando la lista de ${Plataformas.nombre(plataforma)}…") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(plataforma) {
        runCatching { retro.catalogo(plataforma) { h, t -> progreso = "Descargando la lista de ${Plataformas.nombre(plataforma)} ($h/$t)…" } }
            .onSuccess { catalogo = it }
            .onFailure { error = "No se ha podido descargar la lista de juegos (${it.message ?: "sin conexión"}). Puedes pegar el enlace." }
    }
    val porFotos = sugerenciasFotos != null && texto.isBlank()
    val resultados: List<Ficha> = remember(texto, catalogo) {
        if (porFotos) sugerenciasFotos!!.map { it.ficha } else catalogo?.let { Busqueda.buscar(it, texto) }.orEmpty()
    }
    val enlaceLeido = retro.leerEnlace(enlace)

    AlertDialog(
        onDismissRequest = cerrar,
        confirmButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
        title = { Text("Buscar en ${retro.nombre}") },
        text = {
            Column {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (porFotos) "Según las fotos y el código de barras, puede ser:"
                    else "Sugerencias más parecidas en ${Plataformas.nombre(plataforma)}:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when {
                    porFotos -> {}
                    error != null -> Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    catalogo == null -> Column(Modifier.padding(vertical = 8.dp)) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(progreso, style = MaterialTheme.typography.bodySmall)
                    }
                    resultados.isEmpty() -> Text("Sin sugerencias.", style = MaterialTheme.typography.bodySmall)
                }
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(resultados, key = { it.slug }) { f ->
                        Column(Modifier.fillMaxWidth().clickable { elegir(plataforma, f.slug) }.padding(vertical = 8.dp)) {
                            Text(f.nombre, fontWeight = FontWeight.Medium)
                            val p = f.precio(estado)
                            Text(
                                "${estado.etiqueta}: " + (p?.let { (if (it.estimado) "≈" else "") + euros(it.cent) } ?: "sin precio") +
                                    "  ·  ${f.slug}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("¿No aparece? Pega el enlace de su ficha:", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = enlace,
                    onValueChange = { enlace = it },
                    placeholder = { Text("${retro.web}/3ds/…") },
                    singleLine = true,
                    isError = enlace.isNotBlank() && enlaceLeido == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = { enlaceLeido?.let { (p, s) -> elegir(p, s) } },
                    enabled = enlaceLeido != null,
                ) { Text("Usar este enlace") }
            }
        },
    )
}

@Composable
private fun CampoEuros(etiqueta: String, valor: String, cambiar: (String) -> Unit) {
    val valido = valor.isBlank() || parsearEuros(valor) != null
    OutlinedTextField(
        value = valor,
        onValueChange = cambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        isError = !valido,
        supportingText = if (!valido) ({ Text("Escribe un importe, p. ej. 12,50") }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Región = versión de la caja. Las europeas llevan el triángulo de color del lomo y el código del final del código de
 * la caja (…-ESP, …-ITA), para elegirla mirando la caja.
 */
@Composable
private fun SelectorRegion(actual: String, elegir: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val r = regionDe(actual)
    Box {
        OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
            TrianguloRegion(r?.colorTriangulo)
            if (r?.colorTriangulo != null) Spacer(Modifier.width(8.dp))
            Text("Región: ${r?.conCodigo() ?: actual}")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            VERSIONES_DE_CAJA.forEach { v ->
                DropdownMenuItem(
                    leadingIcon = { TrianguloRegion(v.colorTriangulo, Modifier.size(18.dp)) },
                    text = {
                        Column {
                            Text(v.conCodigo())
                            if (v.idiomas.isNotBlank()) {
                                Text(v.idiomas, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    onClick = { abierto = false; elegir(v.nombre) },
                )
            }
        }
    }
}
