import java.io.ByteArrayOutputStream
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.monitoreosilo"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    defaultConfig {
        applicationId = "com.example.monitoreosilo"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // Solo habilitar la firma si la sesión de compilación aporta los cuatro valores.
    val rutaJks = providers.environmentVariable("SILO_JKS_PATH").orNull
    val aliasFirma = providers.environmentVariable("SILO_KEY_ALIAS").orNull
    val claveAlmacen = providers.environmentVariable("SILO_STORE_PASSWORD").orNull
    val claveFirma = providers.environmentVariable("SILO_KEY_PASSWORD").orNull
    val firmaDisponible = listOf(rutaJks, aliasFirma, claveAlmacen, claveFirma).all { !it.isNullOrBlank() }
    signingConfigs {
        if (firmaDisponible) {
            create("release") {
                storeFile = file(requireNotNull(rutaJks))
                storePassword = claveAlmacen
                keyAlias = aliasFirma
                keyPassword = claveFirma
            }
        }
    }
    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }

        release {
            if (firmaDisponible) signingConfig = signingConfigs.getByName("release")
            optimization { enable = false }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.okhttp.logging.interceptor)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    // Pruebas unitarias
    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.vintage.engine)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.material.icons.extended)
    implementation("androidx.work:work-runtime:2.12.0")
}

// Tarea local de desarrollo: no afecta a la APK ni se ejecuta en release.
@DisableCachingByDefault(because = "La conexion de los dispositivos puede cambiar entre ejecuciones")
abstract class PrepararConexionBackend @Inject constructor(
    private val procesos: ExecOperations
) : DefaultTask() {
    @get:Internal
    abstract val ejecutableAdb: RegularFileProperty

    private fun adb(vararg argumentos: String): Pair<Int, String> {
        val salida = ByteArrayOutputStream()
        val resultado = procesos.exec {
            commandLine(listOf(ejecutableAdb.get().asFile.absolutePath) + argumentos.toList())
            standardOutput = salida
            errorOutput = salida
            isIgnoreExitValue = true
        }
        return resultado.exitValue to salida.toString(Charsets.UTF_8.name())
    }

    @TaskAction
    fun conectar() {
        try {
            val (codigo, listado) = adb("devices")
            if (codigo != 0) {
                logger.warn("No se pudo consultar ADB. Revisa el SDK y los dispositivos: {}", listado.trim())
                return
            }
            val dispositivos = listado.lineSequence().map { it.trim().split(Regex("\\s+")) }
                .filter { it.size >= 2 && it[1] == "device" }
                .map { it[0] }.toList()
            if (dispositivos.isEmpty()) {
                logger.warn("Sin dispositivos listos: inicia el emulador o conecta y autoriza el celular antes de Run.")
                return
            }
            dispositivos.forEach { serie ->
                val (estado, mensaje) = adb("-s", serie, "reverse", "tcp:8080", "tcp:8080")
                if (estado == 0) logger.lifecycle("Backend local conectado al puerto 8080 de {}", serie)
                else logger.warn("No se pudo preparar la conexion de {}: {}", serie, mensaje.trim())
            }
        } catch (e: Exception) {
            logger.warn("No se pudo preparar ADB: {}", e.message)
        }
    }
}

val prepararConexionBackend = tasks.register<PrepararConexionBackend>("prepararConexionBackend") {
    group = "development"
    description = "Conecta los dispositivos ADB autorizados al backend local del computador"
    ejecutableAdb.set(androidComponents.sdkComponents.adb)
}

tasks.matching { it.name == "preDebugBuild" }.configureEach {
    dependsOn(prepararConexionBackend)
}

// Configuracion de pruebas unitarias con JUnit 5
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
