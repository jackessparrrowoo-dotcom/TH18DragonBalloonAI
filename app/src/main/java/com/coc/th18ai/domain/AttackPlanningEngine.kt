package com.coc.th18ai.domain

import com.coc.th18ai.data.catalog.Th18Catalog
import com.coc.th18ai.data.local.ArmyConfigEntity
import com.coc.th18ai.data.local.HeroLoadoutEntity
import com.coc.th18ai.data.model.*
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Tactical TH18 Balloon + Dragon Rider Attack Strategy Engine.
 * Uses detected/corrected base structures, active Army/Spell/Siege config,
 * and active Hero loadouts (respecting hero availability & upgrade status!).
 */
object AttackPlanningEngine {

    fun buildAttackPlan(
        sourceLabel: String,
        analysisEngine: String,
        imageWidth: Int,
        imageHeight: Int,
        structures: List<ScannedStructure>,
        army: ArmyConfigEntity,
        heroes: List<HeroLoadoutEntity>
    ): BaseAnalysisResult {
        val detectedDefs = structures.mapIndexed { idx, s ->
            val mappedType = when (s.type) {
                VillageStructureType.TOWN_HALL -> DefenseType.TOWN_HALL_18
                VillageStructureType.DEFENSE -> when (idx % 5) {
                    0 -> DefenseType.REVENGE_TOWER
                    1 -> DefenseType.AIR_DEFENSE
                    2 -> DefenseType.SCATTERSHOT
                    3 -> DefenseType.MONOLITH
                    else -> DefenseType.AIR_SWEEPER
                }
                VillageStructureType.WALL -> DefenseType.UNKNOWN_DEFENSE
                else -> DefenseType.RICOCHET_CANNON
            }
            DetectedStructure(
                id = s.id,
                type = mappedType,
                position = NormalizedPoint(s.x, s.y),
                radius = if (s.type == VillageStructureType.TOWN_HALL) 0.06f else 0.042f,
                confidence = s.confidence,
                notes = if (s.verified) "Player-verified" else "Estimated CV detection"
            )
        }

        val thPos = structures.firstOrNull { it.type == VillageStructureType.TOWN_HALL }
            ?.let { NormalizedPoint(it.x, it.y) }
            ?: NormalizedPoint(0.50f, 0.48f)

        val sectorScores = AttackDirection.entries.map { dir ->
            val rad = Math.toRadians(dir.degrees.toDouble())
            val sx = (0.5 + 0.36 * cos(rad)).toFloat().coerceIn(0.08f, 0.92f)
            val sy = (0.5 + 0.36 * sin(rad)).toFloat().coerceIn(0.08f, 0.92f)
            val thDist = hypot(sx - thPos.x, sy - thPos.y)
            val thProximity = max(0f, (1f - thDist * 1.15f)) * 100f
            val nearbyDefs = structures.count {
                it.type == VillageStructureType.DEFENSE && hypot(sx - it.x, sy - it.y) < 0.28f
            }
            val hazardPenalty = nearbyDefs * 7.5f
            val airExposure = (68f - nearbyDefs * 6f).coerceIn(25f, 92f)
            val funnelEase = (76f - nearbyDefs * 5f + (if (thDist < 0.45f) 8f else 0f)).coerceIn(30f, 95f)
            val total = (0.42f * thProximity + 0.28f * airExposure + 0.30f * funnelEase - hazardPenalty * 0.4f)
                .coerceIn(18f, 97f)
            val reason = when {
                thDist < 0.38f && nearbyDefs <= 2 -> "Direct line to TH18 with lighter outer screen."
                nearbyDefs >= 4 -> "Heavy defense cluster here — save Freeze/Totem."
                else -> "Balanced funneling angle into the core."
            }
            SectorScore(dir, total, airExposure, thProximity, funnelEase, hazardPenalty, reason)
        }.sortedByDescending { it.score }

        val bestDir = sectorScores.first().direction
        val rad = Math.toRadians(bestDir.degrees.toDouble())
        val entryX = (0.5 + 0.36 * cos(rad)).toFloat().coerceIn(0.12f, 0.88f)
        val entryY = (0.5 + 0.36 * sin(rad)).toFloat().coerceIn(0.12f, 0.88f)

        // Perpendicular offsets for funneling & wave line
        val perpX = -sin(rad).toFloat()
        val perpY = cos(rad).toFloat()

        val leftFunnel = NormalizedPoint((entryX + perpX * 0.24f).coerceIn(0.08f, 0.92f), (entryY + perpY * 0.24f).coerceIn(0.08f, 0.92f))
        val rightFunnel = NormalizedPoint((entryX - perpX * 0.24f).coerceIn(0.08f, 0.92f), (entryY - perpY * 0.24f).coerceIn(0.08f, 0.92f))

        val balloonCount = army.troopsJson["balloon"] ?: 14
        val dragonRiderCount = army.troopsJson["dragon_rider"] ?: 8
        val siegeDef = Th18Catalog.siegeById(army.siegeId)

        val readyHeroes = heroes.filter { it.isSelectedForBattle && it.isAvailable && it.upgradeStatus != "UPGRADING" }
        val upgradingSelected = heroes.filter { it.isSelectedForBattle && (!it.isAvailable || it.upgradeStatus == "UPGRADING") }

        val hasDragonDuke = readyHeroes.any { it.heroId == "dragon_duke" }
        val funnelZones = listOf(
            FunnelZone("Left Funnel", leftFunnel, "Baby Dragon / King-Queen", "LEFT"),
            FunnelZone(
                "Right Funnel",
                rightFunnel,
                if (hasDragonDuke) "Dragon Duke (SOLO — 3× DPS!)" else "Baby Dragon / Siege Barracks",
                "RIGHT"
            )
        )

        val wave1Loons = max(4, (balloonCount * 0.6f).toInt())
        val wave2Loons = max(0, balloonCount - wave1Loons)
        val balloonDrops = listOf(
            DropMarker("Loon Screen #1", NormalizedPoint((entryX + perpX * 0.12f).coerceIn(0.1f, 0.9f), (entryY + perpY * 0.12f).coerceIn(0.1f, 0.9f)), "Balloon", (wave1Loons + 1) / 2, 1, 0xFF38BDF8),
            DropMarker("Loon Screen #2", NormalizedPoint((entryX - perpX * 0.12f).coerceIn(0.1f, 0.9f), (entryY - perpY * 0.12f).coerceIn(0.1f, 0.9f)), "Balloon", wave1Loons / 2, 1, 0xFF38BDF8),
            DropMarker("Backend Loons", NormalizedPoint((0.5 + (0.5 - entryX) * 0.55f).toFloat().coerceIn(0.12f, 0.88f), (0.5 + (0.5 - entryY) * 0.55f).toFloat().coerceIn(0.12f, 0.88f)), "Balloon", wave2Loons, 3, 0xFF60A5FA)
        ).filter { it.count > 0 }

        val riderMid = NormalizedPoint((entryX * 0.85f + thPos.x * 0.15f), (entryY * 0.85f + thPos.y * 0.15f))
        val dragonRiderDrops = listOf(
            DropMarker("Main Riders", riderMid, "Dragon Rider", max(1, dragonRiderCount / 2), 2, 0xFFA855F7),
            DropMarker("Core Riders", NormalizedPoint((riderMid.x + perpX * 0.08f).coerceIn(0.1f, 0.9f), (riderMid.y + perpY * 0.08f).coerceIn(0.1f, 0.9f)), "Dragon Rider", max(0, dragonRiderCount - max(1, dragonRiderCount / 2)), 2, 0xFFC084FC)
        ).filter { it.count > 0 }

        val coreSpellPos = NormalizedPoint((entryX * 0.45f + thPos.x * 0.55f), (entryY * 0.45f + thPos.y * 0.55f))
        val spellDrops = listOf(
            DropMarker("Rage", NormalizedPoint((entryX * 0.65f + thPos.x * 0.35f), (entryY * 0.65f + thPos.y * 0.35f)), "Rage Spell", army.spellsJson["rage"] ?: 2, 2, 0xFF8B5CF6),
            DropMarker("Totem / Decoy", coreSpellPos, "Totem Spell", army.spellsJson["totem"] ?: 2, 2, 0xFFFBBF24),
            DropMarker("Freeze", NormalizedPoint(thPos.x, thPos.y), "Freeze Spell", army.spellsJson["freeze"] ?: 2, 3, 0xFF22D3EE)
        )

        val siegeDrop = DropMarker(
            siegeDef?.name ?: "Stone Slammer",
            NormalizedPoint(entryX, entryY),
            siegeDef?.name ?: "Stone Slammer",
            1,
            2,
            0xFFF59E0B
        )

        val heroAbilityCues = buildHeroCues(readyHeroes)

        val timeline = buildList {
            add(TacticalTimelineStep(0, "FUNNEL", "Set Left & Right Corners", "Drop Baby Dragon / flank Hero at 0:00 so Dragon Riders track straight into TH18.", "0:00"))
            if (hasDragonDuke) {
                add(TacticalTimelineStep(6, "SOLO FLANK", "Deploy Dragon Duke Isolated", "Keep Dragon Duke outside main air pack to maintain his 3× isolated DPS boost!", "0:06"))
            }
            add(TacticalTimelineStep(14, "ENTRY", "Wave 1: $wave1Loons Balloons + Siege", "Spread Balloons ahead to trigger Seeking Air Mines before dropping ${dragonRiderCount} Dragon Riders + ${siegeDef?.name ?: "Siege"}.", "0:14"))
            add(TacticalTimelineStep(20, "SPELL", "Opening Rage + Minion Cleanup", "Drop Rage on the opening layer and send Minions behind cleared trash.", "0:20"))
            add(TacticalTimelineStep(28, "CORE", "Totem Decoy + Warden Tome", "Place Totem near TH18/Revenge cluster to pull lock-on, then time Eternal Tome for peak burst.", "0:28"))
            add(TacticalTimelineStep(38, "FREEZE", "Freeze High-Threat Defenses", "Freeze Revenge Tower / Monolith / Single Inferno while Riders finish the core.", "0:38"))
            add(TacticalTimelineStep(62, "BACKEND", "Backend RC / Wave 2 Loons", "Release remaining $wave2Loons Balloons & Royal Champion/Haste on the weakest edge.", "1:02"))
            add(TacticalTimelineStep(110, "CLEANUP", "Secure 100% Time Window", "Reserve remaining Archers/Minions for far builder huts/storages.", "1:50"))
        }

        val weaknesses = buildList {
            if (balloonCount < 8) add("Low Balloon count ($balloonCount) — Dragon Riders may absorb Seeking Air Mines directly.")
            if ((army.spellsJson["freeze"] ?: 0) + (army.spellsJson["totem"] ?: 0) < 3) {
                add("Fewer than 3 Freeze/Totem spells — Revenge Tower or Monolith may melt Riders.")
            }
            if (upgradingSelected.isNotEmpty()) {
                val names = upgradingSelected.joinToString { Th18Catalog.heroById(it.heroId)?.shortName ?: it.heroId }
                add("Selected hero(es) unavailable/upgrading: $names — adjust your battle squad!")
            }
            if (hasDragonDuke) {
                add("Dragon Duke risk: letting him drift into main Balloons disables his solo 3× passive.")
            }
            val avgConf = if (structures.isNotEmpty()) structures.map { it.confidence }.average() else 0.0
            if (avgConf < 0.55) {
                add("Low screenshot confidence — verify Air Sweeper facing and TH18 Guardian type manually!")
            }
        }

        val avgConf = if (structures.isNotEmpty()) structures.map { it.confidence }.average().toFloat() else 0.4f

        return BaseAnalysisResult(
            id = "plan_${System.currentTimeMillis()}",
            sourceLabel = sourceLabel,
            analysisEngine = analysisEngine,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            baseBoundsLeft = 0.12f,
            baseBoundsTop = 0.10f,
            baseBoundsRight = 0.88f,
            baseBoundsBottom = 0.90f,
            detectedStructures = detectedDefs,
            sectorScores = sectorScores,
            bestDirection = bestDir,
            confidence = avgConf,
            entryPoints = listOf(NormalizedPoint(entryX, entryY), leftFunnel, rightFunnel),
            funnelZones = funnelZones,
            balloonDrops = balloonDrops,
            dragonRiderDrops = dragonRiderDrops,
            spellDrops = spellDrops,
            siegeDrop = siegeDrop,
            timeline = timeline,
            heroAbilityCues = heroAbilityCues,
            weaknesses = weaknesses,
            summary = "Attack from ${bestDir.label} using $wave1Loons Balloons to sweep traps for $dragonRiderCount Dragon Riders + ${siegeDef?.name ?: "Stone Slammer"}."
        )
    }

    private fun buildHeroCues(readyHeroes: List<HeroLoadoutEntity>): List<AbilityTimingCue> {
        val cues = mutableListOf<AbilityTimingCue>()
        readyHeroes.forEach { loadout ->
            val hero = Th18Catalog.heroById(loadout.heroId) ?: return@forEach
            val eq1 = Th18Catalog.equipmentById(loadout.equipmentSlot1Id)
            val eq2 = Th18Catalog.equipmentById(loadout.equipmentSlot2Id)
            val activeEquip = listOfNotNull(eq1, eq2).firstOrNull { it.isActive } ?: eq1
            val timeSec = when (hero.id) {
                "archer_queen" -> if (activeEquip?.id == "aq_giant_arrow") 3 else 24
                "minion_prince" -> 26
                "grand_warden" -> 30
                "dragon_duke" -> 42
                "barbarian_king" -> 18
                "royal_champion" -> 65
                else -> 35
            }
            val priority = if (hero.id == "grand_warden" || hero.id == "minion_prince") "CRITICAL" else "HIGH"
            cues.add(
                AbilityTimingCue(
                    heroId = hero.id,
                    heroName = hero.name,
                    equipmentName = activeEquip?.name ?: "Active Ability",
                    triggerAtSec = timeSec,
                    condition = activeEquip?.triggerTimingHint ?: hero.roleSummary,
                    priority = priority
                )
            )
        }
        return cues.sortedBy { it.triggerAtSec }
    }
}
