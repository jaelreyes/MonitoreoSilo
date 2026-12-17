package com.example.monitoreosilo

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.data.GranjaDao
import com.example.monitoreosilo.network.CredencialApi
import com.example.monitoreosilo.network.RetrofitClient
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.ui.viewmodel.*
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*

private class ModeloSinRegistrar : ViewModel()

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelFactoryTest : StringSpec({
    lateinit var dispatcher: TestDispatcher
    lateinit var fabrica: AppViewModelFactory
    lateinit var base: AppDatabase
    lateinit var granjaDao: GranjaDao

    beforeTest {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        val contexto = mockk<Context>()
        val aplicacion = mockk<Context>()
        val preferencias = mockk<SharedPreferences>()
        val api = mockk<SiloApiService>()
        base = mockk()
        granjaDao = mockk()
        mockkObject(AppDatabase.Companion, RetrofitClient, CredencialApi)
        every { contexto.applicationContext } returns aplicacion
        every { aplicacion.applicationContext } returns aplicacion
        every { aplicacion.getSharedPreferences("sesion_usuario", Context.MODE_PRIVATE) } returns preferencias
        every { preferencias.getLong("id_usuario", -1L) } returns -1L
        every { AppDatabase.getInstance(aplicacion) } returns base
        every { RetrofitClient.apiService } returns api
        every { RetrofitClient.cuentas } returns mockk()
        every { base.granjaDao() } returns granjaDao
        every { granjaDao.obtenerGranjas() } returns flowOf(emptyList())
        every { base.siloDao() } returns mockk()
        every { base.movimientoDao() } returns mockk()
        every { base.seguimientoDao() } returns mockk()
        every { base.alertaDao() } returns mockk()
        every { base.usuarioDao() } returns mockk()
        every { CredencialApi.inicializar(aplicacion) } just Runs
        every { CredencialApi.sesionVencida } returns MutableStateFlow(false)
        fabrica = AppViewModelFactory(contexto)
    }

    afterTest {
        try {
            unmockkObject(CredencialApi, RetrofitClient, AppDatabase.Companion)
        } finally {
            Dispatchers.resetMain()
        }
    }

    val modelos = listOf(
        RegistroViewModel::class.java, RecuperacionViewModel::class.java,
        PerfilViewModel::class.java, UsuarioAdminViewModel::class.java,
        SeguimientoViewModel::class.java, SesionViewModel::class.java,
        SeleccionMovimientoViewModel::class.java, SiloListViewModel::class.java,
        SiloAdminViewModel::class.java, SiloDetailViewModel::class.java,
        MovimientoViewModel::class.java, AlertaViewModel::class.java,
        GranjaViewModel::class.java, ResumenViewModel::class.java
    )

    modelos.forEach { clase ->
        "La fábrica crea el tipo solicitado para ${clase.simpleName}" {
            runTest(dispatcher) {
                val modelo = fabrica.create(clase)
                try {
                    runCurrent()
                    modelo.javaClass shouldBe clase
                    if (modelo is SesionViewModel) {
                        modelo.restaurandoSesion.value shouldBe false
                        modelo.usuarioActual.value shouldBe null
                        verify(exactly = 1) { base.usuarioDao() }
                    }
                } finally {
                    modelo.viewModelScope.cancel()
                    runCurrent()
                }
            }
        }
    }

    "La fábrica informa qué clase falta cuando el tipo no está registrado" {
        shouldThrow<IllegalArgumentException> {
            fabrica.create(ModeloSinRegistrar::class.java)
        }.message shouldBe "ViewModel desconocido: ${ModeloSinRegistrar::class.java.name}"
    }
})
