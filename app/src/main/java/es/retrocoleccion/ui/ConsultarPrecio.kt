package es.retrocoleccion.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import es.retrocoleccion.data.Estado
import es.retrocoleccion.precios.EnlacesPrecio

/** Nombre del precio en los textos: el de la fuente automática («Precio RetroIndex») o «de mercado» si no hay. */
@Composable
fun nombrePrecio(): String = app().fuente?.nombre ?: "de mercado"

/**
 * «Consultar precio en…»: un botón por sitio que abre en el navegador la búsqueda del juego
 * (la app no lee esas webs: solo abre el enlace).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsultarPrecio(titulo: String, plataforma: String, estado: Estado?, region: String = "", slug: String? = null) {
    if (titulo.isBlank()) return
    val ctx = LocalContext.current
    Column {
        Text("Consultar precio en…", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EnlacesPrecio.para(titulo, plataforma, estado, region, slug).forEach { e ->
                OutlinedButton(onClick = {
                    try {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, e.url.toUri()))
                    } catch (_: ActivityNotFoundException) {
                    }
                }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(e.sitio)
                }
            }
        }
        Text(
            "Se abre la búsqueda en el navegador; la app no lee esas webs.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
