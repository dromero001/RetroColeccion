package es.retrocoleccion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import java.io.File

/**
 * Fotos a pantalla completa: se pasa de una a otra deslizando, se amplían con dos dedos o doble toque
 * y, ampliadas, se pueden mover. Se cierra con la ✕ o con Atrás.
 */
@Composable
fun VisorFotos(fotos: List<String>, inicial: Int, cerrar: () -> Unit) {
    if (fotos.isEmpty()) return
    Dialog(
        onDismissRequest = cerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val pager = rememberPagerState(initialPage = inicial.coerceIn(0, fotos.lastIndex)) { fotos.size }
        // Mientras la foto actual está ampliada no se cambia de foto al deslizar (se mueve la foto).
        var ampliada by remember { mutableStateOf(false) }
        LaunchedEffect(pager.currentPage) { ampliada = false }

        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, userScrollEnabled = !ampliada, modifier = Modifier.fillMaxSize()) { i ->
                FotoAmpliable(
                    ruta = fotos[i],
                    activa = i == pager.currentPage,
                    cambioZoom = { if (i == pager.currentPage) ampliada = it },
                )
            }
            IconButton(
                onClick = cerrar,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50)),
            ) { Icon(Icons.Filled.Close, "Cerrar", tint = Color.White) }
            if (fotos.size > 1) {
                Text(
                    "${pager.currentPage + 1} / ${fotos.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun FotoAmpliable(ruta: String, activa: Boolean, cambioZoom: (Boolean) -> Unit) {
    var escala by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }
    // Al salir de una foto, vuelve a su tamaño normal.
    LaunchedEffect(activa) { if (!activa) { escala = 1f; desplazamiento = Offset.Zero } }

    fun fijar(e: Float, d: Offset) {
        escala = e.coerceIn(1f, 5f)
        desplazamiento = if (escala > 1f) d else Offset.Zero
        cambioZoom(escala > 1f)
    }

    AsyncImage(
        model = File(ruta),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { if (escala > 1f) fijar(1f, Offset.Zero) else fijar(2.5f, Offset.Zero) })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val evento = awaitPointerEvent()
                        val dedos = evento.changes.count { it.pressed }
                        // Con dos dedos se amplía; con uno solo se mueve si ya está ampliada
                        // (si no, el gesto es para pasar de foto).
                        if (dedos >= 2 || escala > 1f) {
                            fijar(escala * evento.calculateZoom(), desplazamiento + evento.calculatePan())
                            evento.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (evento.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                translationX = desplazamiento.x
                translationY = desplazamiento.y
            },
    )
}
