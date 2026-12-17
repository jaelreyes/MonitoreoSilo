package com.example.monitoreosilo

import com.example.monitoreosilo.ui.viewmodel.*
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDateTime

class ValidacionFormulariosTest : StringSpec({
    "alta informa cada campo y rechaza números no finitos" {
        val errores = validarSilo(" ", "", "NaN", "Infinity")
        errores.valido shouldBe false
        errores.codigo shouldBe "Ingresa un código."
        errores.alimento shouldBe "Ingresa el tipo de alimento."
        errores.capacidadKg shouldBe null
        errores.nivelKg shouldBe null
        listOf("-1","11","").forEach { validarSilo("S","A","10",it).valido shouldBe false }
        validarSilo("S","A","0","0").valido shouldBe false
        validarSilo("S","A","10,2","10.2").valido shouldBe true
        validarSilo("S","A","10","0").valido shouldBe true
    }
    "edición conserva nivel existente y permite capacidad igual" {
        validarSilo("S","A","9","",10.0).valido shouldBe false
        val edicion = validarSilo("S","A","10","",10.0)
        edicion.nivelKg shouldBe 10.0
        edicion.valido shouldBe true
    }
    "reposición comprueba cantidad y fecha contra un reloj fijo" {
        val ahora = LocalDateTime.of(2026,12,17,10,0)
        fun revisar(kg: String, fecha: String?) =
            validarSeguimiento("REPOSICION","Entrega",fecha,kg,10.0,ahora)
        val futura = ahora.plusDays(1).toString()
        revisar("10,0",futura).primero shouldBe null
        listOf("NaN","0","-1","11").forEach { revisar(it,futura).cantidad.isNullOrEmpty() shouldBe false }
        listOf(null,"inválida",ahora.minusSeconds(1).toString()).forEach {
            revisar("1",it).primero shouldBe "Indica una fecha futura para la reposición."
        }
    }
    "incidencia y cierre admiten hasta 500 caracteres sin exigir datos de reposición" {
        for (s in listOf(" ", "x".repeat(501), "x".repeat(500))) {
            val valido = s.length == 500
            (validarSeguimiento("INCIDENCIA",s,null,"",null).primero == null) shouldBe valido
            (validarCierre(s).primero == null) shouldBe valido
        }
    }
})
