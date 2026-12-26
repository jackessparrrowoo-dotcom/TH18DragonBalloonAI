package com.coc.th18ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ArmyConfigEntity::class,
        HeroLoadoutEntity::class,
        SavedStrategyEntity::class,
        ReplayLogEntity::class,
        AnalyzedVillageEntity::class,
        FarmingSessionEntity::class,
        WallProgressEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun armyConfigDao(): ArmyConfigDao
    abstract fun heroLoadoutDao(): HeroLoadoutDao
    abstract fun savedStrategyDao(): SavedStrategyDao
    abstract fun replayLogDao(): ReplayLogDao
    abstract fun analyzedVillageDao(): AnalyzedVillageDao
    abstract fun farmingSessionDao(): FarmingSessionDao
    abstract fun wallProgressDao(): WallProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "th18_dragon_balloon_bot.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
