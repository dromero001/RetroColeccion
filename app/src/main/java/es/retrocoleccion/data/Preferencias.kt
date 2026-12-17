package es.retrocoleccion.data

import android.content.Context

/** Ajustes sencillos guardados en el móvil. */
class Preferencias(context: Context) {
    private val p = context.getSharedPreferences("preferencias", Context.MODE_PRIVATE)

    var nocturno: Boolean
        get() = p.getBoolean("nocturno", true)
        set(v) = p.edit().putBoolean("nocturno", v).apply()

    var ultimaNocturna: Long
        get() = p.getLong("ultima_nocturna", 0)
        set(v) = p.edit().putLong("ultima_nocturna", v).apply()

    var resultadoNocturna: String
        get() = p.getString("resultado_nocturna", "").orEmpty()
        set(v) = p.edit().putString("resultado_nocturna", v).apply()

    var ultimaCopia: Long
        get() = p.getLong("ultima_copia", 0)
        set(v) = p.edit().putLong("ultima_copia", v).apply()

    /** La guía de la primera vez ya se ha visto (o se ha saltado). Se puede repetir desde Ayuda o Ajustes. */
    var guiaVista: Boolean
        get() = p.getBoolean("guia_vista", false)
        set(v) = p.edit().putBoolean("guia_vista", v).apply()

    var permisoNotificacionesPedido: Boolean
        get() = p.getBoolean("permiso_notif", false)
        set(v) = p.edit().putBoolean("permiso_notif", v).apply()
}
