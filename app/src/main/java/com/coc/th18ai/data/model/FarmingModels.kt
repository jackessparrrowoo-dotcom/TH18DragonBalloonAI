package com.coc.th18ai.data.model

enum class VillageStructureType(
    val apiKey: String,
    val displayName: String,
    val defaultGold: Long,
    val defaultElixir: Long,
    val defaultDarkElixir: Long,
    val threatWeight: Int,
    val colorHex: Long
) {
    TOWN_HALL("town_hall", "Town Hall", 120_000, 120_000, 2_000, 10, 0xFF38BDF8),
    GOLD_STORAGE("gold_storage", "Gold Storage", 165_000, 0, 0, 0, 0xFFFBBF24),
    ELIXIR_STORAGE("elixir_storage", "Elixir Storage", 0, 165_000, 0, 0, 0xFFD946EF),
    COLLECTOR_MINE("collector_mine", "Collector / Mine", 48_000, 48_000, 450, 0, 0xFF34D399),
    DEFENSE("defense", "Defense Cluster", 0, 0, 0, 7, 0xFFEF4444),
    WALL("wall", "Wall Segment", 0, 0, 0, 2, 0xFF94A3B8),
    RESOURCE_BUILDING("resource_building", "Resource Building", 35_000, 35_000, 650, 0, 0xFF818CF8);

    companion object {
        fun fromApiKey(key: String): VillageStructureType =
            entries.find { it.apiKey == key } ?: DEFENSE
    }
}

enum class HeroUpgradeStatus(val label: String) {
    READY("Ready"),
    UPGRADING("Upgrading"),
    RECOVERING("Recovering"),
    BOOSTED("Boosted")
}

data class ScannedStructure(
    val id: String,
    val type: VillageStructureType,
    val label: String,
    val x: Float,
    val y: Float,
    val confidence: Float,
    val verified: Boolean = false,
    val customGold: Long? = null,
    val customElixir: Long? = null,
    val customDarkElixir: Long? = null
)

data class VillageEntryPoint(
    val label: String,
    val x: Float,
    val y: Float,
    val score: Float,
    val reason: String
)

data class VillageScanOutput(
    val engineUsed: String,
    val imageWidth: Int,
    val imageHeight: Int,
    val structures: List<ScannedStructure>,
    val wallCoverageRatio: Float,
    val estimatedGold: Long,
    val estimatedElixir: Long,
    val estimatedDarkElixir: Long,
    val detectionConfidence: Float,
    val entryPoints: List<VillageEntryPoint>,
    val isEstimated: Boolean = true
)

data class FarmingScoringConfig(
    val estimatedArmyReplacementCost: Long = 0L,
    val estimatedSpellReplacementCost: Long = 0L,
    val riskPenaltyPerThreatPoint: Long = 4_500L,
    val minConsiderScore: Long = 450_000L
)

data class VillageScoreBreakdown(
    val grossLoot: Long,
    val armyCost: Long,
    val spellCost: Long,
    val threatPoints: Int,
    val riskPenalty: Long,
    val difficultyScore: Float,
    val difficultyLabel: String,
    val villageScore: Long,
    val recommendation: String, // "CONSIDER" or "SKIP"
    val reasons: List<String>
)

data class FarmingStatsSummary(
    val totalSessions: Int,
    val totalGoldGained: Long,
    val totalElixirGained: Long,
    val totalDarkGained: Long,
    val totalArmyCost: Long,
    val totalSpellCost: Long,
    val netFarmingProfit: Long,
    val avgGoldPerAttack: Long,
    val avgElixirPerAttack: Long,
    val avgDarkPerAttack: Long,
    val avgNetProfitPerAttack: Long,
    val avgDestructionPct: Float,
    val threeStarRate: Float
)

data class WallProgressReport(
    val totalWalls: Int,
    val maxLevelWalls: Int,
    val remainingWalls: Int,
    val currentWallLevel: Int,
    val maxWallLevel: Int,
    val costPerWallUpgrade: Long,
    val requiredResources: Long,
    val progressPct: Float,
    val estimatedSessionsRequired: Int,
    val sessionsBasis: String,
    val dataSource: String,
    val avgNetProfitPerSession: Long
)
