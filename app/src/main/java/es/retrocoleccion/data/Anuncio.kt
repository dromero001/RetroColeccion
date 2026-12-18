package es.retrocoleccion.data

/** Texto de un anuncio para Wallapop o Vinted, generado a partir de la ficha del juego. */
data class Anuncio(val titulo: String, val descripcion: String, val precioCent: Long?)

object Anuncios {
    /** Wallapop corta los títulos largos; 50 caracteres es un límite seguro para ambas. */
    const val MAX_TITULO = 50

    fun generar(j: Juego): Anuncio {
        val plataforma = Plataformas.nombre(j.plataforma)
        val estadoTitulo = when (j.estado) {
            Estado.SUELTO -> "solo cartucho"
            Estado.COMPLETO -> "completo"
            Estado.PRECINTADO -> "precintado"
        }
        val titulo = recortar("${j.titulo} - $plataforma $estadoTitulo")

        val estadoTexto = when (j.estado) {
            Estado.SUELTO -> "Solo el cartucho (sin caja ni instrucciones). Probado y funcionando."
            Estado.COMPLETO -> "Completo: con caja e instrucciones. Probado y funcionando."
            Estado.PRECINTADO -> "Precintado, sin abrir."
        }
        val descripcion = buildString {
            appendLine("Vendo ${j.titulo} para $plataforma.")
            appendLine()
            appendLine("• Estado: $estadoTexto")
            if (j.estado != Estado.PRECINTADO) appendLine("• Incluye: ${j.contenido.lowercase()}" + if (j.extras.isNotBlank()) " + ${j.extras}" else "")
            appendLine("• Región: ${regionDe(j.region)?.conCodigo() ?: j.region}" + if (j.edicion.isNotBlank()) " · Edición ${j.edicion}" else "")
            if (j.lanzamiento.isNotBlank()) appendLine("• Lanzamiento: ${j.lanzamiento}")
            if (j.genero.isNotBlank()) appendLine("• Género: ${j.genero}")
            appendLine("• Las fotos son del juego que envío.")
            appendLine()
            appendLine("Envío disponible. Si tienes dudas, pregunta sin compromiso.")
            appendLine()
            append(etiquetas(j))
        }.trim()

        return Anuncio(titulo, descripcion, j.precioAnuncioCent ?: j.valorCent)
    }

    private fun recortar(t: String) = if (t.length <= MAX_TITULO) t else t.take(MAX_TITULO - 1).trimEnd() + "…"

    private fun etiquetas(j: Juego): String {
        val extra = when (j.plataforma) {
            "3ds", "ds", "2ds" -> listOf("nintendo", "nintendo${j.plataforma}")
            "switch", "switch2", "wii", "wiiu", "gamecube", "n64", "snes", "nes", "gb", "gbc", "gba", "fds" -> listOf("nintendo")
            "ps1", "ps2", "ps3", "ps4", "ps5", "psp", "vita" -> listOf("playstation", "sony")
            "xbox", "xbox360", "xboxone", "xboxseries" -> listOf("xbox", "microsoft")
            "megadrive", "megacd", "mastersystem", "gamegear", "saturn", "dreamcast" -> listOf("sega")
            else -> emptyList()
        }
        return (listOf(j.plataforma) + extra + listOf("videojuegos", "retro", "coleccionismo"))
            .distinct().joinToString(" ") { "#$it" }
    }
}
