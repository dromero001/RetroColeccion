package es.retrocoleccion

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.retrocoleccion.ai.ReconocedorLocal
import es.retrocoleccion.precios.Catalogo
import es.retrocoleccion.precios.Ficha
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Lee carátulas con ML Kit en el dispositivo y muestra qué fichas sugiere.
 * Las imágenes de assets/ son SINTÉTICAS (solo texto y formas propias, generadas con PIL) para no incluir arte de
 * terceros: comprueban la cadena ML Kit → sugerencias. La tolerancia a logotipos reales mal leídos se prueba en la JVM
 * con el texto que ML Kit leyó de carátulas reales (PruebaReconocedorTextoReal).
 */
@RunWith(AndroidJUnit4::class)
class PruebaOcrDispositivo {

    @Test
    fun leeCaratulasYSugiereFichas() = runBlocking {
        val inst = InstrumentationRegistry.getInstrumentation()
        val assets = inst.context.assets
        val dir = inst.targetContext.cacheDir
        // Catálogo sintético (solo nombres): slug<TAB>nombre.
        val fichas = assets.open("catalogo_3ds.tsv").bufferedReader().readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { l -> l.split('\t').let { (slug, nombre) -> Ficha(slug, nombre, emptyMap()) } }
        val cat = Catalogo("3ds", 0, fichas)
        val reconocedor = ReconocedorLocal()
        var aciertos = 0
        val casos = listOf("pokemon-ultra-sol", "zelda-ocarina-of-time-3d-cartucho", "pac-man-party-3d", "pokemon-luna-especial")
        for (caso in casos) {
            val f = File(dir, "$caso.webp")
            assets.open("$caso.webp").use { i -> f.outputStream().use { i.copyTo(it) } }
            val t0 = System.currentTimeMillis()
            val lineas = reconocedor.leerFotos(listOf(f.absolutePath))
            val ms = System.currentTimeMillis() - t0
            val sugerencias = ReconocedorLocal.sugerir(lineas, cat, max = 3)
            Log.i("PRUEBA_OCR", "$caso (${ms} ms) leído: " + lineas.joinToString(" | ") { "${it.texto}[${"%.2f".format(it.tamano)}]" })
            Log.i("PRUEBA_OCR", "$caso sugiere: " + sugerencias.joinToString { "${it.ficha.slug}(${"%.2f".format(it.puntuacion)})" })
            if (sugerencias.any { it.ficha.slug == caso }) aciertos++
        }
        Log.i("PRUEBA_OCR", "Aciertos entre las 3 primeras sugerencias: $aciertos de ${casos.size}")
        assertTrue("ML Kit debería leer algo y acertar al menos una carátula", aciertos >= 1)
    }
}
