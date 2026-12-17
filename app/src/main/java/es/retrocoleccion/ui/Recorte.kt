package es.retrocoleccion.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

private fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}

/**
 * Devuelve una función que abre el escáner de Google: con la cámara detecta los bordes de la caja o
 * del cartucho, hace la foto, la recorta y endereza la perspectiva (se pueden ajustar las esquinas a mano).
 * También permite elegir fotos de la galería y recortarlas igual. Funciona en el móvil, sin internet.
 */
@Composable
fun rememberRecorteAutomatico(fotos: (List<Uri>) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pages
                ?.map { it.imageUri }
                ?.takeIf { it.isNotEmpty() }
                ?.let(fotos)
        }
    }
    return {
        val opciones = GmsDocumentScannerOptions.Builder()
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE) // solo recortar y girar: sin filtros que cambien los colores
            .setGalleryImportAllowed(true)
            .setPageLimit(10)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .build()
        val actividad = ctx.actividad()
        if (actividad == null) {
            Toast.makeText(ctx, "No se ha podido abrir el escáner", Toast.LENGTH_LONG).show()
        } else {
            GmsDocumentScanning.getClient(opciones).getStartScanIntent(actividad)
                .addOnSuccessListener { lanzador.launch(IntentSenderRequest.Builder(it).build()) }
                .addOnFailureListener {
                    Toast.makeText(
                        ctx,
                        "No se ha podido abrir el escáner (necesita los servicios de Google Play actualizados): ${it.message}",
                        Toast.LENGTH_LONG,
                    ).show()
                }
        }
    }
}
