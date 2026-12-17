package es.retrocoleccion

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.retrocoleccion.data.BaseDatos
import es.retrocoleccion.data.Estado
import es.retrocoleccion.data.Tipo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Abre una base de datos con el esquema de la versión 1 y comprueba que migra (v1 → v2 → v3) sin perder datos. */
@RunWith(AndroidJUnit4::class)
class PruebaMigracion {

    @Test
    fun migraDeV1aV3SinPerderDatos() = runBlocking<Unit> {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val nombre = "prueba-migracion.db"
        ctx.deleteDatabase(nombre)

        // Esquema exacto de la versión 1
        val v1 = SQLiteDatabase.openOrCreateDatabase(ctx.getDatabasePath(nombre), null)
        v1.execSQL("CREATE TABLE IF NOT EXISTS `juegos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `titulo` TEXT NOT NULL, `plataforma` TEXT NOT NULL, `slugRetroIndex` TEXT, `estado` TEXT NOT NULL, `fotos` TEXT NOT NULL, `precioCompraCent` INTEGER, `fechaCompra` INTEGER, `notas` TEXT NOT NULL, `genero` TEXT NOT NULL, `lanzamiento` TEXT NOT NULL, `descripcion` TEXT NOT NULL, `rareza` TEXT NOT NULL, `caratula` TEXT, `creado` INTEGER NOT NULL, `vendido` INTEGER NOT NULL, `precioVentaCent` INTEGER, `fechaVenta` INTEGER, `valorCent` INTEGER, `valorEstimado` INTEGER NOT NULL, `valorFecha` INTEGER)")
        v1.execSQL("CREATE TABLE IF NOT EXISTS `valoraciones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fecha` INTEGER NOT NULL, `totalCent` INTEGER NOT NULL, `invertidoCent` INTEGER NOT NULL, `juegosConPrecio` INTEGER NOT NULL, `juegosSinPrecio` INTEGER NOT NULL)")
        v1.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        v1.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'fb7e6aa67c174101c634bb6920f6bab5')")
        v1.execSQL(
            "INSERT INTO juegos (id, titulo, plataforma, slugRetroIndex, estado, fotos, precioCompraCent, fechaCompra, notas, genero, lanzamiento, descripcion, rareza, caratula, creado, vendido, precioVentaCent, fechaVenta, valorCent, valorEstimado, valorFecha) VALUES " +
                "(1, 'Pokémon Sol', '3ds', 'pokemon-sol', 'completo', '[\"/a.jpg\",\"/b.jpg\",\"/c.jpg\"]', 1500, 1700000000000, 'nota', 'RPG', '2016', 'desc', '2/10', '/car.img', 1700000000000, 0, NULL, NULL, 2130, 0, 1764720000000)," +
                "(2, 'Zelda', '3ds', NULL, 'suelto', '[]', 900, NULL, '', '', '', '', '', NULL, 1700000000000, 1, 2500, 1764000000000, NULL, 0, NULL)"
        )
        v1.execSQL("INSERT INTO valoraciones (fecha, totalCent, invertidoCent, juegosConPrecio, juegosSinPrecio) VALUES (1764720000000, 2130, 2400, 1, 1)")
        v1.version = 1
        v1.close()

        val db = Room.databaseBuilder(ctx, BaseDatos::class.java, nombre)
            .addMigrations(BaseDatos.MIGRACION_1_2, BaseDatos.MIGRACION_2_3).build()
        val dao = db.juegos()
        val sol = dao.obtener(1)!!
        assertEquals("Pokémon Sol", sol.titulo)
        assertEquals(listOf("/a.jpg", "/b.jpg", "/c.jpg"), sol.fotos)
        assertEquals(1500L, sol.precioCompraCent)
        assertEquals(2130L, sol.valorCent)
        assertEquals(Estado.COMPLETO, sol.estado)
        assertEquals("PAL España", sol.region)
        assertTrue(sol.tieneCaja && sol.tieneManual && sol.tieneCartucho)
        assertFalse(sol.aLaVenta)
        assertNull(sol.gastosVentaCent)
        // v3: lo que había son juegos, sin datos de consola ni origen de compra
        assertEquals(Tipo.JUEGO, sol.tipo)
        assertEquals("", sol.modelo)
        assertNull(sol.origenCompra)

        val zelda = dao.obtener(2)!!
        assertTrue(zelda.vendido)
        assertEquals(2500L, zelda.precioVentaCent)
        assertEquals(1600L, zelda.gananciaCent)
        assertFalse(zelda.tieneCaja || zelda.tieneManual)
        assertTrue(zelda.tieneCartucho)

        assertEquals(1, dao.valoraciones().first().size)
        val historial = dao.historial("3ds", "pokemon-sol", "completo").first()
        assertEquals(1, historial.size)
        assertEquals(2130L, historial[0].cent)
        assertTrue(dao.deseosAhora().isEmpty())
        db.close()
        ctx.deleteDatabase(nombre)
    }
}
