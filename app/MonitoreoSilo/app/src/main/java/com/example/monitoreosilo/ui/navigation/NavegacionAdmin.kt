package com.example.monitoreosilo.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.ui.screen.*
import com.example.monitoreosilo.ui.viewmodel.*

@Composable
fun NavegacionAdmin(admin: Usuario, factory: androidx.lifecycle.ViewModelProvider.Factory, sesion: SesionViewModel) {
    val nav = rememberNavController()
    fun abrir(ruta: String) = nav.navigate(ruta) { launchSingleTop = true }
    NavHost(nav, AppRoutes.HOME, Modifier.fillMaxSize().safeDrawingPadding(),
        enterTransition = { fadeIn(tween(210)) }, exitTransition = { fadeOut(tween(145)) }) {
        composable(AppRoutes.HOME) {
            InicioAdmin(admin, { abrir(AppRoutes.USUARIOS) }, { abrir(AppRoutes.RECUPERACIONES) },
                { abrir(AppRoutes.PERFIL) }, sesion::cerrarSesion, { abrir(AppRoutes.PENDIENTES) })
        }
        composable(AppRoutes.PERFIL) {
            PerfilScreen(viewModel(factory = factory), sesion::actualizarPerfil, sesion::claveModificada) {
                nav.popBackStack()
            }
        }
        listOf(AppRoutes.USUARIOS, AppRoutes.PENDIENTES, AppRoutes.RECUPERACIONES).forEach { ruta ->
            composable(ruta) {
                UsuarioAdminScreen(viewModel(factory = factory), admin.id, ruta == AppRoutes.RECUPERACIONES,
                    pendientes = ruta == AppRoutes.PENDIENTES) {
                    nav.popBackStack()
                }
            }
        }
    }
}
