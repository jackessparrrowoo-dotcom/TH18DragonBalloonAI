package com.coc.th18ai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class RoomConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromIntMap(value: Map<String, Int>): String = gson.toJson(value)

    @TypeConverter
    fun toIntMap(value: String): Map<String, Int> {
        if (value.isBlank()) return emptyMap()
        val type = object : TypeToken<Map<String, Int>>() {}.type
        return runCatching { gson.fromJson<Map<String, Int>>(value, type) }.getOrDefault(emptyMap())
    }

    @TypeConverter
    fun fromStringList(value: List<String>): String = gson.toJson(value)

    @TypeConverter
    fun toStringList(value: String): List<String> {
        if (value.isBlank()) return emptyList()
        val type = object : TypeToken<List<String>>() {}.type
        return runCatching { gson.fromJson<List<String>>(value, type) }.getOrDefault(emptyList())
    }
}

@Entity(tableName = "army_configs")
data class ArmyConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isActive: Boolean = false,
    val troopsJson: Map<String, Int> = emptyMap(),
    val spellsJson: Map<String, Int> = emptyMap(),
    val ccTroopsJson: Map<String, Int> = emptyMap(),
    val ccSpellsJson: Map<String, Int> = emptyMap(),
    val siegeId: String = "stone_slammer",
    val ccSiegeId: String = "battle_blimp",
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "hero_loadouts")
data class HeroLoadoutEntity(
    @PrimaryKey val heroId: String,
    val level: Int,
    val isSelectedForBattle: Boolean,
    val equipmentSlot1Id: String,
    val equipmentSlot1Level: Int,
    val equipmentSlot2Id: String,
    val equipmentSlot2Level: Int,
    val petId: String,
    val isAvailable: Boolean = true,
    val upgradeStatus: String = "READY",
    val upgradeNote: String = ""
)

@Entity(tableName = "saved_strategies")
data class SavedStrategyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val bestDirection: String,
    val confidence: Float,
    val armyName: String,
    val analysisJson: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "replay_logs")
data class ReplayLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val baseName: String,
    val stars: Int,
    val destructionPercent: Int,
    val armyUsed: String,
    val directionUsed: String,
    val failureReason: String,
    val notes: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "analyzed_villages")
data class AnalyzedVillageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val engineUsed: String,
    val structuresJson: String,
    val entryPointsJson: String,
    val estimatedGold: Long,
    val estimatedElixir: Long,
    val estimatedDarkElixir: Long,
    val isVerified: Boolean = false,
    val detectionConfidence: Float,
    val wallCoverageRatio: Float = 0f,
    val difficultyScore: Float,
    val difficultyLabel: String,
    val riskPenalty: Long,
    val armyReplacementCost: Long = 0L,
    val spellReplacementCost: Long = 0L,
    val villageScore: Long,
    val recommendation: String,
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "farming_sessions")
data class FarmingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val villageId: Long? = null,
    val villageLabel: String = "",
    val goldBefore: Long,
    val goldAfter: Long,
    val elixirBefore: Long,
    val elixirAfter: Long,
    val darkBefore: Long,
    val darkAfter: Long,
    val armyCost: Long = 0L,
    val spellCost: Long = 0L,
    val stars: Int = 0,
    val destructionPercent: Int = 0,
    val armyUsed: String = "Balloon + Dragon Rider",
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val goldGained: Long get() = goldAfter - goldBefore
    val elixirGained: Long get() = elixirAfter - elixirBefore
    val darkGained: Long get() = darkAfter - darkBefore
    val netProfit: Long get() = (goldGained + elixirGained) - (armyCost + spellCost)
}

@Entity(tableName = "wall_progress")
data class WallProgressEntity(
    @PrimaryKey val id: Int = 1,
    val totalWalls: Int = 325,
    val maxLevelWalls: Int = 185,
    val currentWallLevel: Int = 18,
    val maxWallLevel: Int = 19,
    val costPerWallUpgrade: Long = 8_000_000L,
    val dataSource: String = "configurable",
    val updatedAtMs: Long = System.currentTimeMillis()
)
