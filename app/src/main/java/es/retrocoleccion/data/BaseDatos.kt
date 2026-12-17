package es.retrocoleccion.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

class Conversores {
    @TypeConverter
    fun listaATexto(lista: List<String>): String = JSONArray(lista).toString()

    @TypeConverter
    fun textoALista(texto: String): List<String> {
        val arr = JSONArray(texto)
        return List(arr.length()) { arr.getString(it) }
    }

    @TypeConverter
    fun estadoATexto(e: Estado): String = e.clave

    @TypeConverter
    fun textoAEstado(t: String): Estado = Estado.deClave(t) ?: Estado.COMPLETO

    @TypeConverter
    fun tipoATexto(t: Tipo): String = t.clave

    @TypeConverter
    fun textoATipo(t: String): Tipo = Tipo.deClave(t)
}

@Dao
interface JuegoDao {
    @Query("SELECT * FROM juegos WHERE vendido = 0 ORDER BY titulo COLLATE NOCASE")
    fun coleccion(): Flow<List<Juego>>

    @Query("SELECT * FROM juegos WHERE vendido = 0")
    suspend fun coleccionAhora(): List<Juego>

    @Query("SELECT * FROM juegos")
    suspend fun todos(): List<Juego>

    @Query("SELECT * FROM juegos WHERE vendido = 1 ORDER BY fechaVenta DESC")
    fun vendidos(): Flow<List<Juego>>

    @Query("SELECT * FROM juegos WHERE id = :id")
    fun observar(id: Long): Flow<Juego?>

    @Query("SELECT * FROM juegos WHERE id = :id")
    suspend fun obtener(id: Long): Juego?

    @Insert
    suspend fun insertar(j: Juego): Long

    @Update
    suspend fun actualizar(j: Juego)

    @Delete
    suspend fun borrar(j: Juego)

    @Insert
    suspend fun insertarValoracion(v: Valoracion)

    @Query("SELECT * FROM valoraciones ORDER BY fecha DESC")
    fun valoraciones(): Flow<List<Valoracion>>

    @Query("SELECT * FROM juegos")
    fun todosFlow(): Flow<List<Juego>>

    @Query("SELECT * FROM juegos WHERE codigoBarras = :ean")
    suspend fun porCodigo(ean: String): List<Juego>

    @Query("SELECT origenCompra FROM juegos WHERE origenCompra IS NOT NULL")
    suspend fun origenesImportados(): List<String>

    // ---- Historial de precios ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarPrecio(p: PrecioHistorico)

    @Query("SELECT * FROM precios WHERE plataforma = :plataforma AND slug = :slug AND estado = :estado ORDER BY dia")
    fun historial(plataforma: String, slug: String, estado: String): Flow<List<PrecioHistorico>>

    // ---- Deseos ----
    @Query("SELECT * FROM deseos ORDER BY titulo COLLATE NOCASE")
    fun deseos(): Flow<List<Deseo>>

    @Query("SELECT * FROM deseos")
    suspend fun deseosAhora(): List<Deseo>

    @Query("SELECT * FROM deseos WHERE id = :id")
    suspend fun deseo(id: Long): Deseo?

    @Insert
    suspend fun insertarDeseo(d: Deseo): Long

    @Update
    suspend fun actualizarDeseo(d: Deseo)

    @Delete
    suspend fun borrarDeseo(d: Deseo)

    // ---- Códigos de barras conocidos ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarCodigo(c: CodigoBarras)

    @Query("SELECT * FROM codigos WHERE ean = :ean")
    suspend fun codigo(ean: String): CodigoBarras?
}

@Database(
    entities = [Juego::class, Valoracion::class, PrecioHistorico::class, Deseo::class, CodigoBarras::class],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Conversores::class)
abstract class BaseDatos : RoomDatabase() {
    abstract fun juegos(): JuegoDao

    companion object {
        const val NOMBRE = "coleccion.db"

        fun crear(context: Context): BaseDatos =
            Room.databaseBuilder(context, BaseDatos::class.java, NOMBRE)
                .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
                .build()

        /**
         * v1 → v2 sin perder datos: nuevas columnas de la ficha y la venta, y tablas de historial de
         * precios, lista de deseos y códigos de barras.
         */
        val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columnas = listOf(
                    "`region` TEXT NOT NULL DEFAULT 'PAL España'",
                    "`edicion` TEXT NOT NULL DEFAULT ''",
                    "`tieneCaja` INTEGER NOT NULL DEFAULT 1",
                    "`tieneManual` INTEGER NOT NULL DEFAULT 1",
                    "`tieneCartucho` INTEGER NOT NULL DEFAULT 1",
                    "`extras` TEXT NOT NULL DEFAULT ''",
                    "`etiquetas` TEXT NOT NULL DEFAULT ''",
                    "`codigoBarras` TEXT",
                    "`gastosVentaCent` INTEGER",
                    "`aLaVenta` INTEGER NOT NULL DEFAULT 0",
                    "`precioAnuncioCent` INTEGER",
                    "`alertaPrecioCent` INTEGER",
                    "`alertaAvisadaCent` INTEGER",
                )
                columnas.forEach { db.execSQL("ALTER TABLE `juegos` ADD COLUMN $it") }
                // Los que estaban como «suelto» son solo cartucho.
                db.execSQL("UPDATE `juegos` SET `tieneCaja` = 0, `tieneManual` = 0 WHERE `estado` = 'suelto'")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `precios` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`plataforma` TEXT NOT NULL, `slug` TEXT NOT NULL, `estado` TEXT NOT NULL, `dia` INTEGER NOT NULL, " +
                        "`fecha` INTEGER NOT NULL, `cent` INTEGER NOT NULL, `estimado` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_precios_plataforma_slug_estado_dia` " +
                        "ON `precios` (`plataforma`, `slug`, `estado`, `dia`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `deseos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`titulo` TEXT NOT NULL, `plataforma` TEXT NOT NULL, `slugRetroIndex` TEXT, `estado` TEXT NOT NULL, " +
                        "`precioMaxCent` INTEGER, `valorCent` INTEGER, `valorEstimado` INTEGER NOT NULL, `valorFecha` INTEGER, " +
                        "`caratula` TEXT, `rareza` TEXT NOT NULL, `notas` TEXT NOT NULL, `creado` INTEGER NOT NULL, `avisadoCent` INTEGER)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `codigos` (`ean` TEXT NOT NULL, `plataforma` TEXT NOT NULL, " +
                        "`slug` TEXT NOT NULL, `titulo` TEXT NOT NULL, PRIMARY KEY(`ean`))"
                )
                // El último precio ya consultado de cada juego es el primer punto de su historial.
                db.execSQL(
                    "INSERT OR REPLACE INTO `precios` (`plataforma`, `slug`, `estado`, `dia`, `fecha`, `cent`, `estimado`) " +
                        "SELECT `plataforma`, `slugRetroIndex`, `estado`, `valorFecha` / 86400000, `valorFecha`, `valorCent`, `valorEstimado` " +
                        "FROM `juegos` WHERE `slugRetroIndex` IS NOT NULL AND `valorCent` IS NOT NULL AND `valorFecha` IS NOT NULL"
                )
            }
        }

        /**
         * v2 → v3 sin perder datos: tipo de artículo (juego, consola o periférico; lo que había son juegos), datos de
         * consolas y periféricos, e identificador de la compra importada.
         */
        val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf(
                    "`tipo` TEXT NOT NULL DEFAULT 'juego'",
                    "`modelo` TEXT NOT NULL DEFAULT ''",
                    "`color` TEXT NOT NULL DEFAULT ''",
                    "`numeroSerie` TEXT NOT NULL DEFAULT ''",
                    "`origenCompra` TEXT",
                ).forEach { db.execSQL("ALTER TABLE `juegos` ADD COLUMN $it") }
            }
        }
    }
}
