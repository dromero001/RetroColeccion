package es.retrocoleccion.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import es.retrocoleccion.data.normalizarEan
import es.retrocoleccion.precios.Catalogo
import es.retrocoleccion.precios.Ficha
import es.retrocoleccion.precios.Busqueda
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Una línea de texto leída en una foto. `tamano` = altura de la letra respecto a la más grande de esa foto (0..1). */
data class LineaLeida(val texto: String, val tamano: Double)

data class Sugerencia(val ficha: Ficha, val puntuacion: Double)

/**
 * Reconoce el juego en el propio móvil, sin internet: lee el texto de las fotos con ML Kit
 * (modelo incluido en la app) y lo compara con los títulos del catálogo de la plataforma (fuente de precios).
 */
class ReconocedorLocal {

    private val lector by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val lectorCodigos by lazy {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                .build()
        )
    }

    /** Códigos de barras (EAN/UPC) que aparecen en las fotos, sin repetir. */
    suspend fun leerCodigos(fotos: List<String>): List<String> = withContext(Dispatchers.Default) {
        fotos.flatMap { ruta ->
            val bmp = cargarFoto(ruta) ?: return@flatMap emptyList()
            runCatching {
                suspendCancellableCoroutine<List<Barcode>> { cont ->
                    lectorCodigos.process(InputImage.fromBitmap(bmp, 0))
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resumeWithException(it) }
                }
            }.getOrDefault(emptyList())
                .mapNotNull { it.rawValue?.trim()?.takeIf { v -> v.length >= 8 && v.all(Char::isDigit) } }
                .map { normalizarEan(it) }
        }.distinct()
    }

    /** Lee el texto de todas las fotos. */
    suspend fun leerFotos(fotos: List<String>): List<LineaLeida> = withContext(Dispatchers.Default) {
        fotos.flatMap { ruta ->
            val bmp = cargarFoto(ruta) ?: return@flatMap emptyList()
            val texto = suspendCancellableCoroutine { cont ->
                lector.process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }
            val lineas = texto.textBlocks.flatMap { it.lines }
                .mapNotNull { l -> l.boundingBox?.let { caja -> l.text to minOf(caja.height(), caja.width()).toDouble() } }
            val maxima = lineas.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: return@flatMap emptyList()
            lineas.map { (t, alto) -> LineaLeida(t, alto / maxima) }
        }
    }

    /** Reduce la foto (el texto se lee bien a ~1600 px) y aplica la rotación de la cámara. */
    private fun cargarFoto(ruta: String): Bitmap? {
        if (!File(ruta).exists()) return null
        val op = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(ruta, op)
        var muestreo = 1
        while (maxOf(op.outWidth, op.outHeight) / (muestreo * 2) >= 1600) muestreo *= 2
        var bmp = BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = muestreo }) ?: return null
        val giro = when (ExifInterface(ruta).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (giro != 0f) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(giro) }, true)
        return bmp
    }

    companion object {
        /** Palabras que salen en casi todas las carátulas y no ayudan a distinguir el juego. */
        private val RUIDO = setOf(
            "nintendo", "3ds", "2ds", "ds", "switch", "wii", "playstation", "ps1", "ps2", "ps3", "ps4", "ps5",
            "psp", "xbox", "sega", "game", "boy", "advance", "color", "pegi", "only", "for", "solo", "para",
            "the", "of", "and", "a", "el", "la", "los", "las", "de", "del", "y", "en", "3d",
        )

        private fun palabras(s: String) = Busqueda.normalizar(s).split(' ').filter { it.length > 1 || it.all(Char::isDigit) }

        /**
         * Puntúa cada juego del catálogo según el texto leído y devuelve los más probables.
         *
         * - Cada palabra del título del catálogo que aparece en las fotos suma según el tamaño de letra
         *   con que aparece (el título de la portada pesa más que el texto pequeño de la contraportada)
         *   y lo bien que se ha leído; cada palabra del título que no aparece resta.
         *   Así «Pokémon Ultra Sol» gana a «Pokémon Sol» si en la foto pone «Ultra», y al revés si no.
         * - Se premia que el título completo aparezca en una misma línea, o seguido en el texto grande.
         */
        fun sugerir(lineas: List<LineaLeida>, catalogo: Catalogo, max: Int = 10): List<Sugerencia> {
            if (lineas.isEmpty()) return emptyList()
            val pesoPalabra = HashMap<String, Double>()
            for (l in lineas) for (p in palabras(l.texto)) {
                pesoPalabra[p] = maxOf(pesoPalabra[p] ?: 0.0, 0.35 + 0.65 * l.tamano)
            }
            val grandes = lineas.filter { it.tamano > 0.25 }
            val lineasNorm = grandes.map { Busqueda.normalizar(it.texto) }.filter { it.length >= 3 }
            // Texto grande seguido y sin espacios, para ver si el título completo aparece tal cual.
            val seguido = grandes.joinToString("") { Busqueda.normalizar(it.texto).replace(" ", "") }

            val memo = HashMap<String, Double>()
            return catalogo.fichas.mapNotNull { f ->
                val todas = palabras(f.nombre)
                val utiles = todas.filter { it !in RUIDO }.ifEmpty { todas }
                if (utiles.isEmpty()) return@mapNotNull null
                val pesos = utiles.map { p -> memo.getOrPut(p) { pesoDe(p, pesoPalabra) } }
                val encontradas = pesos.count { it > 0 }
                if (pesos.maxOrNull()!! < 0.45) return@mapNotNull null
                val faltan = utiles.size - encontradas
                val nombre = Busqueda.normalizar(f.nombre)
                val mejorLinea = lineasNorm.maxOfOrNull { Busqueda.parecido(it, nombre) } ?: 0.0
                val compacto = nombre.replace(" ", "")
                val completo = if (compacto.length >= 4 && seguido.contains(compacto)) 0.3 else 0.0
                // Suman las palabras encontradas y restan las del título que no aparecen.
                val puntos = pesos.sum() - 0.5 * faltan + 0.5 * mejorLinea + completo
                Sugerencia(f, puntos)
            }
                .filter { it.puntuacion > 0.6 }
                .sortedByDescending { it.puntuacion }
                .take(max)
        }

        /**
         * Peso de una palabra del título en el texto leído: el de la palabra leída que más se le parece,
         * multiplicado por cuánto se parece. Tolera los errores típicos al leer logotipos
         * («ELDA» → «zelda», «LUNAR» → «luna») y palabras juntas («wLTRASUNN» → «ultra»).
         */
        private fun pesoDe(palabra: String, leidas: Map<String, Double>): Double {
            leidas[palabra]?.let { return it }
            if (palabra.length < 3 || palabra.all(Char::isDigit)) return 0.0
            var mejor = 0.0
            for ((leida, peso) in leidas) {
                val sim = parecidoPalabra(palabra, leida)
                if (sim >= umbral(palabra)) mejor = maxOf(mejor, peso * sim)
            }
            return mejor
        }

        private fun umbral(palabra: String) = when {
            palabra.length <= 4 -> 0.74
            palabra.length <= 6 -> 0.65
            else -> 0.55
        }

        /** 0..1: lo bien que `palabra` encaja en `leida` (entera o en un trozo de largo parecido). */
        fun parecidoPalabra(palabra: String, leida: String): Double {
            if (leida.isEmpty() || leida.all(Char::isDigit)) return 0.0
            val n = palabra.length
            var mejor = 1.0 - distancia(palabra, leida).toDouble() / maxOf(n, leida.length)
            if (leida.length > n + 1) {
                for (largo in (n - 1)..(n + 1)) {
                    if (largo < 3 || largo > leida.length) continue
                    // Solo trozos al principio o al final (las palabras juntas de un logotipo).
                    for (trozo in listOf(leida.substring(0, largo), leida.substring(leida.length - largo))) {
                        val sim = (1.0 - distancia(palabra, trozo).toDouble() / maxOf(n, largo)) * 0.92
                        if (sim > mejor) mejor = sim
                    }
                }
            }
            return mejor
        }

        /** Distancia de edición (Levenshtein). */
        private fun distancia(a: String, b: String): Int {
            var prev = IntArray(b.length + 1) { it }
            var cur = IntArray(b.length + 1)
            for (i in 1..a.length) {
                cur[0] = i
                for (j in 1..b.length) {
                    val c = if (a[i - 1] == b[j - 1]) 0 else 1
                    cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + c)
                }
                val t = prev; prev = cur; cur = t
            }
            return prev[b.length]
        }

        /**
         * true si la primera sugerencia destaca lo bastante como para elegirla sin preguntar:
         * buena puntuación y clara ventaja sobre la segunda (si no, se muestran las opciones).
         */
        fun claro(s: List<Sugerencia>): Boolean {
            val primera = s.firstOrNull() ?: return false
            val segunda = s.getOrNull(1)?.puntuacion ?: 0.0
            return primera.puntuacion >= 1.2 && primera.puntuacion - segunda >= 0.3
        }

        /** Texto para el título si no hay catálogo: la línea de letra más grande que parezca un nombre. */
        fun tituloProbable(lineas: List<LineaLeida>): String? =
            lineas.filter { l -> palabras(l.texto).any { it !in RUIDO && it.length > 2 } }
                .maxByOrNull { it.tamano }?.texto?.trim()
    }
}
