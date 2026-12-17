package es.retrocoleccion

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.retrocoleccion.ai.ReconocedorLocal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Lee el código de barras de una contraportada de prueba con ML Kit en el dispositivo. */
@RunWith(AndroidJUnit4::class)
class PruebaCodigosDispositivo {
    @Test
    fun leeElEanDeLaFotoYNoInventaCodigos() = runBlocking<Unit> {
        val inst = InstrumentationRegistry.getInstrumentation()
        fun copiar(n: String) = File(inst.targetContext.cacheDir, n).also { f ->
            inst.context.assets.open(n).use { i -> f.outputStream().use { i.copyTo(it) } }
        }.absolutePath
        val r = ReconocedorLocal()
        val leidos = r.leerCodigos(listOf(copiar("contraportada-ean.jpg")))
        Log.i("PRUEBA_EAN", "Leídos: $leidos")
        assertEquals(listOf("0045496472580"), leidos)
        val ninguno = r.leerCodigos(listOf(copiar("pokemon-luna-especial.webp")))
        Log.i("PRUEBA_EAN", "En carátula sin código: $ninguno")
        assertTrue(ninguno.isEmpty())
    }
}
