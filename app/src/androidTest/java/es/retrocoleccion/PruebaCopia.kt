package es.retrocoleccion

import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.retrocoleccion.data.BaseDatos
import es.retrocoleccion.data.Copia
import es.retrocoleccion.data.Deseo
import es.retrocoleccion.data.Juego
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Copia de seguridad: exportar y restaurar en otra carpeta (como en otro móvil) sin perder nada. */
@RunWith(AndroidJUnit4::class)
class PruebaCopia {
    @Test
    fun exportaYRestauraConFotosYRutasCorregidas() = runBlocking<Unit> {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val nombre = "prueba-copia.db"
        ctx.deleteDatabase(nombre)
        val origen = File(ctx.cacheDir, "movilA").apply { deleteRecursively(); File(this, "fotos").mkdirs() }
        val destino = File(ctx.cacheDir, "movilB").apply { deleteRecursively(); mkdirs() }
        val foto = File(origen, "fotos/f1.jpg").apply { writeText("FOTO") }

        var db = Room.databaseBuilder(ctx, BaseDatos::class.java, nombre).build()
        db.juegos().insertar(Juego(titulo = "Pokémon Sol", fotos = listOf(foto.absolutePath), precioCompraCent = 1500))
        db.juegos().insertarDeseo(Deseo(titulo = "Zelda", precioMaxCent = 2000))
        val zip = File(ctx.cacheDir, "copia.zip")
        val n = Copia.exportar(ctx, db, Uri.fromFile(zip), nombreBd = nombre, base = origen)
        assertEquals(2, n) // base de datos + 1 foto

        // Se pierde todo…
        db.juegos().todos().forEach { db.juegos().borrar(it) }
        Copia.restaurar(ctx, db, Uri.fromFile(zip), nombreBd = nombre, base = destino)

        // …y vuelve, con las fotos en la carpeta nueva.
        db = Room.databaseBuilder(ctx, BaseDatos::class.java, nombre).build()
        val juegos = db.juegos().todos()
        assertEquals(1, juegos.size)
        assertEquals("Pokémon Sol", juegos[0].titulo)
        assertEquals(1500L, juegos[0].precioCompraCent)
        val ruta = juegos[0].fotos.single()
        assertTrue(ruta, ruta.startsWith(destino.absolutePath))
        assertEquals("FOTO", File(ruta).readText())
        assertEquals("Zelda", db.juegos().deseosAhora().single().titulo)
        db.close()

        // Un fichero que no es una copia no toca nada.
        val malo = File(ctx.cacheDir, "malo.zip").apply { writeText("no soy un zip") }
        db = Room.databaseBuilder(ctx, BaseDatos::class.java, nombre).build()
        val fallo = runCatching { Copia.restaurar(ctx, db, Uri.fromFile(malo), nombreBd = nombre, base = destino) }.exceptionOrNull()
        assertTrue(fallo != null)
        db = Room.databaseBuilder(ctx, BaseDatos::class.java, nombre).build()
        assertEquals(1, db.juegos().todos().size)
        assertNull(db.juegos().todos().single().codigoBarras)
        db.close()
        ctx.deleteDatabase(nombre)
    }
}
