package com.example.monitoreosilo.ui.screen

import android.graphics.Canvas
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
import kotlin.math.floor

object GeneradorReportePdf {
    fun escribir(salida: OutputStream, nombreGranja: String, resumen: ResumenUiState) {
        val silos = resumen.silosDisponibles.filter {
            it.idGranja == resumen.idGranja &&
                    (resumen.idSiloSeleccionado == null || it.id == resumen.idSiloSeleccionado)
        }.sortedWith(compareBy(
            { when (it.estadoSilo) {
                EstadoSilo.CRITICO -> 0
                EstadoSilo.ADVERTENCIA -> 1
                EstadoSilo.NORMAL -> 2
            } }, { it.codigo }
        ))
        require(silos.isNotEmpty()) { "No hay silos guardados para el reporte." }

        val numero = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CL")).apply {
            maximumFractionDigits = 1
        }
        val fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        val generado = LocalDateTime.now().format(fecha)
        val seleccion = if (resumen.idSiloSeleccionado == null) "Todos los silos" else silos.first().codigo
        val disponible = silos.sumOf { it.nivelActual }
        val capacidad = silos.sumOf { it.capacidadTotal }
        val ocupacion = if (capacidad > 0) (disponible / capacidad * 100).coerceIn(0.0, 100.0) else 0.0
        val criticos = silos.count { it.estadoSilo == EstadoSilo.CRITICO }
        val advertencias = silos.count { it.estadoSilo == EstadoSilo.ADVERTENCIA }
        val normales = silos.count { it.estadoSilo == EstadoSilo.NORMAL }

        val azul = Color.rgb(36, 92, 159)
        val tinta = Color.rgb(30, 43, 60)
        val gris = Color.rgb(94, 108, 125)
        val borde = Color.rgb(216, 223, 232)
        val fondo = Color.rgb(238, 243, 249)
        val rojo = Color.rgb(166, 28, 36)
        val ambar = Color.rgb(137, 86, 0)
        val verde = Color.rgb(23, 107, 71)
        val margen = 40f
        val ancho = 515f
        val limite = 775f
        val documento = PdfDocument()
        var pagina: PdfDocument.Page? = null
        var numeroPagina = 0
        var y = 0f
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)

        fun estilo(tamano: Float = 10f, negrita: Boolean = false, color: Int = tinta) {
            pintura.textSize = tamano
            pintura.typeface = if (negrita) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            pintura.color = color
            pintura.style = Paint.Style.FILL
            pintura.textAlign = Paint.Align.LEFT
        }
        fun canvas(): Canvas = checkNotNull(pagina).canvas
        fun lineas(texto: String, anchoTexto: Float, tamano: Float = 10f, negrita: Boolean = false): List<String> {
            estilo(tamano, negrita)
            val resultado = mutableListOf<String>()
            texto.split('\n').forEach { parrafo ->
                var restante = parrafo.trim()
                if (restante.isEmpty()) resultado.add("")
                while (restante.isNotEmpty()) {
                    val cantidad = pintura.breakText(restante, true, anchoTexto, null).coerceAtLeast(1)
                    var corte = cantidad
                    if (cantidad < restante.length) {
                        val espacio = restante.lastIndexOf(' ', cantidad - 1)
                        if (espacio > 0) corte = espacio
                    }
                    resultado.add(restante.substring(0, corte).trimEnd())
                    restante = restante.substring(corte).trimStart()
                }
            }
            return resultado
        }
        fun nuevaPagina() {
            pagina?.let { documento.finishPage(it) }
            numeroPagina++
            pagina = documento.startPage(PdfDocument.PageInfo.Builder(595, 842, numeroPagina).create())
            estilo(9f, true, azul)
            canvas().drawText("MONITOREO DE SILOS", margen, 32f, pintura)
            estilo(8f, false, gris)
            val pie = "Página $numeroPagina"
            canvas().drawText(pie, margen + ancho - pintura.measureText(pie), 816f, pintura)
            pintura.color = borde
            canvas().drawLine(margen, 800f, margen + ancho, 800f, pintura)
            estilo(8f, false, gris)
            canvas().drawText("Reporte de datos guardados en el teléfono", margen, 816f, pintura)
            y = 58f
        }
        fun asegurar(alto: Float) {
            if (pagina == null || y + alto > limite) nuevaPagina()
        }
        fun texto(contenido: String, tamano: Float = 10f, negrita: Boolean = false, color: Int = tinta) {
            val alto = tamano + 5f
            lineas(contenido, ancho, tamano, negrita).forEach { linea ->
                asegurar(alto)
                estilo(tamano, negrita, color)
                canvas().drawText(linea, margen, y + tamano, pintura)
                y += alto
            }
        }
        fun titulo(contenido: String, reserva: Float = 75f) {
            asegurar(reserva)
            y += 10f
            texto(contenido, 14f, true, azul)
            y += 8f
        }
        fun separador() {
            asegurar(14f)
            pintura.color = borde
            canvas().drawLine(margen, y + 4f, margen + ancho, y + 4f, pintura)
            y += 14f
        }

        // Tabla A4: textos largos se envuelven dentro de su propia columna.
        var tituloTabla = "Silos y prioridad de reposición"
        var anchos = listOf(65f, 85f, 85f, 50f, 90f, 140f)
        var encabezados = listOf("Silo", "Disponible", "Capacidad", "Nivel", "Estado", "Actualización")
        fun encabezadoTabla() {
            asegurar(34f)
            pintura.color = fondo
            canvas().drawRect(margen, y, margen + ancho, y + 30f, pintura)
            var x = margen
            encabezados.forEachIndexed { i, valor ->
                estilo(9f, true, tinta)
                canvas().drawText(valor, x + 6f, y + 19f, pintura)
                x += anchos[i]
            }
            y += 30f
        }
        fun filaTabla(celdas: List<String>, colorEstado: Int, indiceColor: Int = 4) {
            val envueltas = celdas.mapIndexed { i, celda -> lineas(celda, anchos[i] - 12f, 9f) }
            val totalLineas = envueltas.maxOf { it.size }
            var primeraLinea = 0
            val altoLinea = 13f
            while (primeraLinea < totalLineas) {
                if (y + 30f > limite) {
                    nuevaPagina()
                    texto("$tituloTabla · continuación", 12f, true, azul)
                    y += 8f
                    encabezadoTabla()
                }
                val caben = floor((limite - y - 12f) / altoLinea).toInt().coerceAtLeast(1)
                val cantidad = minOf(caben, totalLineas - primeraLinea)
                val alto = cantidad * altoLinea + 12f
                var x = margen
                envueltas.forEachIndexed { i, celda ->
                    estilo(9f, i == indiceColor, if (i == indiceColor) colorEstado else tinta)
                    for (j in 0 until cantidad) {
                        celda.getOrNull(primeraLinea + j)?.let { linea ->
                            canvas().drawText(linea, x + 6f, y + 15f + j * altoLinea, pintura)
                        }
                    }
                    x += anchos[i]
                }
                pintura.color = borde
                canvas().drawLine(margen, y + alto, margen + ancho, y + alto, pintura)
                y += alto
                primeraLinea += cantidad
            }
        }
        fun filaMovimiento(etiqueta: String, valor: String) {
            val izquierdas = lineas(etiqueta, 250f, 10f)
            val derechas = lineas(valor, 240f, 10f, true)
            val alto = maxOf(izquierdas.size, derechas.size) * 15f + 14f
            asegurar(alto)
            val colorMovimiento = when (etiqueta) {
                "Cargas" -> Color.rgb(23, 107, 71)
                "Descargas" -> Color.rgb(136, 80, 0)
                else -> Color.rgb(105, 64, 160)
            }
            estilo(10f, color = colorMovimiento)
            izquierdas.forEachIndexed { i, linea -> canvas().drawText(linea, margen + 8f, y + 17f + i * 15f, pintura) }
            estilo(10f, true, colorMovimiento)
            derechas.forEachIndexed { i, linea ->
                canvas().drawText(linea, margen + ancho - 8f - pintura.measureText(linea), y + 17f + i * 15f, pintura)
            }
            y += alto
            pintura.color = borde
            canvas().drawLine(margen, y, margen + ancho, y, pintura)
        }

        try {
            nuevaPagina()
            texto("Reporte de alimento en silos", 21f, true, azul)
            texto("$nombreGranja · $seleccion", 12f, true)
            texto("Generado: $generado", 9f, color = gris)
            separador()

            titulo("1. Disponibilidad de alimento", 150f)
            texto("Alimento disponible: ${numero.format(disponible)} kg", 17f, true, azul)
            texto("Capacidad total: ${numero.format(capacidad)} kg", 12f)
            texto("Ocupación: ${numero.format(ocupacion)}%", 10f, color = gris)
            y += 10f
            asegurar(64f)
            val etiquetas = listOf("Silos", "Crítico", "Advertencia", "Normal")
            val cantidades = listOf(silos.size, criticos, advertencias, normales)
            val colores = listOf(azul, rojo, ambar, verde)
            pintura.color = fondo
            canvas().drawRect(margen, y, margen + ancho, y + 58f, pintura)
            etiquetas.forEachIndexed { i, etiqueta ->
                val centro = margen + (i + 0.5f) * ancho / 4f
                estilo(10f, false, gris)
                canvas().drawText(etiqueta, centro - pintura.measureText(etiqueta) / 2, y + 18f, pintura)
                estilo(20f, true, colores[i])
                val valor = cantidades[i].toString()
                canvas().drawText(valor, centro - pintura.measureText(valor) / 2, y + 44f, pintura)
            }
            y += 66f

            titulo("2. Silos y prioridad de reposición", 110f)
            texto("Orden: crítico, advertencia y normal. Niveles según la última actualización guardada.", 9f, color = gris)
            y += 8f
            encabezadoTabla()
            silos.forEach { silo ->
                val porcentaje = if (silo.capacidadTotal > 0)
                    (silo.nivelActual / silo.capacidadTotal * 100).coerceIn(0.0, 100.0) else 0.0
                val estado = when (silo.estadoSilo) {
                    EstadoSilo.CRITICO -> "Crítico"
                    EstadoSilo.ADVERTENCIA -> "Advertencia"
                    EstadoSilo.NORMAL -> "Normal"
                }
                val colorEstado = when (silo.estadoSilo) {
                    EstadoSilo.CRITICO -> rojo
                    EstadoSilo.ADVERTENCIA -> ambar
                    EstadoSilo.NORMAL -> verde
                }
                filaTabla(listOf(silo.codigo, "${numero.format(silo.nivelActual)} kg",
                    "${numero.format(silo.capacidadTotal)} kg", "${numero.format(porcentaje)}%",
                    estado, silo.fechaActualizacion.format(fecha)), colorEstado)
            }
            y += 10f
            texto(when {
                criticos > 0 -> "Prioridad: reponer los $criticos silo(s) críticos. " +
                        if (advertencias > 0) "Programar también la reposición de $advertencias silo(s) en advertencia." else ""
                advertencias > 0 -> "Programar la reposición de $advertencias silo(s) en advertencia."
                else -> "Todos los silos incluidos están en nivel normal según los datos guardados."
            }, 10f, true, azul)

            titulo("3. Alimento, consumo y disponibilidad estimada", 135f)
            texto("Período: ${resumen.fechaCorte.toLocalDate().minusDays(7)} a ${resumen.fechaCorte.toLocalDate().minusDays(1)}. Se requiere consumo registrado en cada uno de los 7 días completos.", 9f, color = gris)
            texto("Promedio = consumo del período / 7. Días estimados = alimento actual / promedio diario. Excluye descargas; una estimación no garantiza el stock futuro.", 9f, color = gris)
            y += 8f
            tituloTabla = "Consumo y disponibilidad estimada"
            anchos = listOf(80f, 175f, 125f, 135f)
            encabezados = listOf("Silo", "Tipo de alimento", "Consumo diario", "Días estimados")
            encabezadoTabla()
            silos.forEach { silo ->
                val estimacion = resumen.estimaciones[silo.id]
                filaTabla(listOf(silo.codigo, silo.tipoAlimento ?: "No informado",
                    estimacion?.promedioDiario?.let { "${numero.format(it)} kg/día" } ?: "Sin datos suficientes",
                    estimacion?.diasRestantes?.let { numero.format(it) } ?: "Sin datos suficientes"), tinta, -1)
            }
            titulo("4. Movimientos de los últimos 7 días", 205f)
            texto("Totales de la misma selección: $seleccion.", 9f, color = gris)
            texto("Desde ${resumen.fechaCorte.minusDays(7).format(fecha)} hasta ${resumen.fechaCorte.format(fecha)}", 9f, color = gris)
            y += 8f
            filaMovimiento("Cargas", "${numero.format(resumen.cargas7Dias)} kg")
            filaMovimiento("Descargas", "${numero.format(resumen.descargas7Dias)} kg")
            filaMovimiento("Consumo", "${numero.format(resumen.consumo7Dias)} kg")
            texto("${resumen.movimientos7Dias} movimientos registrados.", 9f, color = gris)
            separador()
            texto("Fuente: datos guardados en el teléfono. Los niveles y los totales pueden estar desactualizados o incompletos si falta sincronizar.", 9f, color = gris)

            pagina?.let { documento.finishPage(it) }
            pagina = null
            documento.writeTo(salida)
        } finally {
            documento.close()
        }
    }
}
