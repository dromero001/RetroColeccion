package es.retrocoleccion.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color
import es.retrocoleccion.R

/** Iconos de la app que se pueden elegir en Ajustes (cada uno es un activity-alias del manifiesto). */
object Iconos {
    data class Icono(val alias: String, val nombre: String, val dibujo: Int, val fondo: Color)

    val todos = listOf(
        Icono("IconoDoble", "Doble pantalla", R.drawable.ic_fg_doble, Color(0xFFC62828)),
        Icono("IconoPortatil", "Portátil clásica", R.drawable.ic_fg_portatil, Color(0xFF2E4057)),
        Icono("IconoCartucho", "Cartucho", R.drawable.ic_fg_cartucho, Color(0xFF3949AB)),
        Icono("IconoMando", "Mando", R.drawable.ic_fg_mando, Color(0xFFF9A825)),
    )

    private fun componente(ctx: Context, alias: String) = ComponentName(ctx.packageName, "${ctx.packageName}.$alias")

    fun actual(ctx: Context): String {
        val pm = ctx.packageManager
        return todos.firstOrNull { i ->
            when (pm.getComponentEnabledSetting(componente(ctx, i.alias))) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> i == todos.first() // el activo por defecto
                else -> false
            }
        }?.alias ?: todos.first().alias
    }

    /** Activa el icono elegido y desactiva los demás. El launcher puede tardar unos segundos en cambiarlo. */
    fun cambiar(ctx: Context, alias: String) {
        val pm = ctx.packageManager
        // Primero se activa el nuevo, para que nunca se quede la app sin icono.
        pm.setComponentEnabledSetting(
            componente(ctx, alias), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP,
        )
        todos.filter { it.alias != alias }.forEach {
            pm.setComponentEnabledSetting(
                componente(ctx, it.alias), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP,
            )
        }
    }
}
