package es.retrocoleccion.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Normalizer

/** Guardar fotos en la galería, compartirlas y abrir Wallapop / Vinted. */
object Exportar {

    data class Tienda(val nombre: String, val paquete: String, val webPublicar: String)

    val WALLAPOP = Tienda("Wallapop", "com.wallapop", "https://es.wallapop.com/app/catalog/upload")
    val VINTED = Tienda("Vinted", "fr.vinted", "https://www.vinted.es/items/new")

    /** En Android 9 o anterior hace falta el permiso de almacenamiento para guardar en la galería. */
    val necesitaPermiso get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    /** Copia las fotos a Imágenes/RetroColeccion. Devuelve cuántas se han guardado. */
    suspend fun guardarEnGaleria(ctx: Context, rutas: List<String>, nombre: String): Int = withContext(Dispatchers.IO) {
        val base = Normalizer.normalize(nombre, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(40).ifEmpty { "juego" }
        var guardadas = 0
        rutas.forEachIndexed { i, ruta ->
            val origen = File(ruta)
            if (!origen.exists()) return@forEachIndexed
            val fichero = "${base}_${System.currentTimeMillis()}_${i + 1}.jpg"
            val ok = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val valores = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fichero)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/RetroColeccion")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val cr = ctx.contentResolver
                    val uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores)!!
                    cr.openOutputStream(uri)!!.use { out -> origen.inputStream().use { it.copyTo(out) } }
                    valores.clear()
                    valores.put(MediaStore.Images.Media.IS_PENDING, 0)
                    cr.update(uri, valores, null, null)
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "RetroColeccion")
                    dir.mkdirs()
                    val destino = File(dir, fichero)
                    origen.copyTo(destino, overwrite = true)
                    @Suppress("DEPRECATION")
                    ctx.sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(destino)))
                }
            }.isSuccess
            if (ok) guardadas++
        }
        guardadas
    }

    fun copiar(ctx: Context, etiqueta: String, texto: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(etiqueta, texto))
    }

    /**
     * Comparte fotos y texto. Con [tienda] se intenta enviar directamente a esa app; si no está instalada
     * o no acepta fotos compartidas, se abre el selector normal de Android.
     */
    fun compartir(ctx: Context, rutas: List<String>, texto: String, tienda: Tienda? = null) {
        val uris = ArrayList(rutas.filter { File(it).exists() }.map {
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.fotos", File(it))
        })
        val intent = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
            type = if (uris.isEmpty()) "text/plain" else "image/jpeg"
            if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris[0])
            else if (uris.size > 1) putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_TEXT, texto)
            if (uris.isNotEmpty()) {
                clipData = ClipData.newUri(ctx.contentResolver, "fotos", uris[0]).apply {
                    uris.drop(1).forEach { addItem(ClipData.Item(it)) }
                }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (tienda != null) {
            try {
                ctx.startActivity(Intent(intent).setPackage(tienda.paquete).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
                // La app no está instalada o no acepta fotos compartidas: selector normal.
            }
        }
        ctx.startActivity(Intent.createChooser(intent, "Compartir fotos y texto").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun estaInstalada(ctx: Context, tienda: Tienda) =
        ctx.packageManager.getLaunchIntentForPackage(tienda.paquete) != null

    /** Abre la app de la tienda o, si no está instalada, su página para publicar en el navegador. */
    fun abrir(ctx: Context, tienda: Tienda) {
        val app = ctx.packageManager.getLaunchIntentForPackage(tienda.paquete)
        ctx.startActivity((app ?: Intent(Intent.ACTION_VIEW, Uri.parse(tienda.webPublicar))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
