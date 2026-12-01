package io.appfactory.chromatruelab.data.local

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SwatchEntity::class,
        ProjectBoardEntity::class,
        MultiLightComparisonEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class ChromaDatabase : RoomDatabase() {
    abstract fun swatchDao(): SwatchDao

    abstract fun boardDao(): BoardDao

    abstract fun comparisonDao(): ComparisonDao

    companion object {
        private const val DATABASE_NAME = "chromatruelab.db"

        @Volatile
        private var instance: ChromaDatabase? = null

        @Volatile
        private var instanceAppContext: Context? = null

        val MIGRATION_1_2: Migration =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `swatches_v2` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `label` TEXT NOT NULL,
                            `plainName` TEXT NOT NULL,
                            `calibratedArgb` INTEGER NOT NULL,
                            `rawArgb` INTEGER NOT NULL,
                            `hex` TEXT NOT NULL,
                            `labL` REAL NOT NULL,
                            `labA` REAL NOT NULL,
                            `labB` REAL NOT NULL,
                            `ralCode` TEXT NOT NULL,
                            `ralName` TEXT NOT NULL,
                            `deltaE` REAL NOT NULL,
                            `cctKelvin` INTEGER NOT NULL,
                            `isCalibrated` INTEGER NOT NULL,
                            `boardId` INTEGER,
                            `pinnedOnWidget` INTEGER NOT NULL,
                            `lightingTag` TEXT NOT NULL,
                            `notes` TEXT NOT NULL,
                            `createdAtMs` INTEGER NOT NULL,
                            FOREIGN KEY(`boardId`) REFERENCES `project_boards`(`id`)
                                ON UPDATE NO ACTION ON DELETE SET NULL
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        INSERT INTO `swatches_v2` (
                            `id`, `label`, `plainName`, `calibratedArgb`, `rawArgb`, `hex`,
                            `labL`, `labA`, `labB`, `ralCode`, `ralName`, `deltaE`,
                            `cctKelvin`, `isCalibrated`, `boardId`, `pinnedOnWidget`,
                            `lightingTag`, `notes`, `createdAtMs`
                        )
                        SELECT
                            `id`, `label`, `plainName`, `calibratedArgb`, `rawArgb`, `hex`,
                            `labL`, `labA`, `labB`, `ralCode`, `ralName`, `deltaE`,
                            `cctKelvin`, `isCalibrated`,
                            CASE
                                WHEN `boardId` IN (SELECT `id` FROM `project_boards`) THEN `boardId`
                                ELSE NULL
                            END,
                            `pinnedOnWidget`, `lightingTag`, `notes`, `createdAtMs`
                        FROM `swatches`
                        """.trimIndent(),
                    )
                    db.execSQL("DROP TABLE `swatches`")
                    db.execSQL("ALTER TABLE `swatches_v2` RENAME TO `swatches`")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_swatches_boardId` ON `swatches` (`boardId`)")
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_swatches_pinnedOnWidget` " +
                            "ON `swatches` (`pinnedOnWidget`)",
                    )
                }
            }

        fun getInstance(context: Context): ChromaDatabase {
            val appCtx = context.applicationContext ?: context
            val existing = instance
            if (existing != null && instanceAppContext === appCtx) return existing
            return synchronized(this) {
                val syncedExisting = instance
                if (syncedExisting != null && instanceAppContext === appCtx) {
                    syncedExisting
                } else {
                    if (syncedExisting != null && instanceAppContext !== appCtx) {
                        runCatching { syncedExisting.close() }
                        instance = null
                    }
                    Room
                        .databaseBuilder(
                            appCtx,
                            ChromaDatabase::class.java,
                            DATABASE_NAME,
                        ).addMigrations(MIGRATION_1_2)
                        .build()
                        .also { db ->
                            instance = db
                            instanceAppContext = appCtx
                        }
                }
            }
        }

        @VisibleForTesting
        internal fun closeAndReset() {
            synchronized(this) {
                runCatching { instance?.close() }
                instance = null
                instanceAppContext = null
            }
        }
    }
}
