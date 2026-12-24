package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        OivProjectEntity::class,
        OivActionEntity::class,
        OivBuildHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class OivDatabase : RoomDatabase() {
    abstract fun oivDao(): OivDao

    companion object {
        @Volatile
        private var instance: OivDatabase? = null

        fun getInstance(context: Context): OivDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OivDatabase::class.java,
                    "oiv_studio.db"
                ).addMigrations(object : androidx.room.migration.Migration(1, 2) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE oiv_projects ADD COLUMN packageVersion TEXT NOT NULL DEFAULT '2.2'")
                    }
                })
                    .build()
                    .also { instance = it }
            }
        }
    }
}
