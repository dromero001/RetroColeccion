package es.retrocoleccion.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import es.retrocoleccion.data.Juego
import es.retrocoleccion.ui.app
import kotlinx.coroutines.launch

@Composable
fun DialogoBorrar(j: Juego, cerrar: () -> Unit) {
    val repo = app().repo
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("¿Borrar «${j.titulo}»?") },
        text = { Text("Se borrarán el juego y sus fotos. Justo después podrás pulsar «Deshacer» si te has equivocado.") },
        confirmButton = {
            TextButton(
                onClick = { cerrar(); scope.launch { repo.borrar(j) } },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Borrar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
    )
}

/** Al mantener pulsado un juego en una lista: editarlo o borrarlo. */
@Composable
fun DialogoAcciones(j: Juego, editar: () -> Unit, cerrar: () -> Unit) {
    var confirmarBorrado by remember { mutableStateOf(false) }
    if (confirmarBorrado) {
        DialogoBorrar(j, cerrar)
        return
    }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(j.titulo) },
        text = { Text("¿Qué quieres hacer con este juego?") },
        confirmButton = { TextButton(onClick = { cerrar(); editar() }) { Text("Editar") } },
        dismissButton = {
            Row {
                TextButton(onClick = cerrar) { Text("Cancelar") }
                TextButton(
                    onClick = { confirmarBorrado = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Borrar") }
            }
        },
    )
}
