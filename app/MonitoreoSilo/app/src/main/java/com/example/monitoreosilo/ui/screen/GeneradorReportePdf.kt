package com.example.monitoreosilo.ui.screen

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.ui.viewmodel.ResumenUiState
import java.io.OutputStream
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object GeneradorReportePdf {

    fun escribir(
        salida: OutputStream,
        nombreGranja: String,
        resumen: ResumenUiState
    ) {
        val silos = resumen.silosDisponibles.filter {
            resumen.idSiloSeleccionado == null ||
                    it.id == resumen.idSiloSeleccionado
        }

        require(silos.isNotEmpty()) {
            "No hay silos guardados para el reporte."
        }

        val numero = NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CL")
        ).apply {
            maximumFractionDigits = 1
        }

        val fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        val documento = PdfDocument()

        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
        val margen = 40f
        val anchoUtil = 515f
        var numeroPagina = 0
        var pagina: PdfDocument.Page? = null
        var y = 0f

        fun nuevaPagina() {
            pagina?.let { documento.finishPage(it) }

            numeroPagina++

            pagina = documento.startPage(
                PdfDocument.PageInfo.Builder(
                    595,
                    842,
                    numeroPagina
                ).create()
            )

            val canvas = checkNotNull(pagina).canvas

            pintura.color = Color.rgb(36, 92, 166)
            pintura.textSize = 11f
            pintura.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(
                "MONITOREO DE SILOS",
                margen,
                35f,
                pintura
            )

            pintura.color = Color.DKGRAY
            pintura.textSize = 9f
            pintura.typeface = Typeface.DEFAULT
            canvas.drawText(
                "Página $numeroPagina",
                margen,
                817f,
                pintura
            )

            y = 65f
        }

        fun asegurarEspacio(alto: Float) {
            if (pagina == null || y + alto > 785f) {
                nuevaPagina()
            }
        }

        fun texto(
            contenido: String,
            tamaño: Float = 11f,
            negrita: Boolean = false,
            azul: Boolean = false
        ) {
            pintura.textSize = tamaño
            pintura.typeface = if (negrita) {
                Typeface.DEFAULT_BOLD
            } else {
                Typeface.DEFAULT
            }
            pintura.color = if (azul) {
                Color.rgb(36, 92, 166)
            } else {
                Color.rgb(30, 43, 60)
            }

            val altoLinea = tamaño + 7f

            // Divide el texto sin recortarlo, incluso si contiene
            // palabras o códigos más largos que el ancho de la página.
            for (parrafo in contenido.split('\n')) {
                var restante = parrafo.trim()

                if (restante.isEmpty()) {
                    asegurarEspacio(altoLinea)
                    y += altoLinea
                }

                while (restante.isNotEmpty()) {
                    val cantidad = pintura.breakText(
                        restante,
                        true,
                        anchoUtil,
                        null
                    ).coerceAtLeast(1)

                    var corte = cantidad

                    if (cantidad < restante.length) {
                        val espacio = restante.lastIndexOf(
                            ' ',
                            cantidad - 1
                        )

                        if (espacio > 0) {
                            corte = espacio
                        }
                    }

                    asegurarEspacio(altoLinea)

                    checkNotNull(pagina).canvas.drawText(
                        restante.substring(0, corte).trimEnd(),
                        margen,
                        y,
                        pintura
                    )

                    y += altoLinea
                    restante = restante.substring(corte).trimStart()
                }
            }
        }

        fun separador() {
            asegurarEspacio(20f)
            pintura.color = Color.rgb(220, 227, 236)
            pintura.strokeWidth = 1f

            checkNotNull(pagina).canvas.drawLine(
                margen,
                y,
                margen + anchoUtil,
                y,
                pintura
            )

            y += 20f
        }

        try {
            nuevaPagina()

            texto(
                "Reporte de alimento",
                tamaño = 22f,
                negrita = true,
                azul = true
            )

            texto("Granja: $nombreGranja", negrita = true)

            texto(
                "Selección: " + if (resumen.idSiloSeleccionado == null) {
                    "Todos los silos"
                } else {
                    silos.first().codigo
                }
            )

            texto("Generado: ${LocalDateTime.now().format(fecha)}")
            separador()

            texto("Existencias", tamaño = 15f, negrita = true)

            texto("Silos incluidos: ${silos.size}")
            texto(
                "Alimento disponible: " +
                        "${numero.format(resumen.alimentoDisponible)} kg"
            )
            texto(
                "Capacidad total: " +
                        "${numero.format(resumen.capacidadTotal)} kg"
            )
            texto(
                "Ocupación: " +
                        "${numero.format(resumen.porcentajeOcupacion)}%"
            )
            texto(
                "Críticos: ${resumen.silosCriticos} · " +
                        "En advertencia: ${resumen.silosAdvertencia}"
            )

            separador()

            texto(
                "Detalle por silo",
                tamaño = 15f,
                negrita = true
            )

            for (silo in silos.sortedBy { it.codigo }) {
                asegurarEspacio(145f)

                val porcentaje = if (silo.capacidadTotal > 0) {
                    (silo.nivelActual / silo.capacidadTotal * 100)
                        .coerceIn(0.0, 100.0)
                } else {
                    0.0
                }

                val estado = when (silo.estadoSilo) {
                    EstadoSilo.NORMAL -> "Normal"
                    EstadoSilo.ADVERTENCIA -> "Advertencia"
                    EstadoSilo.CRITICO -> "Crítico"
                }

                texto(silo.codigo, tamaño = 13f, negrita = true)
                texto(
                    "Disponible: ${numero.format(silo.nivelActual)} kg"
                )
                texto(
                    "Capacidad: ${numero.format(silo.capacidadTotal)} kg"
                )
                texto(
                    "Nivel: ${numero.format(porcentaje)}% · Estado: $estado"
                )
                texto(
                    "Actualizado: ${silo.fechaActualizacion.format(fecha)}",
                    tamaño = 10f
                )

                separador()
            }

            asegurarEspacio(190f)

            texto(
                "Movimientos de los últimos siete días",
                tamaño = 15f,
                negrita = true
            )

            texto(
                "Desde ${resumen.fechaCorte.minusDays(7).format(fecha)}"
            )
            texto("Hasta ${resumen.fechaCorte.format(fecha)}")
            texto(
                "Cargas: ${numero.format(resumen.cargas7Dias)} kg"
            )
            texto(
                "Descargas: ${numero.format(resumen.descargas7Dias)} kg"
            )
            texto(
                "Consumo: ${numero.format(resumen.consumo7Dias)} kg"
            )
            texto("Movimientos registrados: ${resumen.movimientos7Dias}")

            separador()

            texto(
                "Reporte elaborado con los datos guardados en el teléfono. " +
                        "Los valores pueden estar incompletos si falta sincronizar.",
                tamaño = 10f
            )

            pagina?.let { documento.finishPage(it) }
            pagina = null

            documento.writeTo(salida)
        } finally {
            documento.close()
        }
    }
}