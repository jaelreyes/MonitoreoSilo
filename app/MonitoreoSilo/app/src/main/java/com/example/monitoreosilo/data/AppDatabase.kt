package com.example.monitoreosilo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
        Alerta::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun granjaDao(): GranjaDao
    abstract fun usuarioDao(): UsuarioDao
    abstract fun siloDao(): SiloDao
    abstract fun movimientoDao(): MovimientoDao
    abstract fun alertaDao(): AlertaDao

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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "monitoreo_silo_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}