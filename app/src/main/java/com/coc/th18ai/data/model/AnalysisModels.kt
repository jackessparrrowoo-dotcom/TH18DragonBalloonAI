package com.coc.th18ai.data.model

data class NormalizedPoint(val x: Float, val y: Float)

data class DetectedStructure(
    val id: String,
    val type: DefenseType,
    val position: NormalizedPoint,
    val radius: Float,
    val confidence: Float,
    val notes: String = ""
)

data class FunnelZone(
    val label: String,
    val point: NormalizedPoint,
    val recommendedUnit: String,
    val side: String
)

data class DropMarker(
    val label: String,
    val position: NormalizedPoint,
    val unitType: String,
    val count: Int,
    val waveOrder: Int,
    val colorHex: Long
)

data class TacticalTimelineStep(
    val timeSec: Int,
    val phase: String,
    val actionTitle: String,
    val detail: String,
    val badge: String
)

data class AbilityTimingCue(
    val heroId: String,
    val heroName: String,
    val equipmentName: String,
    val triggerAtSec: Int,
    val condition: String,
    val priority: String
)

data class SectorScore(
    val direction: AttackDirection,
    val score: Float,
    val airDefenseExposure: Float,
    val thProximity: Float,
    val funnelEase: Float,
    val hazardPenalty: Float,
    val reason: String
)

data class BaseAnalysisResult(
    val id: String,
    val sourceLabel: String,
    val analysisEngine: String,
    val imageWidth: Int,
    val imageHeight: Int,
    val baseBoundsLeft: Float,
    val baseBoundsTop: Float,
    val baseBoundsRight: Float,
    val baseBoundsBottom: Float,
    val detectedStructures: List<DetectedStructure>,
    val sectorScores: List<SectorScore>,
    val bestDirection: AttackDirection,
    val confidence: Float,
    val entryPoints: List<NormalizedPoint>,
    val funnelZones: List<FunnelZone>,
    val balloonDrops: List<DropMarker>,
    val dragonRiderDrops: List<DropMarker>,
    val spellDrops: List<DropMarker>,
    val siegeDrop: DropMarker,
    val timeline: List<TacticalTimelineStep>,
    val heroAbilityCues: List<AbilityTimingCue>,
    val weaknesses: List<String>,
    val summary: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PracticeAttackScore(
    val stars: Int,
    val destructionPercent: Int,
    val funnelScore: Int,
    val balloonTankScore: Int,
    val spellTimingScore: Int,
    val heroValueScore: Int,
    val feedback: List<String>
)
