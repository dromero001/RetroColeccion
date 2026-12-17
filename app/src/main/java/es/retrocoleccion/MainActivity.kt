package es.retrocoleccion

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.padding
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import es.retrocoleccion.ui.screens.GuiaInicial
import es.retrocoleccion.ui.screens.PantallaAjustes
import es.retrocoleccion.ui.screens.PantallaAyuda
import es.retrocoleccion.ui.screens.PantallaAnuncio
import es.retrocoleccion.ui.screens.PantallaColeccion
import es.retrocoleccion.ui.screens.PantallaDeseo
import es.retrocoleccion.ui.screens.PantallaDeseos
import es.retrocoleccion.ui.screens.PantallaDetalle
import es.retrocoleccion.ui.screens.PantallaEstadisticas
import es.retrocoleccion.ui.screens.PantallaEditar
import es.retrocoleccion.ui.screens.PantallaImportar
import es.retrocoleccion.ui.screens.PantallaVendidos
import es.retrocoleccion.ui.app
import es.retrocoleccion.ui.theme.TemaRetro

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { TemaRetro { App() } }
    }
}

private data class Pestana(val ruta: String, val texto: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana("coleccion", "Colección", Icons.Filled.CollectionsBookmark),
    Pestana("deseos", "Deseos", Icons.Filled.Favorite),
    Pestana("vendidos", "Vendidos", Icons.Filled.Sell),
    Pestana("estadisticas", "Estadísticas", Icons.Filled.BarChart),
    Pestana("ajustes", "Ajustes", Icons.Filled.Settings),
)

@Composable
private fun App() {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val mostrarBarra = pestanas.any { it.ruta == rutaActual }
    val retroApp = app()
    val repo = retroApp.repo
    val borrado by repo.borrado.collectAsState()
    val avisos = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    val permisoNotificaciones = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    // 3.5: guía breve la primera vez (se puede saltar y repetir desde Ayuda o Ajustes).
    var mostrarGuia by remember { mutableStateOf(!retroApp.preferencias.guiaVista) }
    if (mostrarGuia) {
        GuiaInicial(terminar = {
            retroApp.preferencias.guiaVista = true
            mostrarGuia = false
        })
    }
    // Una sola vez: pedir permiso para los avisos de precio (Android 13+), después de la guía.
    LaunchedEffect(mostrarGuia) {
        if (mostrarGuia) return@LaunchedEffect
        val pref = retroApp.preferencias
        if (Build.VERSION.SDK_INT >= 33 && !pref.permisoNotificacionesPedido && !Notificaciones.permitidas(ctx)) {
            pref.permisoNotificacionesPedido = true
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Tras borrar un juego: aviso con «Deshacer». Si no se pulsa, se borran también sus fotos.
    LaunchedEffect(borrado) {
        val j = borrado ?: return@LaunchedEffect
        val r = avisos.showSnackbar(
            message = "«${j.titulo}» borrado",
            actionLabel = "Deshacer",
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (r == SnackbarResult.ActionPerformed) repo.deshacerBorrado() else repo.confirmarBorrado()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(avisos) },
        bottomBar = {
            if (mostrarBarra) {
                NavigationBar {
                    pestanas.forEach { p ->
                        NavigationBarItem(
                            selected = rutaActual == p.ruta,
                            onClick = {
                                nav.navigate(p.ruta) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(p.icono, contentDescription = null) },
                            label = { Text(p.texto) },
                        )
                    }
                }
            }
        },
    ) { relleno ->
        NavHost(nav, startDestination = "coleccion", modifier = Modifier.padding(bottom = relleno.calculateBottomPadding())) {
            composable("coleccion") {
                PantallaColeccion(
                    abrirJuego = { nav.navigate("juego/$it") },
                    anadir = { tipo -> nav.navigate("editar/0?tipo=${tipo.clave}") },
                    editarJuego = { nav.navigate("editar/$it") },
                    anadirConCodigo = { nav.navigate("editar/0?codigo=$it") },
                    ayuda = { nav.navigate("ayuda") },
                )
            }
            composable("vendidos") {
                PantallaVendidos(
                    abrirJuego = { nav.navigate("juego/$it") },
                    editarJuego = { nav.navigate("editar/$it") },
                )
            }
            composable("ajustes") {
                PantallaAjustes(
                    importar = { nav.navigate("importar") },
                    ayuda = { nav.navigate("ayuda") },
                    verGuia = { mostrarGuia = true },
                )
            }
            composable("ayuda") { PantallaAyuda(volver = { nav.popBackStack() }, verGuia = { mostrarGuia = true }) }
            composable("importar") { PantallaImportar(volver = { nav.popBackStack() }) }
            composable("estadisticas") { PantallaEstadisticas() }
            composable("deseos") {
                PantallaDeseos(abrir = { nav.navigate("deseo/$it") }, anadir = { nav.navigate("deseo/0") })
            }
            composable("deseo/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                PantallaDeseo(
                    id = it.arguments!!.getLong("id"),
                    volver = { nav.popBackStack() },
                    comprado = { idDeseo ->
                        nav.popBackStack()
                        nav.navigate("editar/0?deseo=$idDeseo")
                    },
                )
            }
            composable(
                "juego/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) {
                PantallaDetalle(
                    id = it.arguments!!.getLong("id"),
                    volver = { nav.popBackStack() },
                    editar = { id -> nav.navigate("editar/$id") },
                    otraCopia = { id -> nav.navigate("editar/0?copiaDe=$id") },
                    anuncio = { id -> nav.navigate("anuncio/$id") },
                )
            }
            composable(
                "anuncio/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) {
                PantallaAnuncio(id = it.arguments!!.getLong("id"), volver = { nav.popBackStack() })
            }
            composable(
                "editar/{id}?copiaDe={copiaDe}&codigo={codigo}&deseo={deseo}&tipo={tipo}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("copiaDe") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("codigo") { type = NavType.StringType; defaultValue = "" },
                    navArgument("deseo") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("tipo") { type = NavType.StringType; defaultValue = "juego" },
                ),
            ) {
                PantallaEditar(
                    id = it.arguments!!.getLong("id"),
                    copiaDe = it.arguments!!.getLong("copiaDe"),
                    codigoInicial = it.arguments!!.getString("codigo").orEmpty(),
                    deseo = it.arguments!!.getLong("deseo"),
                    tipoInicial = es.retrocoleccion.data.Tipo.deClave(it.arguments!!.getString("tipo")),
                    volver = { nav.popBackStack() },
                    guardado = { id, eraNuevo ->
                        nav.popBackStack()
                        if (eraNuevo) nav.navigate("juego/$id") { launchSingleTop = true }
                    },
                )
            }
        }
    }
}
