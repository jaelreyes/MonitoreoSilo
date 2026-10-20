package com.example.monitoreosilo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.monitoreosilo.model.SeguimientoSilo
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.Usuario

@Database(
    entities = [
        Granja::class,
        Usuario::class,
        Silo::class,
        Movimiento::class,
        Alerta::class,
        SeguimientoSilo::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun granjaDao(): GranjaDao
    abstract fun usuarioDao(): UsuarioDao
    abstract fun siloDao(): SiloDao
    abstract fun movimientoDao(): MovimientoDao
    abstract fun alertaDao(): AlertaDao
    abstract fun seguimientoDao(): SeguimientoDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE movimientos " +
                            "ADD COLUMN nivelAnterior REAL"
                )

                db.execSQL(
                    "ALTER TABLE movimientos " +
                            "ADD COLUMN nivelPosterior REAL"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE silos ADD COLUMN tipoAlimento TEXT")
                db.execSQL("UPDATE silos SET estadoSilo = CASE WHEN nivelActual / capacidadTotal * 100 < 20 THEN 'CRITICO' WHEN nivelActual / capacidadTotal * 100 <= 30 THEN 'ADVERTENCIA' ELSE 'NORMAL' END WHERE capacidadTotal > 0")
                db.execSQL("ALTER TABLE movimientos ADD COLUMN observaciones TEXT")
                db.execSQL("ALTER TABLE movimientos ADD COLUMN idReposicion INTEGER")
                db.execSQL("CREATE TABLE IF NOT EXISTS seguimientos_silo (id INTEGER NOT NULL, idSilo INTEGER NOT NULL, tipo TEXT NOT NULL, estado TEXT NOT NULL, descripcion TEXT NOT NULL, respuesta TEXT, idUsuario INTEGER NOT NULL, idResponsable INTEGER, idMovimiento INTEGER, fecha INTEGER NOT NULL, fechaActualizacion INTEGER NOT NULL, fechaProgramada INTEGER, PRIMARY KEY(id))")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE seguimientos_silo ADD COLUMN cantidadProgramada REAL")
                db.execSQL("ALTER TABLE seguimientos_silo ADD COLUMN cantidadRecibida REAL")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "monitoreo_silo_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}