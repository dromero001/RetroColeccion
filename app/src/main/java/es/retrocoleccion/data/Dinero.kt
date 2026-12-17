package es.retrocoleccion.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

private val ES = Locale.forLanguageTag("es-ES")

/** Formatea céntimos como "1.234,50 €". */
fun euros(cent: Long?): String {
    if (cent == null) return "—"
    val f = NumberFormat.getCurrencyInstance(ES)
    return f.format(cent / 100.0)
}

/** Igual que [euros] pero con signo + delante de las ganancias. */
fun eurosConSigno(cent: Long?): String {
    if (cent == null) return "—"
    return if (cent > 0) "+" + euros(cent) else euros(cent)
}

/** Acepta "12", "12,5", "12.50", "1.234,56", "12 €"... Devuelve céntimos o null si no es válido. */
fun parsearEuros(texto: String): Long? {
    var t = texto.replace("€", "").replace(" ", "").trim()
    if (t.isEmpty()) return null
    val coma = t.lastIndexOf(',')
    val punto = t.lastIndexOf('.')
    t = when {
        coma >= 0 && punto >= 0 ->
            if (coma > punto) t.replace(".", "").replace(',', '.') else t.replace(",", "")
        coma >= 0 -> t.replace(',', '.')
        // "1.234" con tres decimales tras el punto: separador de miles
        punto >= 0 && t.length - punto - 1 == 3 && t.count { it == '.' } >= 1 -> t.replace(".", "")
        else -> t
    }
    val v = t.toDoubleOrNull() ?: return null
    if (v < 0) return null
    return (v * 100).roundToLong()
}

/** Céntimos → texto para un campo editable ("12,50"). */
fun centAEditable(cent: Long?): String {
    if (cent == null) return ""
    val e = cent / 100
    val c = cent % 100
    return if (c == 0L) "$e" else "$e,${c.toString().padStart(2, '0')}"
}

fun fecha(ms: Long?): String =
    if (ms == null) "—" else SimpleDateFormat("d MMM yyyy", ES).format(Date(ms))

fun fechaHora(ms: Long?): String =
    if (ms == null) "—" else SimpleDateFormat("d MMM yyyy, HH:mm", ES).format(Date(ms))
