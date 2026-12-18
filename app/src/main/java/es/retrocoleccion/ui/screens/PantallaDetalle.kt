package es.retrocoleccion.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import es.retrocoleccion.data.Juego
import es.retrocoleccion.data.Plataformas
import es.retrocoleccion.data.centAEditable
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.eurosConSigno
import es.retrocoleccion.data.fecha
import es.retrocoleccion.data.fechaHora
import es.retrocoleccion.data.parsearEuros
import es.retrocoleccion.ui.ConsultarPrecio
import es.retrocoleccion.ui.Dato
import es.retrocoleccion.ui.DatoRegion
import es.retrocoleccion.ui.nombrePrecio
import es.retrocoleccion.ui.VisorFotos
import es.retrocoleccion.ui.app
import es.retrocoleccion.ui.rememberGuardarFotos
import es.retrocoleccion.ui.theme.ColoresDinero
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalle(
    id: Long,
    volver: () -> Unit,
    editar: (Long) -> Unit,
    otraCopia: (Long) -> Unit,
    anuncio: (Long) -> Unit,
) {
    val repo = app().repo
    val ctx = LocalContext.current
    val fuente = app().fuente
    val scope = rememberCoroutineScope()
    val juego by remember(id) { repo.observar(id) }.collectAsState(initial = null)
    var vender by remember { mutableStateOf(false) }
    val guardarFotos = rememberGuardarFotos()
    var borrar by remember { mutableStateOf(false) }
    var deshacer by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val t = juego?.tipo?.etiqueta ?: "Juego"
                    Text(if (juego?.vendido == true) "$t vendido" else t)
                },
                navigationIcon = { IconButton(onClick = volver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
                actions = {
                    IconButton(onClick = { editar(id) }) { Icon(Icons.Filled.Edit, "Editar") }
                    IconButton(onClick = { borrar = true }) { Icon(Icons.Filled.Delete, "Borrar") }
                },
            )
        },
    ) { relleno ->
        val j = juego ?: return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Galeria(listOfNotNull(j.caratula) + j.fotos)
            Text(j.titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                (if (j.esJuego) "${Plataformas.nombre(j.plataforma)} · ${j.estado.etiqueta}"
                else listOf(j.tipo.etiqueta, Plataformas.nombre(j.plataforma), j.modelo).filter { it.isNotBlank() }.joinToString(" · ")) +
                    (if (j.aLaVenta && !j.vendido) " · A LA VENTA" else ""),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Los tres precios
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Precios", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Dato("Precio de compra", euros(j.precioCompraCent))
                    if (j.fechaCompra != null) Dato("Fecha de compra", fecha(j.fechaCompra))
                    Dato("Precio de venta", if (j.vendido) euros(j.precioVentaCent) else "No vendido")
                    if (j.vendido) Dato("Fecha de venta", fecha(j.fechaVenta))
                    if (j.vendido && (j.gastosVentaCent ?: 0) > 0) Dato("Gastos de la venta", euros(j.gastosVentaCent))
                    if (!j.vendido && j.aLaVenta) Dato("A la venta por", j.precioAnuncioCent?.let { euros(it) } ?: "sin precio")
                    if (!j.vendido && j.alertaPrecioCent != null) Dato("Aviso si ${nombrePrecio()} llega a", euros(j.alertaPrecioCent))
                    if (j.esJuego) Dato(
                        "Precio ${nombrePrecio()} (${j.estado.etiqueta.lowercase()})",
                        when {
                            fuente != null && j.slugRetroIndex == null -> "Sin ficha"
                            j.valorCent != null -> (if (j.valorEstimado) "≈ " else "") + euros(j.valorCent)
                            else -> "Sin precio"
                        },
                    )
                    if (!j.vendido && j.valoradoPorCompra && j.esJuego) {
                        Text(
                            "Sin precio ${nombrePrecio()}: en el valor de la colección cuenta por su precio de compra (${euros(j.precioCompraCent ?: 0)}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    if (j.vendido) {
                        Dato("Ganancia", eurosConSigno(j.gananciaCent), ColoresDinero.de(j.gananciaCent), destacado = true)
                    } else if (j.valorCent != null) {
                        Dato("Ganancia si lo vendes a precio ${nombrePrecio()}", eurosConSigno(j.gananciaPotencialCent),
                            ColoresDinero.de(j.gananciaPotencialCent), destacado = true)
                    }
                    if (fuente != null && j.valorFecha != null && j.slugRetroIndex != null) {
                        Text(
                            "Precio ${fuente.nombre} consultado el ${fechaHora(j.valorFecha)}. Se actualiza con «Calcular valor actual».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (j.esJuego && !j.vendido) {
                        Spacer(Modifier.height(8.dp))
                        ConsultarPrecio(j.titulo, j.plataforma, j.estado, j.region, j.slugRetroIndex)
                    }
                }
            }

            if (fuente != null && j.slugRetroIndex == null && j.esJuego) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Este juego no está enlazado con su ficha de ${fuente.nombre}, así que no tiene precio ${fuente.nombre}: " +
                                "en el valor de la colección cuenta por lo que pagaste. Enlázalo para seguir su precio de mercado.",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        TextButton(onClick = { editar(id) }) { Text("Buscar su ficha (sugerencias o enlace)") }
                    }
                }
            }

            // Ficha
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Ficha", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    if (!j.esJuego) {
                        Dato(if (j.tipo == es.retrocoleccion.data.Tipo.CONSOLA) "Plataforma" else "Para", Plataformas.nombre(j.plataforma))
                        if (j.modelo.isNotBlank()) Dato("Modelo", j.modelo)
                        if (j.color.isNotBlank()) Dato("Color", j.color)
                        if (j.numeroSerie.isNotBlank()) Dato("Número de serie", j.numeroSerie)
                    }
                    if (j.esJuego && fuente != null) Dato("Rareza (${fuente.nombre})", j.rareza.ifBlank { "—" })
                    Dato("Incluye", j.contenido + if (j.extras.isNotBlank()) " + ${j.extras}" else "")
                    DatoRegion(j.region)
                    if (j.edicion.isNotBlank()) Dato("Edición", j.edicion)
                    if (j.listaEtiquetas.isNotEmpty()) Dato("Etiquetas", j.listaEtiquetas.joinToString(", "))
                    j.codigoBarras?.let { Dato("Código de barras", it) }
                    if (j.esJuego) Dato("Género", j.genero.ifBlank { "—" })
                    if (j.esJuego) Dato("Lanzamiento", j.lanzamiento.ifBlank { "—" })
                    if (j.descripcion.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(j.descripcion, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            j.slugRetroIndex?.let { TarjetaHistorial(j.plataforma, it) }

            j.slugRetroIndex?.let { s -> fuente?.urlFicha(j.plataforma, s) }?.let { url ->
                OutlinedButton(
                    onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text("Ver ficha en ${fuente?.nombre}")
                }
            }
            if (j.fotos.isNotEmpty()) {
                OutlinedButton(onClick = { guardarFotos(j.fotos, j.titulo) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text("Guardar las fotos en el móvil")
                }
            }
            if (!j.vendido) {
                OutlinedButton(onClick = { anuncio(id) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Campaign, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text("Preparar anuncio (Wallapop / Vinted)")
                }
            }
            OutlinedButton(onClick = { otraCopia(id) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp)); Text(if (j.esJuego) "Añadir otra copia de este juego" else "Añadir otro igual")
            }

            if (j.notas.isNotBlank()) {
                Text("Notas", style = MaterialTheme.typography.titleSmall)
                Text(j.notas)
            }

            if (j.vendido) {
                Button(onClick = { vender = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Sell, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text("Editar venta (precio y fecha)")
                }
                OutlinedButton(onClick = { deshacer = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text("Deshacer venta (vuelve a la colección)")
                }
            } else {
                Button(onClick = { vender = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Filled.Sell, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text("Marcar como vendido")
                }
            }
            OutlinedButton(onClick = { editar(id) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Edit, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp)); Text(if (j.esJuego) "Editar juego (fotos, ficha, estado y precios)" else "Editar (fotos, datos y precios)")
            }
            TextButton(
                onClick = { borrar = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Filled.Delete, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp)); Text(if (j.esJuego) "Borrar este juego" else "Borrar")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    val j = juego
    if (vender && j != null) {
        DialogoVenta(j, cerrar = { vender = false }) { cent, fechaVenta, gastos ->
            scope.launch { repo.vender(j, cent, fechaVenta, gastos) }
            vender = false
        }
    }
    if (deshacer && j != null) {
        AlertDialog(
            onDismissRequest = { deshacer = false },
            confirmButton = { TextButton(onClick = { scope.launch { repo.deshacerVenta(j) }; deshacer = false }) { Text("Deshacer") } },
            dismissButton = { TextButton(onClick = { deshacer = false }) { Text("Cancelar") } },
            title = { Text("¿Deshacer la venta?") },
            text = { Text("El juego volverá a tu colección y se borrará el precio de venta.") },
        )
    }
    if (borrar && j != null) {
        AlertDialog(
            onDismissRequest = { borrar = false },
            confirmButton = {
                TextButton(onClick = { borrar = false; scope.launch { repo.borrar(j); volver() } }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { borrar = false }) { Text("Cancelar") } },
            title = { Text("¿Borrar «${j.titulo}»?") },
            text = {
                Text(
                    "Se borrarán el juego y sus fotos. Justo después podrás pulsar «Deshacer» si te has equivocado.\n\n" +
                        "Si lo que quieres es registrar que lo has vendido, usa «Marcar como vendido» y quedará en Vendidos."
                )
            },
        )
    }
}

@Composable
private fun Galeria(fotos: List<String>) {
    if (fotos.isEmpty()) return
    val estado = rememberPagerState { fotos.size }
    var abierta by remember { mutableStateOf<Int?>(null) }
    Box {
        HorizontalPager(estado, pageSpacing = 8.dp) { i ->
            // Foto entera (sin recortar) sobre un fondo neutro; al tocarla se abre a pantalla completa.
            AsyncImage(
                model = File(fotos[i]),
                contentDescription = "Foto ${i + 1}. Toca para verla a pantalla completa",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { abierta = i },
            )
        }
        Text(
            "${estado.currentPage + 1}/${fotos.size}",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
    abierta?.let { i -> VisorFotos(fotos, inicial = i) { abierta = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoVenta(j: Juego, cerrar: () -> Unit, confirmar: (cent: Long, fecha: Long, gastos: Long?) -> Unit) {
    // Si ya está vendido, se edita la venta con sus datos actuales.
    var texto by remember { mutableStateOf(centAEditable(j.precioVentaCent)) }
    var fechaVenta by remember { mutableStateOf(j.fechaVenta ?: System.currentTimeMillis()) }
    var elegirFecha by remember { mutableStateOf(false) }
    var textoGastos by remember { mutableStateOf(centAEditable(j.gastosVentaCent)) }
    val cent = parsearEuros(texto)
    val gastos = parsearEuros(textoGastos)
    val gastosValidos = textoGastos.isBlank() || gastos != null
    val ganancia = cent?.let { it - (j.precioCompraCent ?: 0) - (gastos ?: 0) }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(if (j.vendido) "Editar venta de «${j.titulo}»" else "Vender «${j.titulo}»") },
        text = {
            Column {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    label = { Text("¿Por cuánto lo vendiste? (€)") },
                    singleLine = true,
                    isError = texto.isNotBlank() && cent == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = textoGastos,
                    onValueChange = { textoGastos = it },
                    label = { Text("Gastos: envío, comisión… (€)") },
                    singleLine = true,
                    isError = !gastosValidos,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { elegirFecha = true }) { Text("Fecha de venta: ${fecha(fechaVenta)}") }
                Dato("Comprado por", euros(j.precioCompraCent))
                if (j.valorCent != null) Dato("Valor ${nombrePrecio()}", euros(j.valorCent))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dato("Ganancia", eurosConSigno(ganancia), ColoresDinero.de(ganancia), destacado = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { confirmar(cent!!, fechaVenta, gastos) }, enabled = cent != null && gastosValidos) {
                Text(if (j.vendido) "Guardar" else "Vender")
            }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
    )

    if (elegirFecha) {
        val st = rememberDatePickerState(initialSelectedDateMillis = fechaVenta)
        DatePickerDialog(
            onDismissRequest = { elegirFecha = false },
            confirmButton = {
                TextButton(onClick = { st.selectedDateMillis?.let { fechaVenta = it }; elegirFecha = false }) { Text("Aceptar") }
            },
        ) { DatePicker(st) }
    }
}
