package es.retrocoleccion.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/** Devuelve una función que guarda fotos en la galería (pidiendo permiso en Android 9 o anterior). */
@Composable
fun rememberGuardarFotos(): (rutas: List<String>, nombre: String) -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendiente by remember { mutableStateOf<Pair<List<String>, String>?>(null) }

    fun guardar(rutas: List<String>, nombre: String) {
        scope.launch {
            val n = Exportar.guardarEnGaleria(ctx, rutas, nombre)
            val texto = if (n > 0) "$n ${if (n == 1) "foto guardada" else "fotos guardadas"} en Imágenes/RetroColeccion"
            else "No se ha podido guardar ninguna foto"
            Toast.makeText(ctx, texto, Toast.LENGTH_LONG).show()
        }
    }

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        val p = pendiente
        pendiente = null
        if (concedido && p != null) guardar(p.first, p.second)
        else Toast.makeText(ctx, "Sin permiso de almacenamiento no se pueden guardar las fotos", Toast.LENGTH_LONG).show()
    }

    return { rutas, nombre ->
        if (Exportar.necesitaPermiso) {
            pendiente = rutas to nombre
            permiso.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else guardar(rutas, nombre)
    }
}
