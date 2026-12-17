package es.retrocoleccion.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoValoracion(
    val enCurso: Boolean = false,
    val mensaje: String = "",
    val fraccion: Float = 0f,
    val resultado: ResultadoValoracion? = null,
    val error: String? = null,
)

/** Ejecuta la valoración fuera de las pantallas, para que siga aunque cambies de pestaña. */
class Valorador(private val repo: Repositorio, private val avisar: (List<AvisoPrecio>) -> Unit = {}) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _estado = MutableStateFlow(EstadoValoracion())
    val estado: StateFlow<EstadoValoracion> = _estado.asStateFlow()

    fun valorar() {
        if (_estado.value.enCurso) return
        _estado.value = EstadoValoracion(enCurso = true, mensaje = repo.fuente?.let { "Conectando con ${it.nombre}…" } ?: "Calculando…")
        scope.launch {
            try {
                val r = repo.valorarColeccion { m, f -> _estado.update { it.copy(mensaje = m, fraccion = f) } }
                _estado.value = EstadoValoracion(resultado = r)
                avisar(r.avisos)
            } catch (e: Exception) {
                _estado.value = EstadoValoracion(
                    error = "No se ha podido consultar ${repo.fuente?.nombre ?: "los precios"}. Comprueba tu conexión a internet.\n\n" +
                        "Detalle: ${e.message ?: e.javaClass.simpleName}"
                )
            }
        }
    }

    fun descartarAviso() = _estado.update { it.copy(resultado = null, error = null) }
}
