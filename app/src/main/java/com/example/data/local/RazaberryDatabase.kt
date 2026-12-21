package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        RoutineBlockEntity::class,
        StudyItemEntity::class,
        WorkoutDayEntity::class,
        ExerciseEntity::class,
        WorkoutLogEntity::class,
        HaradaHabitEntity::class,
        HaradaCheckEntity::class,
        ResolutionEntity::class,
        JournalEntryEntity::class,
        FriendEntity::class,
        CommunityPostEntity::class,
        TemplatePresetEntity::class,
        CycleLogEntity::class,
        XpHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class RazaberryDatabase : RoomDatabase() {
    abstract fun dao(): RazaberryDao

    companion object {
        @Volatile
        private var INSTANCE: RazaberryDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN accentPreset TEXT NOT NULL DEFAULT 'ORANGE'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN accentGlowIntensity REAL NOT NULL DEFAULT 0.7")
            }
        }

        fun getInstance(context: Context): RazaberryDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RazaberryDatabase::class.java,
                    "razaberry_lifeos.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
