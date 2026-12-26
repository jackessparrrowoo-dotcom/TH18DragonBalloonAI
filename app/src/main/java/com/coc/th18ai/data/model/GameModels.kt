package com.coc.th18ai.data.model

enum class AttackDirection(val label: String, val degrees: Float, val shortLabel: String) {
    NORTH("North (12 o'clock)", 270f, "N"),
    NORTH_EAST("North-East (1–2 o'clock)", 315f, "NE"),
    EAST("East (3 o'clock)", 0f, "E"),
    SOUTH_EAST("South-East (4–5 o'clock)", 45f, "SE"),
    SOUTH("South (6 o'clock)", 90f, "S"),
    SOUTH_WEST("South-West (7–8 o'clock)", 135f, "SW"),
    WEST("West (9 o'clock)", 180f, "W"),
    NORTH_WEST("North-West (10–11 o'clock)", 225f, "NW")
}

enum class UnitCategory { AIR_CORE, SUPPORT, CLEANUP, TANK, CLAN_CASTLE }
enum class SpellCategory { ELIXIR, DARK }
enum class EquipmentRarity(val maxLevel: Int, val label: String) {
    COMMON(18, "Common"),
    EPIC(27, "Epic")
}

enum class DefenseType(
    val displayName: String,
    val threatScore: Int,
    val airThreat: Boolean,
    val isSignature: Boolean = false
) {
    TOWN_HALL_18("TH18 Meteorite + Guardian", 10, true, true),
    REVENGE_TOWER("Revenge Tower", 9, true, true),
    AIR_DEFENSE("Air Defense", 9, true),
    AIR_SWEEPER("Air Sweeper", 8, true),
    MONOLITH("Monolith", 9, true),
    SCATTERSHOT("Scattershot", 8, true),
    INFERNO_TOWER("Inferno Tower", 8, true),
    X_BOW("X-Bow (Air/Ground)", 6, true),
    SPELL_TOWER("Spell Tower", 7, true),
    FIRESPIITER("Firespitter", 7, true),
    RICOCHET_CANNON("Ricochet Cannon", 4, false),
    MULTI_ARCHER_TOWER("Multi-Archer Tower", 7, true),
    HERO_BELL("Hero Bell / Guardian", 8, true, true),
    LIGHT_BEAM("Light Beam", 7, true, true),
    BOMB_HIVE("Bomb Hive", 7, true, true),
    UNKNOWN_DEFENSE("Defense Cluster", 5, true)
}

data class TroopDef(
    val id: String,
    val name: String,
    val housingSpace: Int,
    val maxLevelTh18: Int,
    val category: UnitCategory,
    val isAir: Boolean,
    val roleSummary: String,
    val isPrimary: Boolean = false
)

data class SpellDef(
    val id: String,
    val name: String,
    val housingSpace: Int,
    val maxLevelTh18: Int,
    val category: SpellCategory,
    val roleSummary: String
)

data class SiegeDef(
    val id: String,
    val name: String,
    val maxLevelTh18: Int,
    val isAir: Boolean,
    val bestFor: String,
    val recommendedCc: String
)

data class HeroEquipmentDef(
    val id: String,
    val heroId: String,
    val name: String,
    val rarity: EquipmentRarity,
    val isActive: Boolean,
    val effectSummary: String,
    val triggerTimingHint: String
)

data class HeroPetDef(
    val id: String,
    val name: String,
    val bestHeroId: String,
    val roleSummary: String
)

data class HeroDef(
    val id: String,
    val name: String,
    val shortName: String,
    val maxLevelTh18: Int,
    val isAir: Boolean,
    val roleSummary: String,
    val passiveHint: String? = null
)

data class ArmyPreset(
    val id: String,
    val name: String,
    val tag: String,
    val difficulty: String,
    val summary: String,
    val troops: Map<String, Int>,
    val spells: Map<String, Int>,
    val ccTroops: Map<String, Int>,
    val ccSpells: Map<String, Int>,
    val siegeId: String,
    val ccSiegeId: String,
    val recommendedHeroIds: List<String>
)
