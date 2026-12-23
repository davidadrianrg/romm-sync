package es.davidadrianrg.atril.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import es.davidadrianrg.atril.data.local.dao.PlatformDao
import es.davidadrianrg.atril.data.local.dao.RomDao
import es.davidadrianrg.atril.data.local.entity.DownloadedRomEntity
import es.davidadrianrg.atril.data.local.entity.PlatformEntity

@Database(
    entities = [
        PlatformEntity::class,
        DownloadedRomEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
abstract class AtrilDatabase : RoomDatabase() {

    abstract fun platformDao(): PlatformDao
    abstract fun romDao(): RomDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_downloaded_roms_platformId ON downloaded_roms(platformId)")
            }
        }

        /**
         * Migration 2 → 3: añade columnas de configuración de sync por plataforma.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE platforms ADD COLUMN emulatorId TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE platforms ADD COLUMN savesPathOverride TEXT DEFAULT NULL")
            }
        }

        /**
         * Migration 3 → 4: añade columnas de configuración de sync por juego.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloaded_roms ADD COLUMN savesPathOverride TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE downloaded_roms ADD COLUMN excludedFromSync INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migration 4 → 5: añade aspect_ratio a plataformas.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE platforms ADD COLUMN aspectRatio TEXT DEFAULT NULL")
            }
        }

        /**
         * Migration 5 → 6: añade el aspect ratio medido a partir de covers reales.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE platforms ADD COLUMN measuredAspectRatio REAL DEFAULT NULL")
            }
        }

        /**
         * Migration 6 → 7: añade el destino de descarga por defecto por
         * plataforma (modo dos rutas). Null = preguntar en cada descarga.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE platforms ADD COLUMN downloadStorage TEXT DEFAULT NULL")
            }
        }

        @Volatile
        private var INSTANCE: AtrilDatabase? = null

        fun getDatabase(context: Context): AtrilDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AtrilDatabase::class.java,
                    "atril.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
