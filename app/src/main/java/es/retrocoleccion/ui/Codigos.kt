package es.retrocoleccion.ui

import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import android.widget.Toast
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import es.retrocoleccion.data.normalizarEan

/** Abre el escáner de códigos de barras de Google (usa la cámara sin pedir permiso a la app). */
fun escanearCodigo(ctx: Context, leido: (String) -> Unit) {
    val opciones = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
        .enableAutoZoom()
        .build()
    GmsBarcodeScanning.getClient(ctx, opciones).startScan()
        .addOnSuccessListener { c -> c.rawValue?.trim()?.takeIf { it.isNotEmpty() }?.let { leido(normalizarEan(it)) } }
        .addOnFailureListener {
            Toast.makeText(
                ctx,
                "No se ha podido abrir el escáner (necesita los servicios de Google Play actualizados): ${it.message}",
                Toast.LENGTH_LONG,
            ).show()
        }
}

/** Campo del código de barras con botón para escanearlo. */
@Composable
fun CampoCodigo(valor: String, cambiar: (String) -> Unit, encontrado: (String) -> Unit) {
    val ctx = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = valor,
            onValueChange = { cambiar(it.filter(Char::isDigit)) },
            label = { Text("Código de barras (EAN)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { escanearCodigo(ctx, encontrado) }) { Icon(Icons.Filled.QrCodeScanner, "Escanear código de barras") }
    }
}
