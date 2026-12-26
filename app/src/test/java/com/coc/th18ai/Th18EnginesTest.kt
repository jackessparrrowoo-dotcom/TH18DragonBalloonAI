package com.coc.th18ai

import com.coc.th18ai.data.local.ArmyConfigEntity
import com.coc.th18ai.data.local.FarmingSessionEntity
import com.coc.th18ai.data.local.HeroLoadoutEntity
import com.coc.th18ai.data.local.WallProgressEntity
import com.coc.th18ai.data.model.FarmingScoringConfig
import com.coc.th18ai.data.model.ScannedStructure
import com.coc.th18ai.data.model.VillageStructureType
import com.coc.th18ai.domain.AttackPlanningEngine
import com.coc.th18ai.domain.FarmingPlannerEngine
import org.junit.Assert.*
import org.junit.Test

class Th18EnginesTest {

    @Test
    fun resourceCalculation_respectsManualOverrides() {
        val structures = listOf(
            ScannedStructure("th", VillageStructureType.TOWN_HALL, "TH", 0.5f, 0.5f, 0.9f, verified = true),
            ScannedStructure("g1", VillageStructureType.GOLD_STORAGE, "Gold 1", 0.3f, 0.4f, 0.8f),
            ScannedStructure("g2", VillageStructureType.GOLD_STORAGE, "Gold 2", 0.7f, 0.4f, 1.0f, verified = true, customGold = 250_000L),
            ScannedStructure("e1", VillageStructureType.ELIXIR_STORAGE, "Elixir 1", 0.3f, 0.6f, 0.8f)
        )
        val (gold, elixir, dark) = FarmingPlannerEngine.estimateLoot(structures)
        assertEquals(120_000L + 165_000L + 250_000L, gold)
        assertEquals(120_000L + 165_000L, elixir)
        assertEquals(2_000L, dark)
    }

    @Test
    fun farmingScoreFormula_matchesExactSpecification() {
        val structures = listOf(
            ScannedStructure("th", VillageStructureType.TOWN_HALL, "TH", 0.5f, 0.5f, 1f, true), // weight 10
            ScannedStructure("d1", VillageStructureType.DEFENSE, "Def 1", 0.3f, 0.3f, 1f, true), // weight 7
            ScannedStructure("d2", VillageStructureType.DEFENSE, "Def 2", 0.7f, 0.3f, 1f, true)  // weight 7
        )
        val cfg = FarmingScoringConfig(
            estimatedArmyReplacementCost = 50_000L,
            estimatedSpellReplacementCost = 25_000L,
            riskPenaltyPerThreatPoint = 4_000L,
            minConsiderScore = 600_000L
        )
        val res = FarmingPlannerEngine.scoreVillage(500_000L, 400_000L, structures, cfg)
        // Threat = 24, Risk = 96,000, Score = 900,000 - 50,000 - 25,000 - 96,000 = 729,000
        assertEquals(24, res.threatPoints)
        assertEquals(96_000L, res.riskPenalty)
        assertEquals(729_000L, res.villageScore)
        assertEquals("CONSIDER", res.recommendation)

        val skip = FarmingPlannerEngine.scoreVillage(200_000L, 200_000L, structures, cfg)
        assertEquals(229_000L, skip.villageScore)
        assertEquals("SKIP", skip.recommendation)
    }

    @Test
    fun farmingStatsAndWallProgression_computeSessionsCorrectly() {
        val sessions = listOf(
            FarmingSessionEntity(
                goldBefore = 1_000_000, goldAfter = 1_800_000,
                elixirBefore = 2_000_000, elixirAfter = 2_700_000,
                darkBefore = 50_000, darkAfter = 56_000,
                armyCost = 40_000, spellCost = 10_000,
                stars = 3, destructionPercent = 100
            )
        )
        val stats = FarmingPlannerEngine.computeFarmingStats(sessions)
        assertEquals(1, stats.totalSessions)
        assertEquals(800_000L, stats.totalGoldGained)
        assertEquals(700_000L, stats.totalElixirGained)
        assertEquals(6_000L, stats.totalDarkGained)
        assertEquals(1_450_000L, stats.netFarmingProfit)
        assertEquals(100f, stats.threeStarRate, 0.01f)

        val wall = WallProgressEntity(totalWalls = 325, maxLevelWalls = 315, costPerWallUpgrade = 8_000_000L)
        val report = FarmingPlannerEngine.computeWallReport(wall, stats)
        assertEquals(10, report.remainingWalls)
        assertEquals(80_000_000L, report.requiredResources)
        assertEquals(56, report.estimatedSessionsRequired)
    }

    @Test
    fun attackStrategy_flagsDragonDukeSoloAndUpgradingHero() {
        val structures = listOf(
            ScannedStructure("th", VillageStructureType.TOWN_HALL, "TH18", 0.5f, 0.5f, 0.8f, true),
            ScannedStructure("d1", VillageStructureType.DEFENSE, "Def 1", 0.35f, 0.35f, 0.7f, true)
        )
        val army = ArmyConfigEntity(
            name = "Test Loon Rider",
            troopsJson = mapOf("balloon" to 14, "dragon_rider" to 8),
            spellsJson = mapOf("rage" to 2, "freeze" to 2, "totem" to 2),
            siegeId = "stone_slammer"
        )
        val heroes = listOf(
            HeroLoadoutEntity("grand_warden", 85, true, "gw_eternal_tome", 18, "gw_healing_tome", 18, "sneezy", true, "READY"),
            HeroLoadoutEntity("dragon_duke", 25, true, "dd_fire_heart", 27, "dd_stun_blaster", 24, "angry_jelly", true, "READY"),
            HeroLoadoutEntity("barbarian_king", 110, true, "bk_spiky_ball", 27, "bk_eq_boots", 18, "yak", false, "UPGRADING")
        )
        val plan = AttackPlanningEngine.buildAttackPlan("Unit Test Base", "test", 640, 400, structures, army, heroes)
        assertTrue(plan.timeline.isNotEmpty())
        assertTrue(plan.balloonDrops.isNotEmpty())
        assertTrue(plan.dragonRiderDrops.isNotEmpty())
        assertTrue(plan.weaknesses.any { it.contains("Dragon Duke") })
        assertTrue(plan.weaknesses.any { it.contains("unavailable/upgrading") })
    }
}
