package com.snsnursery.landscapein.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.snsnursery.landscapein.data.local.dao.ChatTurnDao
import com.snsnursery.landscapein.data.local.dao.CatalogCacheDao
import com.snsnursery.landscapein.data.local.dao.DesignElementDao
import com.snsnursery.landscapein.data.local.dao.ProjectDao
import com.snsnursery.landscapein.data.local.dao.QuotationSnapshotDao
import com.snsnursery.landscapein.data.local.dao.SourcingRequestDao
import com.snsnursery.landscapein.data.local.entity.CatalogCacheEntity
import com.snsnursery.landscapein.data.local.entity.ChatTurnEntity
import com.snsnursery.landscapein.data.local.entity.DesignElementEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.data.local.entity.QuotationSnapshotEntity
import com.snsnursery.landscapein.data.local.entity.SourcingRequestEntity

/**
 * G2 — Database Room aplikasi. KSP room-compiler 2.7.0 memproses DAO.
 * v2 (folder proyek): kolom cloud-ready di projects + tabel chat_turns.
 * Migrasi aditif TANPA destructive fallback (data demo + pengguna aman).
 */
@Database(
    entities = [
        ProjectEntity::class,
        DesignElementEntity::class,
        QuotationSnapshotEntity::class,
        SourcingRequestEntity::class,
        CatalogCacheEntity::class,
        ChatTurnEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LandscapeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun designElementDao(): DesignElementDao
    abstract fun quotationSnapshotDao(): QuotationSnapshotDao
    abstract fun sourcingRequestDao(): SourcingRequestDao
    abstract fun catalogCacheDao(): CatalogCacheDao
    abstract fun chatTurnDao(): ChatTurnDao

    companion object {
        const val DB_NAME = "sns_landscape.db"

        /** v1 -> v2 aditif: kolom baru default aman + tabel chat_turns. */
        val MIGRASI_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN tenantId TEXT NOT NULL DEFAULT 'sns-pusat'")
                db.execSQL("ALTER TABLE projects ADD COLUMN syncStatus INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chat_turns` (" +
                        "`turnId` TEXT NOT NULL, `sessionId` TEXT NOT NULL, " +
                        "`parentTurnId` TEXT, `projectId` TEXT NOT NULL, " +
                        "`role` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, " +
                        "`baseImagePath` TEXT, `maskOverlayPath` TEXT, " +
                        "`renderedImagePath` TEXT, `vectorPathsJson` TEXT NOT NULL, " +
                        "`plantsBomJson` TEXT NOT NULL, `spritesTransformJson` TEXT NOT NULL, " +
                        "`promptText` TEXT NOT NULL, `modelVersion` TEXT NOT NULL, " +
                        "`aspectRatio` TEXT NOT NULL, `promptTokens` INTEGER NOT NULL, " +
                        "`candidatesTokens` INTEGER NOT NULL, `syncStatus` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`turnId`), " +
                        "FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_turns_sessionId` ON `chat_turns` (`sessionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_turns_projectId` ON `chat_turns` (`projectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_turns_parentTurnId` ON `chat_turns` (`parentTurnId`)")
            }
        }

        @Volatile
        private var INSTANCE: LandscapeDatabase? = null

        fun getInstance(context: Context): LandscapeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LandscapeDatabase::class.java,
                    DB_NAME
                ).addMigrations(MIGRASI_1_2).build().also { INSTANCE = it }
            }
        }

        /** Untuk unit test: database in-memory yang dibuang setelah tiap test. */
        fun inMemory(context: Context): LandscapeDatabase {
            return Room.inMemoryDatabaseBuilder(context, LandscapeDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        }
    }
}
