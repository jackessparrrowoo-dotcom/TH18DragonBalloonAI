package com.coc.th18ai.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ArmyConfigDao {
    @Query("SELECT * FROM army_configs ORDER BY isActive DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<ArmyConfigEntity>>

    @Query("SELECT * FROM army_configs WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ArmyConfigEntity?>

    @Query("SELECT * FROM army_configs WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveOnce(): ArmyConfigEntity?

    @Query("UPDATE army_configs SET isActive = 0")
    suspend fun clearActive()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ArmyConfigEntity): Long

    @Query("DELETE FROM army_configs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM army_configs")
    suspend fun count(): Int
}

@Dao
interface HeroLoadoutDao {
    @Query("SELECT * FROM hero_loadouts ORDER BY heroId ASC")
    fun observeAll(): Flow<List<HeroLoadoutEntity>>

    @Query("SELECT * FROM hero_loadouts")
    suspend fun getAllOnce(): List<HeroLoadoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HeroLoadoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<HeroLoadoutEntity>)

    @Query("SELECT COUNT(*) FROM hero_loadouts")
    suspend fun count(): Int
}

@Dao
interface SavedStrategyDao {
    @Query("SELECT * FROM saved_strategies ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<SavedStrategyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedStrategyEntity): Long

    @Query("DELETE FROM saved_strategies WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ReplayLogDao {
    @Query("SELECT * FROM replay_logs ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<ReplayLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ReplayLogEntity): Long

    @Query("DELETE FROM replay_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM replay_logs")
    suspend fun count(): Int
}

@Dao
interface AnalyzedVillageDao {
    @Query("SELECT * FROM analyzed_villages ORDER BY villageScore DESC, createdAtMs DESC")
    fun observeRanked(): Flow<List<AnalyzedVillageEntity>>

    @Query("SELECT * FROM analyzed_villages ORDER BY createdAtMs DESC")
    suspend fun getAllOnce(): List<AnalyzedVillageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AnalyzedVillageEntity): Long

    @Query("DELETE FROM analyzed_villages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM analyzed_villages")
    suspend fun count(): Int
}

@Dao
interface FarmingSessionDao {
    @Query("SELECT * FROM farming_sessions ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<FarmingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FarmingSessionEntity): Long

    @Query("DELETE FROM farming_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM farming_sessions")
    suspend fun count(): Int
}

@Dao
interface WallProgressDao {
    @Query("SELECT * FROM wall_progress WHERE id = 1")
    fun observe(): Flow<WallProgressEntity?>

    @Query("SELECT * FROM wall_progress WHERE id = 1")
    suspend fun getOnce(): WallProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WallProgressEntity)
}
