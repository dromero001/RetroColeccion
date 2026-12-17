package es.retrocoleccion.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import es.retrocoleccion.data.Anuncios
import es.retrocoleccion.data.centAEditable
import es.retrocoleccion.data.euros
import es.retrocoleccion.data.eurosConSigno
import es.retrocoleccion.data.parsearEuros
import es.retrocoleccion.ui.Exportar
import es.retrocoleccion.ui.Miniatura
import es.retrocoleccion.ui.app
import es.retrocoleccion.ui.nombrePrecio
import es.retrocoleccion.ui.rememberGuardarFotos
import es.retrocoleccion.ui.theme.ColoresDinero
import kotlinx.coroutines.launch

/**
 * Prepara un anuncio para Wallapop o Vinted. Ninguna de las dos ofrece una API abierta para
 * particulares, así que la app genera el texto y te ayuda a llevar fotos y texto a su app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAnuncio(id: Long, volver: () -> Unit) {
    val repo = app().repo
    val ctx = LocalContext.current
    val juego by remember(id) { repo.observar(id) }.collectAsState(initial = null)
    val guardarFotos = rememberGuardarFotos()
    val scope = rememberCoroutineScope()

    var cargado by rememberSaveable { mutableStateOf(false) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var precio by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(juego) {
        val j = juego ?: return@LaunchedEffect
        if (!cargado) {
            val a = Anuncios.generar(j)
            titulo = a.titulo
            descripcion = a.descripcion
            precio = centAEditable(a.precioCent)
            cargado = true
        }
    }

    fun copiar(etiqueta: String, texto: String) {
        Exportar.copiar(ctx, etiqueta, texto)
        Toast.makeText(ctx, "$etiqueta copiado", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Preparar anuncio") },
                navigationIcon = { IconButton(onClick = volver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
    ) { relleno ->
        val j = juego ?: return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(relleno).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Wallapop y Vinted no permiten publicar desde otras apps, así que aquí tienes el anuncio listo: " +
                    "revisa el texto, cópialo y envía las fotos a su app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (j.fotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(j.fotos) { Miniatura(it, tam = 84.dp) }
                }
            }

            CampoCopiable("Título", titulo, { titulo = it }, "${titulo.length}/${Anuncios.MAX_TITULO}") { copiar("Título", titulo) }
            CampoCopiable("Descripción", descripcion, { descripcion = it }, null, multilinea = true) { copiar("Descripción", descripcion) }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = precio,
                    onValueChange = { precio = it },
                    label = { Text("Precio (€)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { copiar("Precio", precio) }) { Icon(Icons.Filled.ContentCopy, "Copiar precio") }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Precio ${nombrePrecio()} (${j.estado.etiqueta.lowercase()}): " +
                        (j.valorCent?.let { euros(it) } ?: "sin precio"), style = MaterialTheme.typography.bodySmall)
                    Text("Lo compraste por ${euros(j.precioCompraCent)}", style = MaterialTheme.typography.bodySmall)
                    parsearEuros(precio)?.let { p ->
                        val g = p - (j.precioCompraCent ?: 0)
                        Text("Si lo vendes a ${euros(p)} ganas ${eurosConSigno(g)}",
                            style = MaterialTheme.typography.bodySmall, color = ColoresDinero.de(g))
                    }
                }
            }

            Button(onClick = { copiar("Anuncio", "$titulo\n\n$descripcion\n\nPrecio: $precio €") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text("Copiar todo el anuncio")
            }
            OutlinedButton(
                onClick = {
                    scope.launch { repo.guardar(j.copy(aLaVenta = true, precioAnuncioCent = parsearEuros(precio) ?: j.precioAnuncioCent)) }
                    Toast.makeText(ctx, "Marcado como a la venta", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Sell, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text(if (j.aLaVenta) "Actualizar precio del anuncio" else "Marcar como «a la venta» con este precio")
            }
            OutlinedButton(onClick = { guardarFotos(j.fotos, j.titulo) }, enabled = j.fotos.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                Text("Guardar las fotos en el móvil")
            }

            HorizontalDivider()
            for (tienda in listOf(Exportar.WALLAPOP, Exportar.VINTED)) {
                Text(tienda.nombre, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            Exportar.copiar(ctx, "Descripción", descripcion)
                            Exportar.compartir(ctx, j.fotos, descripcion, tienda)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                        Text("Enviar fotos")
                    }
                    OutlinedButton(
                        onClick = { Exportar.copiar(ctx, "Título", titulo); Exportar.abrir(ctx, tienda) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                        Text("Abrir ${tienda.nombre}")
                    }
                }
            }
            Text(
                "«Enviar fotos» manda las fotos (y copia la descripción) a la app si las acepta; si no, se abre el menú " +
                    "Compartir. «Abrir» copia el título y abre la app (o la web) para que crees el anuncio y pegues el texto. " +
                    "Si la app no recibe fotos compartidas, usa «Guardar las fotos en el móvil» y elígelas desde su galería.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CampoCopiable(
    etiqueta: String,
    valor: String,
    cambiar: (String) -> Unit,
    ayuda: String?,
    multilinea: Boolean = false,
    copiar: () -> Unit,
) {
    Row(verticalAlignment = Alignment.Top) {
        OutlinedTextField(
            value = valor,
            onValueChange = cambiar,
            label = { Text(etiqueta) },
            singleLine = !multilinea,
            supportingText = ayuda?.let { { Text(it) } },
            modifier = Modifier.weight(1f).then(if (multilinea) Modifier.heightIn(min = 200.dp) else Modifier),
        )
        IconButton(onClick = copiar, modifier = Modifier.padding(top = 8.dp)) { Icon(Icons.Filled.ContentCopy, "Copiar $etiqueta") }
    }
}
