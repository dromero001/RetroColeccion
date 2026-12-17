package es.retrocoleccion

import android.app.Application
import es.retrocoleccion.ai.ReconocedorLocal
import es.retrocoleccion.data.BaseDatos
import es.retrocoleccion.data.Repositorio
import es.retrocoleccion.data.Preferencias
import es.retrocoleccion.data.Valorador
import es.retrocoleccion.precios.FuenteDelSabor
import es.retrocoleccion.precios.FuentePrecios
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class RetroApp : Application() {
    lateinit var repo: Repositorio
        private set
    lateinit var bd: BaseDatos
        private set
    lateinit var valorador: Valorador
        private set
    lateinit var preferencias: Preferencias
        private set
    val reconocedor = ReconocedorLocal()

    /** Fuente automática de precios del sabor compilado; null en la versión pública (precio de mercado a mano). */
    var fuente: FuentePrecios? = null
        private set

    override fun onCreate() {
        super.onCreate()
        bd = BaseDatos.crear(this)
        fuente = FuenteDelSabor.crear(this)
        repo = Repositorio(this, bd, fuente)
        valorador = Valorador(repo) { Notificaciones.mostrar(this, it) }
        preferencias = Preferencias(this)
        // La consulta nocturna solo tiene sentido con una fuente automática de precios.
        if (fuente == null) PreciosNocturnos.cancelar(this) else if (preferencias.nocturno) PreciosNocturnos.programar(this)
        MainScope().launch { runCatching { repo.limpiarFotosHuerfanas() } }
    }
}
