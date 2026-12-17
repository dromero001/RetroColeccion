package es.retrocoleccion.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Un mismo código de barras puede leerse como UPC-A (12 dígitos) o como EAN-13 con un 0 delante.
 * Se guarda siempre en EAN-13 para que la app reconozca que es el mismo juego.
 */
fun normalizarEan(codigo: String): String {
    val d = codigo.filter(Char::isDigit)
    return if (d.length == 12) "0$d" else d
}

/** Resultado de buscar un código de barras en UPCitemdb. */
sealed class ResultadoCodigo {
    data class Encontrado(val nombres: List<String>) : ResultadoCodigo()
    data object NoEncontrado : ResultadoCodigo()
    data object Limite : ResultadoCodigo()
    data class Error(val mensaje: String) : ResultadoCodigo()
}

/**
 * Base de datos pública de códigos de barras (https://www.upcitemdb.com), modo gratuito sin registro:
 * unas 100 consultas al día. Convierte un EAN en el nombre del producto, que luego se busca en el catálogo de la fuente de precios (o se usa como título).
 * Solo se envía el número del código de barras.
 */
object Upcitemdb {
    suspend fun buscar(ean: String): ResultadoCodigo = withContext(Dispatchers.IO) {
        try {
            val c = URL("https://api.upcitemdb.com/prod/trial/lookup?upc=$ean").openConnection() as HttpURLConnection
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", "RetroColeccion/1.0 (app personal para Android)")
            when (c.responseCode) {
                200 -> leer(c.inputStream.bufferedReader().use { it.readText() })
                404 -> ResultadoCodigo.NoEncontrado
                429 -> ResultadoCodigo.Limite
                else -> {
                    val cuerpo = c.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    if ("TOO_FAST" in cuerpo || "EXCEED" in cuerpo) ResultadoCodigo.Limite
                    else if ("INVALID" in cuerpo || "NOT_FOUND" in cuerpo) ResultadoCodigo.NoEncontrado
                    else ResultadoCodigo.Error("respuesta ${c.responseCode}")
                }
            }.also { c.disconnect() }
        } catch (e: Exception) {
            ResultadoCodigo.Error(e.message ?: e.javaClass.simpleName)
        }
    }

    /** Lee la respuesta: {"code":"OK","total":1,"items":[{"ean":"…","title":"…",…}]} */
    fun leer(json: String): ResultadoCodigo {
        val o = JSONObject(json)
        val code = o.optString("code")
        if (code == "TOO_FAST" || code.startsWith("EXCEED")) return ResultadoCodigo.Limite
        val items = o.optJSONArray("items") ?: return ResultadoCodigo.NoEncontrado
        val nombres = (0 until items.length())
            .mapNotNull { items.optJSONObject(it)?.optString("title")?.trim()?.takeIf { t -> t.isNotEmpty() } }
            .distinct()
        return if (nombres.isEmpty()) ResultadoCodigo.NoEncontrado else ResultadoCodigo.Encontrado(nombres)
    }
}
