package com.coc.th18ai.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

data class HealthResponse(
    val status: String,
    val service: String,
    @SerializedName("vision_engine") val visionEngine: String,
    @SerializedName("opencv_available") val opencvAvailable: Boolean,
    val disclaimer: String
)

data class AnalyzeImageJsonRequest(
    @SerializedName("image_base64") val imageBase64: String,
    val label: String = "Scanned Village",
    @SerializedName("army_replacement_cost") val armyReplacementCost: Long = 0,
    @SerializedName("spell_replacement_cost") val spellReplacementCost: Long = 0,
    @SerializedName("min_consider_score") val minConsiderScore: Long = 450_000,
    @SerializedName("apply_estimate") val applyEstimate: Boolean = false
)

data class ApiStructureDto(
    val id: String,
    val type: String,
    val label: String,
    val x: Float,
    val y: Float,
    val confidence: Float,
    val verified: Boolean = false
)

data class ApiEntryPointDto(
    val label: String,
    val x: Float,
    val y: Float,
    val score: Float,
    val reason: String
)

data class ApiVillageDto(
    val id: Long,
    val label: String,
    @SerializedName("engine_used") val engineUsed: String,
    val structures: List<ApiStructureDto>,
    @SerializedName("estimated_gold") val estimatedGold: Long,
    @SerializedName("estimated_elixir") val estimatedElixir: Long,
    @SerializedName("estimated_dark_elixir") val estimatedDarkElixir: Long,
    @SerializedName("is_verified") val isVerified: Boolean,
    @SerializedName("detection_confidence") val detectionConfidence: Float,
    @SerializedName("difficulty_score") val difficultyScore: Float,
    @SerializedName("difficulty_label") val difficultyLabel: String,
    @SerializedName("risk_penalty") val riskPenalty: Long,
    @SerializedName("village_score") val villageScore: Long,
    val recommendation: String,
    @SerializedName("entry_points") val entryPoints: List<ApiEntryPointDto>
)

data class AnalyzeVillageResponse(
    val village: ApiVillageDto,
    @SerializedName("wall_coverage_ratio") val wallCoverageRatio: Float,
    val disclaimer: String
)

data class WallAnalysisDto(
    @SerializedName("engine_used") val engineUsed: String,
    @SerializedName("total_walls") val totalWalls: Int,
    @SerializedName("estimated_max_level_walls") val estimatedMaxLevelWalls: Int,
    @SerializedName("estimated_remaining_walls") val estimatedRemainingWalls: Int,
    @SerializedName("detection_confidence") val detectionConfidence: Float,
    val note: String
)

data class WallProgressDto(
    @SerializedName("total_walls") val totalWalls: Int,
    @SerializedName("max_level_walls") val maxLevelWalls: Int,
    @SerializedName("remaining_walls") val remainingWalls: Int,
    @SerializedName("current_wall_level") val currentWallLevel: Int,
    @SerializedName("max_wall_level") val maxWallLevel: Int,
    @SerializedName("cost_per_wall_upgrade") val costPerWallUpgrade: Long,
    @SerializedName("required_resources") val requiredResources: Long,
    @SerializedName("progress_pct") val progressPct: Float,
    @SerializedName("estimated_sessions_required") val estimatedSessionsRequired: Int,
    @SerializedName("sessions_basis") val sessionsBasis: String
)

data class AnalyzeWallResponse(
    @SerializedName("wall_analysis") val wallAnalysis: WallAnalysisDto,
    @SerializedName("wall_progress") val wallProgress: WallProgressDto
)

data class FarmingRecordApiRequest(
    @SerializedName("village_id") val villageId: Long? = null,
    @SerializedName("village_label") val villageLabel: String = "",
    @SerializedName("gold_before") val goldBefore: Long,
    @SerializedName("gold_after") val goldAfter: Long,
    @SerializedName("elixir_before") val elixirBefore: Long,
    @SerializedName("elixir_after") val elixirAfter: Long,
    @SerializedName("dark_before") val darkBefore: Long,
    @SerializedName("dark_after") val darkAfter: Long,
    @SerializedName("army_cost") val armyCost: Long = 0,
    @SerializedName("spell_cost") val spellCost: Long = 0,
    val stars: Int = 0,
    @SerializedName("destruction_pct") val destructionPct: Int = 0,
    @SerializedName("army_used") val armyUsed: String = "Balloon + Dragon Rider",
    val notes: String = ""
)

data class FarmingRecommendApiRequest(
    @SerializedName("army_replacement_cost") val armyReplacementCost: Long = 0,
    @SerializedName("spell_replacement_cost") val spellReplacementCost: Long = 0,
    @SerializedName("risk_penalty_per_threat_point") val riskPenaltyPerThreatPoint: Long = 4_500,
    @SerializedName("min_consider_score") val minConsiderScore: Long = 450_000
)

data class ResourceEstimateResponse(
    @SerializedName("data_status") val dataStatus: String,
    @SerializedName("estimated_gold") val estimatedGold: Long,
    @SerializedName("estimated_elixir") val estimatedElixir: Long,
    @SerializedName("estimated_dark_elixir") val estimatedDarkElixir: Long,
    @SerializedName("combined_gold_elixir") val combinedGoldElixir: Long,
    @SerializedName("estimated_net_before_risk") val estimatedNetBeforeRisk: Long
)

interface Th18ApiService {
    @GET("health")
    suspend fun health(): HealthResponse

    @POST("analyze-village")
    suspend fun analyzeVillage(@Body request: AnalyzeImageJsonRequest): AnalyzeVillageResponse

    @POST("analyze-wall")
    suspend fun analyzeWall(@Body request: AnalyzeImageJsonRequest): AnalyzeWallResponse

    @POST("farming/record")
    suspend fun recordFarming(@Body request: FarmingRecordApiRequest): Map<String, Any>

    @POST("farming/recommend")
    suspend fun recommendVillages(@Body request: FarmingRecommendApiRequest): Map<String, Any>

    @GET("farming/statistics")
    suspend fun farmingStatistics(): Map<String, Any>

    @GET("attack/strategy")
    suspend fun attackStrategy(
        @Query("village_id") villageId: Long? = null,
        @Query("balloons") balloons: Int = 14,
        @Query("dragon_riders") dragonRiders: Int = 8,
        @Query("siege") siege: String = "Stone Slammer"
    ): Map<String, Any>

    @GET("wall-progress")
    suspend fun wallProgress(): WallProgressDto

    @GET("resource-estimate")
    suspend fun resourceEstimate(
        @Query("gold_storages") goldStorages: Int = 4,
        @Query("elixir_storages") elixirStorages: Int = 4,
        @Query("collectors_mines") collectorsMines: Int = 6
    ): ResourceEstimateResponse
}

object ApiClient {
    const val DEFAULT_BASE_URL = "http://10.0.2.2:8000/"

    @Volatile
    private var currentUrl: String = DEFAULT_BASE_URL
    @Volatile
    private var cachedService: Th18ApiService? = null

    fun service(baseUrl: String = currentUrl): Th18ApiService {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        if (cachedService == null || currentUrl != normalized) {
            synchronized(this) {
                currentUrl = normalized
                val client = OkHttpClient.Builder()
                    .connectTimeout(4, TimeUnit.SECONDS)
                    .readTimeout(12, TimeUnit.SECONDS)
                    .build()
                cachedService = Retrofit.Builder()
                    .baseUrl(normalized)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(Th18ApiService::class.java)
            }
        }
        return cachedService!!
    }
}
