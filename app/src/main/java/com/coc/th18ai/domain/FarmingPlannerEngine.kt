package com.coc.th18ai.domain

import com.coc.th18ai.data.local.FarmingSessionEntity
import com.coc.th18ai.data.local.WallProgressEntity
import com.coc.th18ai.data.model.*
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin Farming Planner, Resource Tracker, and Wall Upgrade Estimator.
 * Mirrors the Python backend formula 1:1 so offline on-device mode matches API mode.
 */
object FarmingPlannerEngine {

    fun estimateLoot(structures: List<ScannedStructure>): Triple<Long, Long, Long> {
        var gold = 0L
        var elixir = 0L
        var dark = 0L
        structures.forEach { s ->
            gold += s.customGold ?: s.type.defaultGold
            elixir += s.customElixir ?: s.type.defaultElixir
            dark += s.customDarkElixir ?: s.type.defaultDarkElixir
        }
        return Triple(gold, elixir, dark)
    }

    /**
     * Exact configurable formula:
     * Village Score = (Estimated Gold + Estimated Elixir)
     *               - Estimated Army Replacement Cost
     *               - Estimated Spell Replacement Cost
     *               - Risk Penalty
     */
    fun scoreVillage(
        estimatedGold: Long,
        estimatedElixir: Long,
        structures: List<ScannedStructure>,
        config: FarmingScoringConfig = FarmingScoringConfig()
    ): VillageScoreBreakdown {
        val threatPoints = structures.sumOf { it.type.threatWeight }
        val difficultyScore = min(100f, max(5f, threatPoints * 1.15f))
        val difficultyLabel = when {
            difficultyScore < 32f -> "Easy"
            difficultyScore < 58f -> "Medium"
            difficultyScore < 80f -> "Hard"
            else -> "Very Hard"
        }

        val riskPenalty = threatPoints * config.riskPenaltyPerThreatPoint
        val grossLoot = estimatedGold + estimatedElixir
        val villageScore = grossLoot -
            config.estimatedArmyReplacementCost -
            config.estimatedSpellReplacementCost -
            riskPenalty
        val recommendation = if (villageScore >= config.minConsiderScore) "CONSIDER" else "SKIP"

        val reasons = buildList {
            if (recommendation == "CONSIDER") {
                add("Score %,d meets target threshold (%,d).".format(villageScore, config.minConsiderScore))
            } else {
                add("Score %,d is below target threshold (%,d).".format(villageScore, config.minConsiderScore))
            }
            if (difficultyScore >= 70f) add("Dense defensive threat raises risk penalty.")
            if (grossLoot >= 1_200_000L) add("High estimated Gold + Elixir payout.")
            if (structures.any { !it.verified }) add("Contains estimated detections — verify in Scanner.")
        }

        return VillageScoreBreakdown(
            grossLoot = grossLoot,
            armyCost = config.estimatedArmyReplacementCost,
            spellCost = config.estimatedSpellReplacementCost,
            threatPoints = threatPoints,
            riskPenalty = riskPenalty,
            difficultyScore = (difficultyScore * 10f).roundToInt() / 10f,
            difficultyLabel = difficultyLabel,
            villageScore = villageScore,
            recommendation = recommendation,
            reasons = reasons
        )
    }

    fun computeEntryPoints(structures: List<ScannedStructure>): List<VillageEntryPoint> {
        val candidates = listOf(
            Triple("North (12 o'clock)", 0.50f, 0.14f),
            Triple("North-East (1–2 o'clock)", 0.80f, 0.24f),
            Triple("East (3 o'clock)", 0.86f, 0.50f),
            Triple("South-East (4–5 o'clock)", 0.78f, 0.78f),
            Triple("South (6 o'clock)", 0.50f, 0.86f),
            Triple("South-West (7–8 o'clock)", 0.22f, 0.78f),
            Triple("West (9 o'clock)", 0.14f, 0.50f),
            Triple("North-West (10–11 o'clock)", 0.20f, 0.24f)
        )
        val th = structures.firstOrNull { it.type == VillageStructureType.TOWN_HALL }
        val defenses = structures.filter { it.type == VillageStructureType.DEFENSE }
        val loot = structures.filter {
            it.type == VillageStructureType.GOLD_STORAGE ||
                it.type == VillageStructureType.ELIXIR_STORAGE ||
                it.type == VillageStructureType.COLLECTOR_MINE
        }

        return candidates.map { (label, cx, cy) ->
            val thDist = if (th != null) hypot(cx - th.x, cy - th.y) else 0.5f
            val thBonus = max(0f, 1f - thDist * 1.15f) * 40f
            val nearbyDefs = defenses.count { hypot(cx - it.x, cy - it.y) < 0.28f }
            val nearbyLoot = loot.count { hypot(cx - it.x, cy - it.y) < 0.34f }
            val score = max(10f, min(98f, 50f + thBonus + nearbyLoot * 10f - nearbyDefs * 8.5f))
            val reason = buildList {
                if (nearbyLoot >= 2) add("$nearbyLoot loot targets nearby")
                if (nearbyDefs <= 2) add("lighter outer defenses")
                else add("$nearbyDefs close defenses")
                if (th != null && thDist < 0.48f) add("short path to TH")
            }.joinToString(", ").ifBlank { "Balanced perimeter entry" }
            VillageEntryPoint(label, cx, cy, (score * 10f).roundToInt() / 10f, reason)
        }.sortedByDescending { it.score }.take(3)
    }

    fun computeFarmingStats(sessions: List<FarmingSessionEntity>): FarmingStatsSummary {
        if (sessions.isEmpty()) {
            return FarmingStatsSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0f, 0f)
        }
        val n = sessions.size.toLong()
        val gold = sessions.sumOf { it.goldGained }
        val elixir = sessions.sumOf { it.elixirGained }
        val dark = sessions.sumOf { it.darkGained }
        val army = sessions.sumOf { it.armyCost }
        val spell = sessions.sumOf { it.spellCost }
        val net = (gold + elixir) - (army + spell)
        val threeStars = sessions.count { it.stars == 3 }
        return FarmingStatsSummary(
            totalSessions = sessions.size,
            totalGoldGained = gold,
            totalElixirGained = elixir,
            totalDarkGained = dark,
            totalArmyCost = army,
            totalSpellCost = spell,
            netFarmingProfit = net,
            avgGoldPerAttack = gold / n,
            avgElixirPerAttack = elixir / n,
            avgDarkPerAttack = dark / n,
            avgNetProfitPerAttack = net / n,
            avgDestructionPct = sessions.map { it.destructionPercent }.average().toFloat(),
            threeStarRate = (threeStars * 100f) / sessions.size
        )
    }

    fun computeWallReport(
        wall: WallProgressEntity,
        stats: FarmingStatsSummary
    ): WallProgressReport {
        val total = max(1, wall.totalWalls)
        val maxed = wall.maxLevelWalls.coerceIn(0, total)
        val remaining = max(0, total - maxed)
        val required = remaining.toLong() * max(0L, wall.costPerWallUpgrade)
        val pct = (maxed * 100f) / total

        val perSession = when {
            stats.avgNetProfitPerAttack > 0L -> stats.avgNetProfitPerAttack
            stats.avgGoldPerAttack + stats.avgElixirPerAttack > 0L ->
                stats.avgGoldPerAttack + stats.avgElixirPerAttack
            else -> 0L
        }

        val (sessionsNeeded, basis) = when {
            remaining == 0 -> 0 to "All walls maxed!"
            perSession > 0L -> ceil(required.toDouble() / perSession.toDouble()).toInt() to
                "Based on your avg net loot (%,d/attack)".format(perSession)
            else -> ceil(required.toDouble() / 1_200_000.0).toInt() to
                "Nominal 1.2M Gold+Elixir estimate (log attacks to personalize)"
        }

        return WallProgressReport(
            totalWalls = total,
            maxLevelWalls = maxed,
            remainingWalls = remaining,
            currentWallLevel = wall.currentWallLevel,
            maxWallLevel = wall.maxWallLevel,
            costPerWallUpgrade = wall.costPerWallUpgrade,
            requiredResources = required,
            progressPct = (pct * 10f).roundToInt() / 10f,
            estimatedSessionsRequired = sessionsNeeded,
            sessionsBasis = basis,
            dataSource = wall.dataSource,
            avgNetProfitPerSession = perSession
        )
    }
}
