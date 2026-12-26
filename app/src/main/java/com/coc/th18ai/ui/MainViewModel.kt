package com.coc.th18ai.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.coc.th18ai.data.catalog.Th18Catalog
import com.coc.th18ai.data.local.*
import com.coc.th18ai.data.model.*
import com.coc.th18ai.data.remote.AnalyzeImageJsonRequest
import com.coc.th18ai.data.remote.ApiClient
import com.coc.th18ai.data.repository.Th18Repository
import com.coc.th18ai.domain.AttackPlanningEngine
import com.coc.th18ai.domain.FarmingPlannerEngine
import com.coc.th18ai.service.OverlayStateController
import com.coc.th18ai.vision.VillageScreenAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

data class ActiveScanState(
    val villageId: Long = 0,
    val label: String = "Ready to Scan",
    val bitmap: Bitmap? = null,
    val structures: List<ScannedStructure> = emptyList(),
    val entryPoints: List<VillageEntryPoint> = emptyList(),
    val engineUsed: String = "kotlin-hsv-heuristic",
    val wallCoverageRatio: Float = 0f,
    val estimatedGold: Long = 0,
    val estimatedElixir: Long = 0,
    val estimatedDarkElixir: Long = 0,
    val detectionConfidence: Float = 0f,
    val isVerified: Boolean = false,
    val isScanning: Boolean = false,
    val backendStatus: String = "On-device mode (optional FastAPI server ready)"
)

class MainViewModel(
    private val repository: Th18Repository,
    private val tfliteAvailable: Boolean
) : ViewModel() {

    val armies: StateFlow<List<ArmyConfigEntity>> = repository.armies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val activeArmy: StateFlow<ArmyConfigEntity?> = repository.activeArmy
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val heroLoadouts: StateFlow<List<HeroLoadoutEntity>> = repository.heroLoadouts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val savedStrategies: StateFlow<List<SavedStrategyEntity>> = repository.savedStrategies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val replayLogs: StateFlow<List<ReplayLogEntity>> = repository.replayLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val analyzedVillages: StateFlow<List<AnalyzedVillageEntity>> = repository.analyzedVillages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val farmingSessions: StateFlow<List<FarmingSessionEntity>> = repository.farmingSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val wallEntity: StateFlow<WallProgressEntity> = repository.wallProgress
        .map { it ?: WallProgressEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WallProgressEntity())

    private val _scoringConfig = MutableStateFlow(FarmingScoringConfig())
    val scoringConfig: StateFlow<FarmingScoringConfig> = _scoringConfig.asStateFlow()

    val farmingStats: StateFlow<FarmingStatsSummary> = farmingSessions
        .map { FarmingPlannerEngine.computeFarmingStats(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FarmingPlannerEngine.computeFarmingStats(emptyList()))

    val wallReport: StateFlow<WallProgressReport> = combine(wallEntity, farmingStats) { w, st ->
        FarmingPlannerEngine.computeWallReport(w, st)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        FarmingPlannerEngine.computeWallReport(WallProgressEntity(), FarmingPlannerEngine.computeFarmingStats(emptyList()))
    )

    private val _scanState = MutableStateFlow(ActiveScanState())
    val scanState: StateFlow<ActiveScanState> = _scanState.asStateFlow()

    private val _attackPlan = MutableStateFlow<BaseAnalysisResult?>(null)
    val attackPlan: StateFlow<BaseAnalysisResult?> = _attackPlan.asStateFlow()

    private val _backendUrl = MutableStateFlow(ApiClient.DEFAULT_BASE_URL)
    val backendUrl: StateFlow<String> = _backendUrl.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Initialize sample scan & attack plan immediately so UI is rich on first open
            val sampleBmp = VillageScreenAnalyzer.createSampleTh18VillageBitmap()
            analyzeVillageBitmap(sampleBmp, "Sample TH18 Blueprint", useBackend = false)
        }
        viewModelScope.launch {
            combine(activeArmy, heroLoadouts, attackPlan) { army, heroes, plan ->
                Triple(army, heroes, plan)
            }.collect { (army, heroes, plan) ->
                if (army != null) {
                    val loons = army.troopsJson["balloon"] ?: 0
                    val riders = army.troopsJson["dragon_rider"] ?: 0
                    val siege = Th18Catalog.siegeById(army.siegeId)?.name ?: "Siege"
                    val readyHeroes = heroes.filter { it.isSelectedForBattle && it.isAvailable && it.upgradeStatus != "UPGRADING" }
                        .joinToString(" · ") { Th18Catalog.heroById(it.heroId)?.shortName ?: it.heroId }
                    OverlayStateController.updateSummaries(
                        strategySummary = plan?.summary ?: "${loons} Loons + ${riders} Dragon Riders + $siege",
                        armySummary = "$loons Loons · $riders Dragon Riders · $siege",
                        heroSummary = readyHeroes.ifBlank { "No ready battle heroes selected" },
                        spellSummary = army.spellsJson.entries.filter { it.value > 0 }
                            .joinToString(" · ") { "${it.value}× ${Th18Catalog.spellById(it.key)?.name?.removeSuffix(" Spell") ?: it.key}" }
                    )
                }
            }
        }
    }

    fun clearToast() { _toastMessage.value = null }
    fun setBackendUrl(url: String) { _backendUrl.value = url.trim() }

    fun updateScoringConfig(config: FarmingScoringConfig) {
        _scoringConfig.value = config
    }

    fun analyzeVillageBitmap(bitmap: Bitmap, label: String, useBackend: Boolean = false) {
        _scanState.value = _scanState.value.copy(isScanning = true, bitmap = bitmap, label = label)
        viewModelScope.launch(Dispatchers.Default) {
            if (useBackend) {
                val remoteOk = tryAnalyzeWithBackend(bitmap, label)
                if (remoteOk) return@launch
            }
            val output = VillageScreenAnalyzer.analyzeBitmap(bitmap, tfliteAvailable)
            val savedId = repository.saveScannedVillage(
                label = label,
                engineUsed = output.engineUsed,
                structures = output.structures,
                wallCoverageRatio = output.wallCoverageRatio,
                scoringConfig = _scoringConfig.value
            )
            _scanState.value = ActiveScanState(
                villageId = savedId,
                label = label,
                bitmap = bitmap,
                structures = output.structures,
                entryPoints = output.entryPoints,
                engineUsed = output.engineUsed,
                wallCoverageRatio = output.wallCoverageRatio,
                estimatedGold = output.estimatedGold,
                estimatedElixir = output.estimatedElixir,
                estimatedDarkElixir = output.estimatedDarkElixir,
                detectionConfidence = output.detectionConfidence,
                isVerified = false,
                isScanning = false,
                backendStatus = if (useBackend) "Backend unreachable — used on-device analyzer" else "On-device CV ready"
            )
            regenerateAttackPlan(label, output.engineUsed, output.imageWidth, output.imageHeight, output.structures)
        }
    }

    private suspend fun tryAnalyzeWithBackend(bitmap: Bitmap, label: String): Boolean {
        return runCatching {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, stream)
            val b64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            val cfg = _scoringConfig.value
            val resp = ApiClient.service(_backendUrl.value).analyzeVillage(
                AnalyzeImageJsonRequest(
                    imageBase64 = b64,
                    label = label,
                    armyReplacementCost = cfg.estimatedArmyReplacementCost,
                    spellReplacementCost = cfg.estimatedSpellReplacementCost,
                    minConsiderScore = cfg.minConsiderScore
                )
            )
            val v = resp.village
            val structs = v.structures.map {
                ScannedStructure(it.id, VillageStructureType.fromApiKey(it.type), it.label, it.x, it.y, it.confidence, it.verified)
            }
            val entries = v.entryPoints.map { VillageEntryPoint(it.label, it.x, it.y, it.score, it.reason) }
            val savedId = repository.saveScannedVillage(
                label = v.label,
                engineUsed = v.engineUsed,
                structures = structs,
                wallCoverageRatio = resp.wallCoverageRatio,
                scoringConfig = cfg,
                isVerified = v.isVerified
            )
            _scanState.value = ActiveScanState(
                villageId = savedId,
                label = v.label,
                bitmap = bitmap,
                structures = structs,
                entryPoints = entries,
                engineUsed = v.engineUsed,
                wallCoverageRatio = resp.wallCoverageRatio,
                estimatedGold = v.estimatedGold,
                estimatedElixir = v.estimatedElixir,
                estimatedDarkElixir = v.estimatedDarkElixir,
                detectionConfidence = v.detectionConfidence,
                isVerified = v.isVerified,
                isScanning = false,
                backendStatus = "Connected to Python FastAPI (${v.engineUsed})"
            )
            regenerateAttackPlan(v.label, v.engineUsed, bitmap.width, bitmap.height, structs)
            true
        }.getOrDefault(false)
    }

    fun checkBackendHealth() {
        viewModelScope.launch {
            val status = runCatching {
                val h = ApiClient.service(_backendUrl.value).health()
                "Online: ${h.visionEngine} (OpenCV: ${h.opencvAvailable})"
            }.getOrElse { "Offline (${it.localizedMessage ?: "unreachable"}) — using on-device mode" }
            _scanState.value = _scanState.value.copy(backendStatus = status)
            _toastMessage.value = status
        }
    }

    fun updateScannedStructure(updated: ScannedStructure) {
        val cur = _scanState.value
        val newList = cur.structures.map { if (it.id == updated.id) updated.copy(verified = true) else it }
        applyCorrectedStructures(newList)
    }

    fun addManualStructure(type: VillageStructureType, x: Float = 0.5f, y: Float = 0.5f, customGold: Long? = null, customElixir: Long? = null) {
        val cur = _scanState.value
        val next = ScannedStructure(
            id = "manual_${System.currentTimeMillis()}",
            type = type,
            label = "${type.displayName} (Verified)",
            x = x.coerceIn(0.05f, 0.95f),
            y = y.coerceIn(0.05f, 0.95f),
            confidence = 1f,
            verified = true,
            customGold = customGold,
            customElixir = customElixir
        )
        applyCorrectedStructures(cur.structures + next)
    }

    fun removeStructure(id: String) {
        applyCorrectedStructures(_scanState.value.structures.filterNot { it.id == id })
    }

    private fun applyCorrectedStructures(newList: List<ScannedStructure>) {
        val cur = _scanState.value
        val (gold, elixir, dark) = FarmingPlannerEngine.estimateLoot(newList)
        val entries = FarmingPlannerEngine.computeEntryPoints(newList)
        _scanState.value = cur.copy(
            structures = newList,
            entryPoints = entries,
            estimatedGold = gold,
            estimatedElixir = elixir,
            estimatedDarkElixir = dark,
            detectionConfidence = if (newList.isNotEmpty()) newList.map { it.confidence }.average().toFloat() else 0f,
            isVerified = true
        )
        viewModelScope.launch {
            repository.saveScannedVillage(
                label = cur.label,
                engineUsed = cur.engineUsed,
                structures = newList,
                wallCoverageRatio = cur.wallCoverageRatio,
                scoringConfig = _scoringConfig.value,
                isVerified = true,
                existingId = cur.villageId,
                notes = "Manually verified by player."
            )
            regenerateAttackPlan(cur.label, cur.engineUsed, cur.bitmap?.width ?: 640, cur.bitmap?.height ?: 400, newList)
            _toastMessage.value = "Detection updated & marked VERIFIED"
        }
    }

    fun loadVillageForPlanning(entity: AnalyzedVillageEntity) {
        val structs = repository.parseStructures(entity.structuresJson)
        val entries = repository.parseEntryPoints(entity.entryPointsJson)
        _scanState.value = _scanState.value.copy(
            villageId = entity.id,
            label = entity.label,
            structures = structs,
            entryPoints = entries,
            engineUsed = entity.engineUsed,
            wallCoverageRatio = entity.wallCoverageRatio,
            estimatedGold = entity.estimatedGold,
            estimatedElixir = entity.estimatedElixir,
            estimatedDarkElixir = entity.estimatedDarkElixir,
            detectionConfidence = entity.detectionConfidence,
            isVerified = entity.isVerified
        )
        viewModelScope.launch {
            regenerateAttackPlan(entity.label, entity.engineUsed, 640, 400, structs)
        }
    }

    private suspend fun regenerateAttackPlan(
        label: String,
        engine: String,
        width: Int,
        height: Int,
        structures: List<ScannedStructure>
    ) {
        val army = repository.getActiveArmyOnce() ?: return
        val heroes = repository.getHeroLoadoutsOnce()
        _attackPlan.value = AttackPlanningEngine.buildAttackPlan(label, engine, width, height, structures, army, heroes)
    }

    fun refreshAttackPlan() {
        val cur = _scanState.value
        viewModelScope.launch {
            regenerateAttackPlan(cur.label, cur.engineUsed, cur.bitmap?.width ?: 640, cur.bitmap?.height ?: 400, cur.structures)
        }
    }

    fun saveCurrentStrategy() {
        val plan = _attackPlan.value ?: return
        val armyName = activeArmy.value?.name ?: "Custom Army"
        viewModelScope.launch {
            repository.saveStrategy(plan, armyName)
            _toastMessage.value = "Saved attack strategy to History"
        }
    }

    fun deleteStrategy(id: Long) = viewModelScope.launch { repository.deleteStrategy(id) }
    fun deleteVillage(id: Long) = viewModelScope.launch { repository.deleteVillage(id) }

    fun saveArmy(entity: ArmyConfigEntity) = viewModelScope.launch {
        repository.saveArmy(entity, setActive = true)
        refreshAttackPlan()
        _toastMessage.value = "Army saved & activated"
    }

    fun applyPreset(preset: ArmyPreset) = viewModelScope.launch {
        repository.applyPreset(preset)
        refreshAttackPlan()
        _toastMessage.value = "Loaded preset: ${preset.name}"
    }

    fun saveHero(loadout: HeroLoadoutEntity) = viewModelScope.launch {
        repository.saveHero(loadout)
        refreshAttackPlan()
    }

    fun recordFarmingSession(session: FarmingSessionEntity) = viewModelScope.launch {
        repository.recordFarmingSession(session)
        _toastMessage.value = "Logged session (Net: %,d)".format(session.netProfit)
    }

    fun deleteFarmingSession(id: Long) = viewModelScope.launch { repository.deleteFarmingSession(id) }

    fun updateWallProgress(entity: WallProgressEntity) = viewModelScope.launch {
        repository.updateWallProgress(entity)
        _toastMessage.value = "Wall progress updated (${entity.maxLevelWalls}/${entity.totalWalls})"
    }

    fun estimateWallFromCurrentScan() {
        val cur = _scanState.value
        val total = wallEntity.value.totalWalls
        val estMaxed = (cur.wallCoverageRatio * total * 1.4f).toInt().coerceIn(0, total)
        updateWallProgress(
            wallEntity.value.copy(
                maxLevelWalls = estMaxed,
                dataSource = "estimated_cv (verify manually)"
            )
        )
    }

    fun logReplay(entry: ReplayLogEntity) = viewModelScope.launch {
        repository.logReplay(entry)
        _toastMessage.value = "Replay logged (${entry.stars}★ · ${entry.destructionPercent}%)"
    }

    fun deleteReplay(id: Long) = viewModelScope.launch { repository.deleteReplay(id) }

    class Factory(
        private val repository: Th18Repository,
        private val tfliteAvailable: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(repository, tfliteAvailable) as T
    }
}
