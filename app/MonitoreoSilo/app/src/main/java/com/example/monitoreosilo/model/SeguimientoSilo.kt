package com.example.monitoreosilo.model
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "seguimientos_silo")
data class SeguimientoSilo(
    @PrimaryKey val id: Long,
    val idSilo: Long,
    val tipo: String,
    val estado: String,
    val descripcion: String,
    val respuesta: String?,
    val idUsuario: Long,
    val idResponsable: Long?,
    val idMovimiento: Long?,
    val fecha: LocalDateTime,
    val fechaActualizacion: LocalDateTime,
    val fechaProgramada: LocalDateTime?,
    val cantidadProgramada: Double? = null,
    val cantidadRecibida: Double? = null
)


fun SeguimientoSilo.cantidadPendiente(): Double? {
    val programada = cantidadProgramada ?: return null
    val recibida = cantidadRecibida ?: return null
    if (!programada.isFinite() || programada <= 0 || !recibida.isFinite() || recibida < 0 || recibida > programada) return null
    return java.math.BigDecimal.valueOf(programada)
        .subtract(java.math.BigDecimal.valueOf(recibida)).toDouble()
}
