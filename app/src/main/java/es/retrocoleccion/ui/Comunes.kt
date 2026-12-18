package es.retrocoleccion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import es.retrocoleccion.RetroApp
import es.retrocoleccion.data.conCodigo
import es.retrocoleccion.data.regionDe
import java.io.File

@Composable
fun app(): RetroApp = LocalContext.current.applicationContext as RetroApp

@Composable
fun Miniatura(ruta: String?, tam: Dp = 64.dp, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(10.dp)
    if (ruta == null) {
        Box(
            modifier.size(tam).clip(forma).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.SportsEsports, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        AsyncImage(
            model = File(ruta),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(tam).clip(forma),
        )
    }
}

/** El triángulo de color del lomo de las cajas europeas de Nintendo (versión de la caja); nada si no tiene. */
@Composable
fun TrianguloRegion(color: Long?, modifier: Modifier = Modifier.size(14.dp)) {
    if (color == null) return
    // 3.8: con contorno, porque algunos colores casi no se ven solos (azul oscuro de NOE en el tema oscuro, amarillos
    // de EAP y SCN en el claro)
    val contorno = MaterialTheme.colorScheme.onSurfaceVariant
    // Como en el lomo de las cajas europeas: un triángulo rectángulo en la esquina de abajo.
    Canvas(modifier) {
        val triangulo = Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, size.height)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(triangulo, Color(color))
        drawPath(triangulo, contorno, style = Stroke(width = 1.dp.toPx()))
    }
}

/** La fila «Región» de la ficha, con el triángulo de color de la versión de la caja si es europea. */
@Composable
fun DatoRegion(region: String) {
    val r = regionDe(region)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Región", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrianguloRegion(r?.colorTriangulo)
            if (r?.colorTriangulo != null) Spacer(Modifier.width(6.dp))
            Text(r?.conCodigo() ?: region, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
    }
}

/** Fila "etiqueta ........ valor". */
@Composable
fun Dato(
    etiqueta: String,
    valor: String,
    color: Color = Color.Unspecified,
    destacado: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            valor,
            style = if (destacado) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Medium,
            color = color,
        )
    }
}
