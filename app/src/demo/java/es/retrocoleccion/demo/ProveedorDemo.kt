package es.retrocoleccion.demo

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import es.retrocoleccion.RetroApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Variante demo: al arrancar la app, si la base de datos está vacía, carga datos de ejemplo inventados.
 * Un ContentProvider se crea antes que `Application.onCreate`, así que la carga se deja para justo después.
 */
class ProveedorDemo : ContentProvider() {
    override fun onCreate(): Boolean {
        val ctx = context ?: return false
        Handler(Looper.getMainLooper()).post {
            val app = ctx.applicationContext as RetroApp
            CoroutineScope(Dispatchers.IO).launch { runCatching { DatosDemo.cargarSiVacia(app) } }
        }
        return true
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<out String>?): Int = 0
}
