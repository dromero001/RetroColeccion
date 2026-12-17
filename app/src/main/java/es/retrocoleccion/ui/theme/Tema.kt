package es.retrocoleccion.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Claro = lightColorScheme(
    primary = Color(0xFFC62828),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5),
    onPrimaryContainer = Color(0xFF410001),
    secondary = Color(0xFF775651),
    tertiary = Color(0xFF705C2E),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFFFB4A9),
    onPrimary = Color(0xFF690002),
    primaryContainer = Color(0xFF930005),
    onPrimaryContainer = Color(0xFFFFDAD5),
)

/** Verde para ganancias y rojo para pérdidas, legibles en claro y oscuro. */
object ColoresDinero {
    @Composable
    fun ganancia() = if (isSystemInDarkTheme()) Color(0xFF7BD88F) else Color(0xFF1B7A35)

    @Composable
    fun perdida() = if (isSystemInDarkTheme()) Color(0xFFFF8A80) else Color(0xFFB3261E)

    @Composable
    fun de(cent: Long?) = when {
        cent == null || cent == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
        cent > 0 -> ganancia()
        else -> perdida()
    }
}

@Composable
fun TemaRetro(content: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val esquema = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (oscuro) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        oscuro -> Oscuro
        else -> Claro
    }
    MaterialTheme(colorScheme = esquema, content = content)
}
