package com.coc.th18ai.data.repository

import com.coc.th18ai.data.catalog.Th18Catalog
import com.coc.th18ai.data.local.*
import com.coc.th18ai.data.model.*
import com.coc.th18ai.domain.FarmingPlannerEngine
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

class Th18Repository(
    private val db: AppDatabase,
    private val gson: Gson = Gson()
) {
    val armies: Flow<List<ArmyConfigEntity>> = db.armyConfigDao().observeAll()
    val activeArmy: Flow<ArmyConfigEntity?> = db.armyConfigDao().observeActive()
    val heroLoadouts: Flow<List<HeroLoadoutEntity>> = db.heroLoadoutDao().observeAll()
    val savedStrategies: Flow<List<SavedStrategyEntity>> = db.savedStrategyDao().observeAll()
    val replayLogs: Flow<List<ReplayLogEntity>> = db.replayLogDao().observeAll()
    val analyzedVillages: Flow<List<AnalyzedVillageEntity>> = db.analyzedVillageDao().observeRanked()
    val farmingSessions: Flow<List<FarmingSessionEntity>> = db.farmingSessionDao().observeAll()
    val wallProgress: Flow<WallProgressEntity?> = db.wallProgressDao().observe()

    suspend fun ensureSeeded() {
        if (db.armyConfigDao().count() == 0) {
            Th18Catalog.recommendedPresets.forEachIndexed { idx, preset ->
                db.armyConfigDao().upsert(
                    ArmyConfigEntity(
                        name = preset.name,
                        isActive = idx == 0,
                        troopsJson = preset.troops,
                        spellsJson = preset.spells,
                        ccTroopsJson = preset.ccTroops,
                        ccSpellsJson = preset.ccSpells,
                        siegeId = preset.siegeId,
                        ccSiegeId = preset.ccSiegeId
                    )
                )
            }
        }
        if (db.heroLoadoutDao().count() == 0) {
            db.heroLoadoutDao().upsertAll(defaultHeroLoadouts())
        }
        if (db.wallProgressDao().getOnce() == null) {
            db.wallProgressDao().upsert(WallProgressEntity())
        }
        if (db.farmingSessionDao().count() == 0) {
            listOf(
                FarmingSessionEntity(
                    villageLabel = "Sample · Exposed Storage Ring",
                    goldBefore = 4_200_000, goldAfter = 5_150_000,
                    elixirBefore = 3_800_000, elixirAfter = 4_680_000,
                    darkBefore = 180_000, darkAfter = 191_200,
                    armyCost = 0, spellCost = 0,
                    stars = 3, destructionPercent = 100,
                    armyUsed = "TH18 Dragon Rider Balloon Totem",
                    notes = "Clean funnel from SW; Dragon Duke solo cleared East."
                ),
                FarmingSessionEntity(
                    villageLabel = "Sample · Anti-Air Box",
                    goldBefore = 5_150_000, goldAfter = 5_820_000,
                    elixirBefore = 4_680_000, elixirAfter = 5_310_000,
                    darkBefore = 191_200, darkAfter = 199_400,
                    armyCost = 0, spellCost = 0,
                    stars = 2, destructionPercent = 84,
                    armyUsed = "Blimp Clone + Dragon Rider Sweep",
                    notes = "Sweeper stalled Balloons near core; good loot anyway."
                )
            ).forEach { db.farmingSessionDao().insert(it) }
        }
        if (db.analyzedVillageDao().count() == 0) {
            val sampleStructs1 = listOf(
                ScannedStructure("town_hall_1", VillageStructureType.TOWN_HALL, "TH18 Core", 0.50f, 0.48f, 0.72f),
                ScannedStructure("gold_1", VillageStructureType.GOLD_STORAGE, "Gold Storage #1", 0.28f, 0.36f, 0.68f),
                ScannedStructure("gold_2", VillageStructureType.GOLD_STORAGE, "Gold Storage #2", 0.72f, 0.62f, 0.64f),
                ScannedStructure("elixir_1", VillageStructureType.ELIXIR_STORAGE, "Elixir Storage #1", 0.70f, 0.36f, 0.66f),
                ScannedStructure("elixir_2", VillageStructureType.ELIXIR_STORAGE, "Elixir Storage #2", 0.28f, 0.62f, 0.62f),
                ScannedStructure("collector_1", VillageStructureType.COLLECTOR_MINE, "Collectors (Outer)", 0.20f, 0.50f, 0.55f),
                ScannedStructure("collector_2", VillageStructureType.COLLECTOR_MINE, "Mines (Outer)", 0.80f, 0.50f, 0.55f),
                ScannedStructure("def_1", VillageStructureType.DEFENSE, "Defense Cluster #1", 0.38f, 0.30f, 0.60f),
                ScannedStructure("def_2", VillageStructureType.DEFENSE, "Defense Cluster #2", 0.62f, 0.30f, 0.60f),
                ScannedStructure("def_3", VillageStructureType.DEFENSE, "Defense Cluster #3", 0.50f, 0.70f, 0.58f)
            )
            saveScannedVillage(
                label = "Sample TH18 · Rich Collector Ring",
                engineUsed = "sample-blueprint",
                structures = sampleStructs1,
                wallCoverageRatio = 0.24f,
                scoringConfig = FarmingScoringConfig(),
                notes = "Illustrative estimated sample — scan your own screenshot to replace."
            )
        }
        if (db.replayLogDao().count() == 0) {
            listOf(
                ReplayLogEntity(
                    baseName = "War #4 · Diamond Ring TH18",
                    stars = 3, destructionPercent = 100,
                    armyUsed = "TH18 Dragon Rider Balloon Totem",
                    directionUsed = "South-West (7–8 o'clock)",
                    failureReason = "None",
                    notes = "Early Totem pulled Revenge Tower & Guardian Smasher away from Riders."
                ),
                ReplayLogEntity(
                    baseName = "Legends · Anti-Air Box",
                    stars = 2, destructionPercent = 87,
                    armyUsed = "Blimp Clone + Dragon Rider Sweep",
                    directionUsed = "North-East (1–2 o'clock)",
                    failureReason = "Sweeper Headwind + Early Tome",
                    notes = "Pushed directly into Air Sweeper; lost 4 Balloons before reaching TH18."
                )
            ).forEach { db.replayLogDao().insert(it) }
        }
    }

    suspend fun getActiveArmyOnce(): ArmyConfigEntity? = db.armyConfigDao().getActiveOnce()
    suspend fun getHeroLoadoutsOnce(): List<HeroLoadoutEntity> = db.heroLoadoutDao().getAllOnce()

    suspend fun saveArmy(entity: ArmyConfigEntity, setActive: Boolean = true): Long {
        if (setActive) db.armyConfigDao().clearActive()
        return db.armyConfigDao().upsert(entity.copy(isActive = setActive, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun activateArmy(army: ArmyConfigEntity) {
        db.armyConfigDao().clearActive()
        db.armyConfigDao().upsert(army.copy(isActive = true, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun applyPreset(preset: ArmyPreset) {
        db.armyConfigDao().clearActive()
        db.armyConfigDao().upsert(
            ArmyConfigEntity(
                name = preset.name,
                isActive = true,
                troopsJson = preset.troops,
                spellsJson = preset.spells,
                ccTroopsJson = preset.ccTroops,
                ccSpellsJson = preset.ccSpells,
                siegeId = preset.siegeId,
                ccSiegeId = preset.ccSiegeId
            )
        )
    }

    suspend fun deleteArmy(id: Long) = db.armyConfigDao().deleteById(id)
    suspend fun saveHero(loadout: HeroLoadoutEntity) = db.heroLoadoutDao().upsert(loadout)

    suspend fun saveScannedVillage(
        label: String,
        engineUsed: String,
        structures: List<ScannedStructure>,
        wallCoverageRatio: Float,
        scoringConfig: FarmingScoringConfig,
        isVerified: Boolean = false,
        overrideGold: Long? = null,
        overrideElixir: Long? = null,
        overrideDark: Long? = null,
        existingId: Long = 0,
        notes: String = ""
    ): Long {
        val (estGold, estElixir, estDark) = FarmingPlannerEngine.estimateLoot(structures)
        val gold = overrideGold ?: estGold
        val elixir = overrideElixir ?: estElixir
        val dark = overrideDark ?: estDark
        val scoreInfo = FarmingPlannerEngine.scoreVillage(gold, elixir, structures, scoringConfig)
        val entries = FarmingPlannerEngine.computeEntryPoints(structures)
        val avgConf = if (structures.isNotEmpty()) structures.map { it.confidence }.average().toFloat() else 0f

        return db.analyzedVillageDao().upsert(
            AnalyzedVillageEntity(
                id = existingId,
                label = label,
                engineUsed = engineUsed,
                structuresJson = gson.toJson(structures),
                entryPointsJson = gson.toJson(entries),
                estimatedGold = gold,
                estimatedElixir = elixir,
                estimatedDarkElixir = dark,
                isVerified = isVerified,
                detectionConfidence = avgConf,
                wallCoverageRatio = wallCoverageRatio,
                difficultyScore = scoreInfo.difficultyScore,
                difficultyLabel = scoreInfo.difficultyLabel,
                riskPenalty = scoreInfo.riskPenalty,
                armyReplacementCost = scoreInfo.armyCost,
                spellReplacementCost = scoreInfo.spellCost,
                villageScore = scoreInfo.villageScore,
                recommendation = scoreInfo.recommendation,
                notes = notes
            )
        )
    }

    fun parseStructures(json: String): List<ScannedStructure> {
        if (json.isBlank()) return emptyList()
        val type = object : TypeToken<List<ScannedStructure>>() {}.type
        return runCatching { gson.fromJson<List<ScannedStructure>>(json, type) }.getOrDefault(emptyList())
    }

    fun parseEntryPoints(json: String): List<VillageEntryPoint> {
        if (json.isBlank()) return emptyList()
        val type = object : TypeToken<List<VillageEntryPoint>>() {}.type
        return runCatching { gson.fromJson<List<VillageEntryPoint>>(json, type) }.getOrDefault(emptyList())
    }

    suspend fun deleteVillage(id: Long) = db.analyzedVillageDao().deleteById(id)

    suspend fun recordFarmingSession(session: FarmingSessionEntity): Long =
        db.farmingSessionDao().insert(session)

    suspend fun deleteFarmingSession(id: Long) = db.farmingSessionDao().deleteById(id)

    suspend fun updateWallProgress(entity: WallProgressEntity) =
        db.wallProgressDao().upsert(entity.copy(id = 1, updatedAtMs = System.currentTimeMillis()))

    suspend fun saveStrategy(result: BaseAnalysisResult, armyName: String): Long =
        db.savedStrategyDao().insert(
            SavedStrategyEntity(
                title = result.sourceLabel,
                bestDirection = result.bestDirection.label,
                confidence = result.confidence,
                armyName = armyName,
                analysisJson = gson.toJson(result)
            )
        )

    fun parseStrategy(entity: SavedStrategyEntity): BaseAnalysisResult? =
        runCatching { gson.fromJson(entity.analysisJson, BaseAnalysisResult::class.java) }.getOrNull()

    suspend fun deleteStrategy(id: Long) = db.savedStrategyDao().deleteById(id)
    suspend fun logReplay(entry: ReplayLogEntity): Long = db.replayLogDao().insert(entry)
    suspend fun deleteReplay(id: Long) = db.replayLogDao().deleteById(id)

    private fun defaultHeroLoadouts(): List<HeroLoadoutEntity> = listOf(
        HeroLoadoutEntity("grand_warden", 85, true, "gw_eternal_tome", 18, "gw_healing_tome", 18, "sneezy", true, "READY"),
        HeroLoadoutEntity("minion_prince", 95, true, "mp_dark_orb", 27, "mp_dark_crown", 27, "phoenix", true, "READY"),
        HeroLoadoutEntity("dragon_duke", 25, true, "dd_fire_heart", 27, "dd_stun_blaster", 24, "angry_jelly", true, "READY"),
        HeroLoadoutEntity("royal_champion", 55, true, "rc_electro_boots", 27, "rc_rocket_spear", 27, "spirit_fox", true, "READY"),
        HeroLoadoutEntity("archer_queen", 110, false, "aq_giant_arrow", 18, "aq_action_figure", 27, "unicorn", true, "READY"),
        HeroLoadoutEntity("barbarian_king", 110, false, "bk_spiky_ball", 27, "bk_eq_boots", 18, "yak", false, "UPGRADING", "Lv 109 → 110")
    )
}
