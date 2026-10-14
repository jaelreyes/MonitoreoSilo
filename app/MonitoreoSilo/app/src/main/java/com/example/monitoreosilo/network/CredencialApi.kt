package com.example.monitoreosilo.network

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object CredencialApi {
    private const val ALIAS = "monitoreosilo_token_api"
    @Volatile private var preferencias: SharedPreferences? = null

    private val _sesionVencida = MutableStateFlow(false)
    val sesionVencida = _sesionVencida.asStateFlow()

    @Synchronized
    fun inicializar(context: Context) {
        preferencias = context.applicationContext.getSharedPreferences(
            "sesion_usuario", Context.MODE_PRIVATE
        )
        comprobarVigencia()
    }

    @Synchronized
    private fun clave(): SecretKey {
        val almacen = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (almacen.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build())
        }.generateKey()
    }

    @Synchronized
    fun guardar(idUsuario: Long, token: String, inicioSolicitud: Long = System.currentTimeMillis()): Boolean {
        require(idUsuario > 0 && token.isNotBlank())
        val prefs = checkNotNull(preferencias)
        val cifrador = Cipher.getInstance("AES/GCM/NoPadding")
        cifrador.init(Cipher.ENCRYPT_MODE, clave())
        val contenido = cifrador.doFinal(token.toByteArray(Charsets.UTF_8))
        val guardado = prefs.edit()
            .putLong("id_usuario", idUsuario)
            .putString("token_cifrado", Base64.encodeToString(contenido, Base64.NO_WRAP))
            .putString("token_iv", Base64.encodeToString(cifrador.iv, Base64.NO_WRAP))
            .putLong("inicio_sesion", inicioSolicitud)
            .putLong("vence_sesion", inicioSolicitud + 24L * 60 * 60 * 1000)
            .putBoolean("api_vencida", false)
            .commit()
        if (guardado) _sesionVencida.value = false
        return guardado
    }

    @Synchronized
    fun token(): String? {
        val prefs = preferencias ?: return null
        val contenido = prefs.getString("token_cifrado", null) ?: return null
        val iv = prefs.getString("token_iv", null) ?: return null
        return try {
            val cifrador = Cipher.getInstance("AES/GCM/NoPadding")
            cifrador.init(Cipher.DECRYPT_MODE, clave(),
                GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cifrador.doFinal(Base64.decode(contenido, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (e: Exception) { null }
    }

    @Synchronized
    fun marcarVencida(tokenUsado: String?) {
        if (tokenUsado != null && tokenUsado == token()) {
            preferencias?.edit()?.putBoolean("api_vencida", true)?.apply()
            _sesionVencida.value = true
        }
    }

    @Synchronized
    fun comprobarVigencia(): Boolean {
        val prefs = preferencias ?: return false
        if (prefs.getLong("id_usuario", -1L) <= 0L) return false
        val ahora = System.currentTimeMillis()
        val inicio = prefs.getLong("inicio_sesion", -1L)
        val vence = prefs.getLong("vence_sesion", -1L)
        val vencida = prefs.getBoolean("api_vencida", false) ||
                inicio <= 0L || vence <= ahora || ahora < inicio || token() == null
        if (vencida) {
            prefs.edit().putBoolean("api_vencida", true).apply()
            _sesionVencida.value = true
        }
        return !vencida
    }

    fun disponible(): Boolean = comprobarVigencia()

    @Synchronized
    fun borrar() {
        preferencias?.edit()?.clear()?.commit()
        _sesionVencida.value = false
    }
}
