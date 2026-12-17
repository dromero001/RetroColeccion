package es.retrocoleccion.data

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Cálculos de la pantalla de Estadísticas (sin Android, para poder probarlos). */
object Estadisticas {

    data class Mes(val nombre: String, val gastado: Long, val cobrado: Long, val ganancia: Long)
    data class PorPlataforma(val plataforma: String, val juegos: Int, val valor: Long)

    data class Resultado(
        val enColeccion: Int,
        val valorActual: Long,
        val invertidoActual: Long,
        val aLaVenta: Int,
        val comprados: Int,
        val gastado: Long,
        val vendidos: Int,
        val cobrado: Long,
        val gananciaVentas: Long,
        val meses: List<Mes>,
        val porPlataforma: List<PorPlataforma>,
        val mejoresVentas: List<Juego>,
        val masRevalorizados: List<Juego>,
        val masRaros: List<Juego>,
    )

    private val formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-ES"))

    /**
     * [desde]..[hasta] (milisegundos) filtra compras (por fecha de compra, o de alta si no la hay)
     * y ventas (por fecha de venta). Los datos «ahora mismo» no dependen del periodo.
     */
    fun calcular(juegos: List<Juego>, desde: Long, hasta: Long, zona: ZoneId = ZoneId.systemDefault()): Resultado {
        val coleccion = juegos.filter { !it.vendido }
        val compras = juegos.filter { (it.fechaCompra ?: it.creado) in desde..hasta }
        val ventas = juegos.filter { it.vendido && it.fechaVenta != null && it.fechaVenta in desde..hasta }

        fun mes(ms: Long) = YearMonth.from(Instant.ofEpochMilli(ms).atZone(zona))
        val gastoMes = compras.groupBy { mes(it.fechaCompra ?: it.creado) }.mapValues { (_, l) -> l.sumOf { it.precioCompraCent ?: 0 } }
        val ventaMes = ventas.groupBy { mes(it.fechaVenta!!) }
        val meses = (gastoMes.keys + ventaMes.keys).sorted().map { m ->
            val v = ventaMes[m].orEmpty()
            Mes(
                nombre = formatoMes.format(m).replaceFirstChar { it.uppercase() },
                gastado = gastoMes[m] ?: 0,
                cobrado = v.sumOf { it.precioVentaCent ?: 0 },
                ganancia = v.sumOf { it.gananciaCent ?: 0 },
            )
        }

        return Resultado(
            enColeccion = coleccion.size,
            valorActual = coleccion.sumOf { it.valorColeccionCent },
            invertidoActual = coleccion.sumOf { it.precioCompraCent ?: 0 },
            aLaVenta = coleccion.count { it.aLaVenta },
            comprados = compras.size,
            gastado = compras.sumOf { it.precioCompraCent ?: 0 },
            vendidos = ventas.size,
            cobrado = ventas.sumOf { it.precioVentaCent ?: 0 },
            gananciaVentas = ventas.sumOf { it.gananciaCent ?: 0 },
            meses = meses,
            porPlataforma = coleccion.groupBy { it.plataforma }
                .map { (p, l) -> PorPlataforma(p, l.size, l.sumOf { it.valorColeccionCent }) }
                .sortedByDescending { it.valor },
            mejoresVentas = ventas.sortedByDescending { it.gananciaCent ?: Long.MIN_VALUE }.take(5),
            masRevalorizados = coleccion.filter { it.gananciaPotencialCent != null }
                .sortedByDescending { it.gananciaPotencialCent }.take(5),
            masRaros = coleccion.filter { it.rareza.isNotBlank() }
                .sortedByDescending { it.rareza.substringBefore('/').trim().toIntOrNull() ?: -1 }.take(5),
        )
    }
}
