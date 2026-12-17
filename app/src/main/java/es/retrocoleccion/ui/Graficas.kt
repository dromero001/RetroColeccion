package es.retrocoleccion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.retrocoleccion.data.euros
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Colores de las series: paleta categórica validada (daltonismo y contraste) en orden fijo,
 * con su variante para modo oscuro. El color sigue a la serie, nunca a su posición.
 */
object ColoresSerie {
    private val claro = listOf(Color(0xFF257DE0), Color(0xFFF47230), Color(0xFF00B894))
    private val oscuro = listOf(Color(0xFF338CED), Color(0xFFE76624), Color(0xFF00A888))

    @Composable
    fun de(i: Int): Color = (if (isSystemInDarkTheme()) oscuro else claro)[i % 3]
}

data class Punto(val fecha: Long, val cent: Long)
data class Serie(val nombre: String, val color: Color, val puntos: List<Punto>)

private val ES = Locale.forLanguageTag("es-ES")
private fun fechaCorta(ms: Long) = SimpleDateFormat("d MMM yy", ES).format(Date(ms))

/** Euros sin decimales para los ejes ("1.234 €"). */
private fun eurosEje(cent: Long): String = euros((cent / 100) * 100).replace(",00", "")

/**
 * Gráfica de líneas con eje de fechas. Al tocar o arrastrar aparece una línea vertical con los
 * valores de ese día. Debajo, leyenda con el último valor de cada serie.
 */
@Composable
fun GraficaLineas(series: List<Serie>, modifier: Modifier = Modifier, alto: Dp = 200.dp) {
    val conDatos = series.filter { it.puntos.isNotEmpty() }
    if (conDatos.isEmpty()) return
    val medidor = rememberTextMeasurer()
    val colorTexto = MaterialTheme.colorScheme.onSurfaceVariant
    val colorRejilla = MaterialTheme.colorScheme.outlineVariant
    val fondo = MaterialTheme.colorScheme.surface
    val estiloEje = TextStyle(fontSize = 11.sp, color = colorTexto)
    var tocado by remember(series) { mutableStateOf<Long?>(null) }

    val todos = conDatos.flatMap { it.puntos }
    val minX = todos.minOf { it.fecha }
    val maxX = todos.maxOf { it.fecha }
    var minY = todos.minOf { it.cent }
    var maxY = todos.maxOf { it.cent }
    if (minY == maxY) { minY -= 500; maxY += 500 }
    val margenY = (maxY - minY) / 10
    minY = (minY - margenY).coerceAtLeast(0)
    maxY += margenY

    Column(modifier) {
        // Valores del punto tocado (texto en tinta de texto; el color solo identifica la serie)
        val sel = tocado
        Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (sel != null) {
                Text(fechaCorta(sel) + ":  ", style = MaterialTheme.typography.labelMedium)
                conDatos.forEach { s ->
                    s.puntos.minByOrNull { abs(it.fecha - sel) }?.let { p ->
                        Box(Modifier.size(8.dp).background(s.color, CircleShape))
                        Text(" ${euros(p.cent)}   ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                Text("Toca la gráfica para ver los valores", style = MaterialTheme.typography.labelSmall, color = colorTexto)
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(alto)
                .pointerInput(series) {
                    detectTapGestures { o ->
                        tocado = fechaEn(o.x, 52.dp.toPx(), size.width - 60.dp.toPx(), minX, maxX, todos)
                    }
                }
                .pointerInput(series) {
                    detectDragGestures(onDragEnd = {}) { c, _ ->
                        tocado = fechaEn(c.position.x, 52.dp.toPx(), size.width - 60.dp.toPx(), minX, maxX, todos)
                    }
                },
        ) {
            val izq = 52.dp.toPx()
            val abajo = 18.dp.toPx()
            val ancho = size.width - izq - 8.dp.toPx()
            val altoUtil = size.height - abajo - 6.dp.toPx()
            fun x(f: Long) = izq + if (maxX == minX) ancho / 2 else ancho * (f - minX).toFloat() / (maxX - minX)
            fun y(c: Long) = 6.dp.toPx() + altoUtil * (1f - (c - minY).toFloat() / (maxY - minY))

            // Rejilla recesiva: 3 líneas con etiqueta
            for (i in 0..2) {
                val v = minY + (maxY - minY) * i / 2
                val yy = y(v)
                drawLine(colorRejilla, Offset(izq, yy), Offset(izq + ancho, yy), strokeWidth = 1f)
                val t = medidor.measure(eurosEje(v), estiloEje)
                drawText(t, topLeft = Offset(izq - t.size.width - 6.dp.toPx(), yy - t.size.height / 2))
            }
            // Fechas: primera y última
            val t1 = medidor.measure(fechaCorta(minX), estiloEje)
            drawText(t1, topLeft = Offset(izq, size.height - t1.size.height))
            if (maxX != minX) {
                val t2 = medidor.measure(fechaCorta(maxX), estiloEje)
                drawText(t2, topLeft = Offset(izq + ancho - t2.size.width, size.height - t2.size.height))
            }

            // Líneas de 2 dp y puntos con aro del color del fondo
            for (s in conDatos) {
                val pts = s.puntos.sortedBy { it.fecha }
                if (pts.size > 1) {
                    val camino = Path()
                    pts.forEachIndexed { i, p -> if (i == 0) camino.moveTo(x(p.fecha), y(p.cent)) else camino.lineTo(x(p.fecha), y(p.cent)) }
                    drawPath(camino, s.color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                val radio = if (pts.size > 40) 0f else 4.dp.toPx()
                pts.forEach { p ->
                    if (radio > 0 || p == pts.last()) {
                        val r = if (radio > 0) radio else 4.dp.toPx()
                        drawCircle(fondo, r + 2.dp.toPx(), Offset(x(p.fecha), y(p.cent)))
                        drawCircle(s.color, r, Offset(x(p.fecha), y(p.cent)))
                    }
                }
            }
            // Línea vertical del punto tocado
            sel?.let { f ->
                val xx = x(todos.minBy { abs(it.fecha - f) }.fecha)
                drawLine(
                    colorTexto, Offset(xx, 0f), Offset(xx, 6.dp.toPx() + altoUtil), strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                )
            }
        }
        Leyenda(conDatos)
    }
}

/** Fecha del punto más cercano a la posición tocada (`izq` y `ancho` en píxeles, como en el dibujo). */
private fun fechaEn(px: Float, izq: Float, ancho: Float, minX: Long, maxX: Long, todos: List<Punto>): Long? {
    if (todos.isEmpty() || ancho <= 0f) return null
    val frac = ((px - izq) / ancho).coerceIn(0f, 1f)
    val f = minX + ((maxX - minX) * frac).toLong()
    return todos.minBy { abs(it.fecha - f) }.fecha
}

/** Leyenda: siempre que hay series, con el último valor de cada una (para que el color nunca vaya solo). */
@Composable
fun Leyenda(series: List<Serie>) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        series.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(14.dp).height(3.dp).background(s.color, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(6.dp))
                Text(
                    s.nombre + (s.puntos.maxByOrNull { it.fecha }?.let { ": ${euros(it.cent)}" } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** Barra horizontal de magnitud (un solo color), con etiqueta y valor en tinta de texto. */
@Composable
fun FilaBarra(etiqueta: String, valor: String, fraccion: Float, color: Color) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(etiqueta, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(valor, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(3.dp))
        Box(Modifier.fillMaxWidth().height(8.dp)) {
            Box(
                Modifier
                    .fillMaxWidth(fraccion.coerceIn(0.01f, 1f))
                    .height(8.dp)
                    .background(color, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)),
            )
        }
    }
}

// ---------------- Filtro de fechas ----------------

enum class Rango(val texto: String, val dias: Int?) {
    MES("1 mes", 30), TRES("3 meses", 91), SEIS("6 meses", 182), ANIO("1 año", 365), TODO("Todo", null), PERSONAL("Fechas…", null)
}

data class FiltroFechas(val rango: Rango = Rango.TRES, val desde: Long? = null, val hasta: Long? = null) {
    /** Intervalo [inicio, fin] en milisegundos. */
    fun intervalo(ahora: Long = System.currentTimeMillis()): Pair<Long, Long> = when (rango) {
        Rango.PERSONAL -> (desde ?: 0L) to ((hasta ?: ahora) + 24L * 3600 * 1000 - 1)
        Rango.TODO -> 0L to Long.MAX_VALUE
        else -> (ahora - rango.dias!! * 24L * 3600 * 1000) to Long.MAX_VALUE
    }

    fun contiene(ms: Long): Boolean = intervalo().let { (a, b) -> ms in a..b }

    val descripcion: String
        get() = if (rango == Rango.PERSONAL && desde != null) "${fechaCorta(desde)} – ${fechaCorta(hasta ?: desde)}" else rango.texto
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorFechas(filtro: FiltroFechas, cambiar: (FiltroFechas) -> Unit) {
    var elegir by remember { mutableStateOf(false) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Rango.entries.forEach { r ->
            item {
                FilterChip(
                    selected = filtro.rango == r,
                    onClick = { if (r == Rango.PERSONAL) elegir = true else cambiar(FiltroFechas(r)) },
                    label = { Text(if (r == Rango.PERSONAL && filtro.rango == r) filtro.descripcion else r.texto) },
                )
            }
        }
    }
    if (elegir) {
        val st = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filtro.desde,
            initialSelectedEndDateMillis = filtro.hasta,
        )
        DatePickerDialog(
            onDismissRequest = { elegir = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        elegir = false
                        st.selectedStartDateMillis?.let { d -> cambiar(FiltroFechas(Rango.PERSONAL, d, st.selectedEndDateMillis ?: d)) }
                    },
                    enabled = st.selectedStartDateMillis != null,
                ) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { elegir = false }) { Text("Cancelar") } },
        ) {
            DateRangePicker(st, modifier = Modifier.height(480.dp), title = { Text("Elige el periodo", Modifier.padding(16.dp)) })
        }
    }
}
