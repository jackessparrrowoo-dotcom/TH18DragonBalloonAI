package com.coc.th18ai.data.catalog

import com.coc.th18ai.data.model.*

/**
 * Accurate Clash of Clans Town Hall 18 catalog (including TH18 Guardians, Revenge Tower,
 * Totem Spell, Sky Wagon, Troop Launcher, Minion Prince & Dragon Duke).
 */
object Th18Catalog {

    const val ARMY_CAMP_CAPACITY = 352
    const val SPELL_CAPACITY = 11
    const val CC_TROOP_CAPACITY = 55
    const val CC_SPELL_CAPACITY = 4
    const val CC_SIEGE_CAPACITY = 2
    const val MAX_ACTIVE_HEROES = 4

    val troops: List<TroopDef> = listOf(
        TroopDef("balloon", "Balloon", 5, 12, UnitCategory.AIR_CORE, true, "Front-line trap sweeper & splash air tank", isPrimary = true),
        TroopDef("dragon_rider", "Dragon Rider", 25, 6, UnitCategory.AIR_CORE, true, "Long-range defense-targeting air striker", isPrimary = true),
        TroopDef("dragon", "Dragon", 20, 12, UnitCategory.SUPPORT, true, "Durable funnel & high-HP core pusher"),
        TroopDef("electro_dragon", "Electro Dragon", 30, 8, UnitCategory.SUPPORT, true, "Chain-lightning funnel breaker"),
        TroopDef("baby_dragon", "Baby Dragon", 10, 11, UnitCategory.CLEANUP, true, "Solo rage funnel setter & corner trash"),
        TroopDef("minion", "Minion", 2, 13, UnitCategory.CLEANUP, true, "Fast air cleanup behind Dragon Riders"),
        TroopDef("lava_hound", "Lava Hound", 30, 7, UnitCategory.TANK, true, "Absorbs Air Defense & Seeking Air Mines"),
        TroopDef("healer", "Healer", 14, 10, UnitCategory.SUPPORT, true, "Supports Queen/Warden Charge funnel"),
        TroopDef("ice_hound", "Ice Hound", 40, 7, UnitCategory.TANK, true, "Super tank that freezes AD/core on pop"),
        TroopDef("super_minion", "Super Minion", 12, 13, UnitCategory.SUPPORT, true, "Long-range opening sniper"),
        TroopDef("yeti", "Yeti", 18, 7, UnitCategory.CLAN_CASTLE, false, "Blimp bomb / Siege Barracks powerhouse"),
        TroopDef("headhunter", "Headhunter", 6, 3, UnitCategory.SUPPORT, false, "Melts enemy Heroes & TH18 Guardians"),
        TroopDef("apprentice_warden", "Apprentice Warden", 20, 4, UnitCategory.SUPPORT, false, "HP aura for ground hero dive"),
        TroopDef("furnace", "Furnace", 18, 4, UnitCategory.SUPPORT, false, "Spawns firemites for steady funnel pressure"),
        TroopDef("wall_breaker", "Super Wall Breaker", 8, 13, UnitCategory.SUPPORT, false, "Opens compartment for Hero Dive"),
        TroopDef("goblin", "Sneaky Goblin", 3, 9, UnitCategory.CLEANUP, false, "Fast perimeter storage funnel"),
        TroopDef("archer", "Archer", 1, 13, UnitCategory.CLEANUP, false, "1-space building snipe & pull")
    )

    val spells: List<SpellDef> = listOf(
        SpellDef("rage", "Rage Spell", 2, 6, SpellCategory.ELIXIR, "+DPS & speed for Balloon/Dragon Rider surge"),
        SpellDef("freeze", "Freeze Spell", 1, 7, SpellCategory.ELIXIR, "Stops Single Inferno, Monolith, Revenge Tower, TH18"),
        SpellDef("totem", "Totem Spell", 1, 4, SpellCategory.ELIXIR, "Drops ~10k HP decoy rock + stun to redirect defenses"),
        SpellDef("clone", "Clone Spell", 3, 8, SpellCategory.ELIXIR, "Duplicates Blimp Balloons/Yetis over core"),
        SpellDef("invisibility", "Invisibility Spell", 1, 4, SpellCategory.ELIXIR, "Protects core snipe or Hero Charge"),
        SpellDef("healing", "Healing Spell", 2, 11, SpellCategory.ELIXIR, "Saves Dragon Riders through scatter/beam splash"),
        SpellDef("overgrowth", "Overgrowth Spell", 2, 4, SpellCategory.ELIXIR, "Temporarily pauses side compartment to funnel"),
        SpellDef("recall", "Recall Spell", 2, 6, SpellCategory.ELIXIR, "Pulls back Hero Charge to reposition"),
        SpellDef("lightning", "Lightning Spell", 1, 12, SpellCategory.ELIXIR, "Zaps Air Defense / Sweeper / Revenge Tower"),
        SpellDef("haste", "Haste Spell", 1, 6, SpellCategory.DARK, "Speeds Balloons into Sweepers & backend ADs"),
        SpellDef("poison", "Poison Spell", 1, 11, SpellCategory.DARK, "Slows enemy CC troops & Guardian Smasher"),
        SpellDef("skeleton", "Skeleton Spell", 1, 8, SpellCategory.DARK, "Distracts Monolith / Single Inferno / X-Bow"),
        SpellDef("bat", "Bat Spell", 1, 7, SpellCategory.DARK, "Backend sweep after splash defenses fall"),
        SpellDef("revive", "Revive Spell", 1, 4, SpellCategory.DARK, "Revives a fallen Hero (huge for Dragon Duke / RC!)"),
        SpellDef("earthquake", "Earthquake Spell", 1, 5, SpellCategory.DARK, "Softens TH18 core / triggers Revenge damage")
    )

    val sieges: List<SiegeDef> = listOf(
        SiegeDef("battle_blimp", "Battle Blimp", 5, true, "Core/TH18 snipe with Balloons/Yetis + Clone/Rage", "1 Yeti + 5 Balloons + 2 Archers (55)"),
        SiegeDef("stone_slammer", "Stone Slammer", 5, true, "Synergizes directly with Balloon + Dragon Rider push", "2 Dragon Riders + 1 Balloon (55)"),
        SiegeDef("flame_flinger", "Flame Flinger", 5, false, "Pre-clears entire corner funnel before air launch", "2 Dragon Riders + 1 Balloon (55)"),
        SiegeDef("siege_barracks", "Siege Barracks", 5, false, "PEKKA + Wizards funneling flank alongside King/Queen", "1 Yeti + 5 Balloons + 2 Archers (55)"),
        SiegeDef("troop_launcher", "Troop Launcher", 4, false, "Launches wave barrels supporting hero dive", "2 Dragon Riders + 1 Balloon (55)"),
        SiegeDef("sky_wagon", "Sky Wagon", 4, true, "Aerial reinforcement transport for deep air push", "2 Dragon Riders + 1 Balloon (55)"),
        SiegeDef("log_launcher", "Log Launcher", 5, false, "Pierces straight to TH18/Revenge Tower for hero dive", "1 Yeti + 5 Balloons + 1 Headhunter (51)"),
        SiegeDef("battle_drill", "Battle Drill", 5, false, "Stuns backend defenses alongside Royal Champion", "1 Yeti + 5 Balloons + 2 Archers (55)"),
        SiegeDef("wall_wrecker", "Wall Wrecker", 5, false, "Heavy ground tank entry for Queen/King smash", "1 Yeti + 5 Balloons + 2 Archers (55)")
    )

    val heroes: List<HeroDef> = listOf(
        HeroDef("grand_warden", "Grand Warden", "GW", 85, true, "Air-mode core buffer: shields Balloons & Dragon Riders through TH18/Revenge burst"),
        HeroDef("minion_prince", "Minion Prince", "MP", 95, true, "Air support powerhouse: slows dense defenses with Dark Orb & stacks air DPS"),
        HeroDef("dragon_duke", "Dragon Duke", "DD", 25, true, "Solo flying juggernaut for split-flank funnels & backend clears", passiveHint = "Royal Rampage: 3× DPS when isolated from friendly air units!"),
        HeroDef("royal_champion", "Royal Champion", "RC", 55, false, "Precision backend defense killer with Spirit Fox / Electro Boots / Rocket Spear"),
        HeroDef("archer_queen", "Archer Queen", "AQ", 110, false, "Giant Arrow snipes Air Defenses/Sweepers or clears a full flank funnel"),
        HeroDef("barbarian_king", "Barbarian King", "BK", 110, false, "Outside tank + Spiky Ball clears corner compartments to shape air pathing")
    )

    val equipment: List<HeroEquipmentDef> = listOf(
        // Barbarian King
        HeroEquipmentDef("bk_spiky_ball", "barbarian_king", "Spiky Ball", EquipmentRarity.EPIC, true, "Bounces across up to 8 defenses for massive burst", "Pop near stacked AD / Revenge Tower corner"),
        HeroEquipmentDef("bk_eq_boots", "barbarian_king", "Earthquake Boots", EquipmentRarity.COMMON, true, "Opens walls & chips nearby compartments", "Fire early during flank entry"),
        HeroEquipmentDef("bk_giant_gauntlet", "barbarian_king", "Giant Gauntlet", EquipmentRarity.EPIC, true, "Huge HP, damage reduction & splash cleave", "Pop when surrounded by 3+ defenses"),
        HeroEquipmentDef("bk_snake_bracelet", "barbarian_king", "Snake Bracelet", EquipmentRarity.EPIC, false, "Spawns tanking snakes as King takes hits", "Passive — keep King outside core splash"),
        HeroEquipmentDef("bk_rage_vial", "barbarian_king", "Rage Vial", EquipmentRarity.COMMON, true, "Explosive DPS & speed surge", "Stack with Giant Gauntlet in core"),
        HeroEquipmentDef("bk_vampstache", "barbarian_king", "Vampstache", EquipmentRarity.COMMON, false, "Heals on every melee swing", "Passive sustain for long flank walks"),
        HeroEquipmentDef("bk_barb_puppet", "barbarian_king", "Barbarian Puppet", EquipmentRarity.COMMON, true, "Spawns raged Barbarians", "Emergency distraction"),

        // Archer Queen
        HeroEquipmentDef("aq_giant_arrow", "archer_queen", "Giant Arrow", EquipmentRarity.COMMON, true, "Piercing map-wide arrow sniping ADs & Sweepers", "Fire at 0:03 aligned through 2 Air Defenses + Sweeper"),
        HeroEquipmentDef("aq_healer_puppet", "archer_queen", "Healer Puppet", EquipmentRarity.COMMON, true, "Spawns 3 Healers instantly for self-sustain", "Pair with Giant Arrow on flank funnel"),
        HeroEquipmentDef("aq_action_figure", "archer_queen", "Action Figure", EquipmentRarity.EPIC, true, "Summons a high-HP Giant decoy to tank flank defenses", "Pop as Queen meets first heavy cluster"),
        HeroEquipmentDef("aq_magic_mirror", "archer_queen", "Magic Mirror", EquipmentRarity.EPIC, true, "Clones Queen briefly with burst DPS", "Pop against TH18 Guardian / Monolith"),
        HeroEquipmentDef("aq_frozen_arrow", "archer_queen", "Frozen Arrow", EquipmentRarity.EPIC, false, "Passive slow on targeted defense/hero", "Passive value on defense dives"),
        HeroEquipmentDef("aq_invis_vial", "archer_queen", "Invisibility Vial", EquipmentRarity.COMMON, true, "Stealth burst when targeted by Single Inferno", "Trigger just before HP drops below 40%"),
        HeroEquipmentDef("aq_archer_puppet", "archer_queen", "Archer Puppet", EquipmentRarity.COMMON, true, "Spawns Archers + DPS boost", "Early cleanup assist"),

        // Grand Warden
        HeroEquipmentDef("gw_eternal_tome", "grand_warden", "Eternal Tome", EquipmentRarity.COMMON, true, "Temporary invincibility for all air troops in aura", "Fire right as Balloons hit TH18/Revenge/Scatter burst"),
        HeroEquipmentDef("gw_healing_tome", "grand_warden", "Healing Tome", EquipmentRarity.COMMON, true, "Massive AoE regen through splash & poison", "Pair with Eternal Tome for unstoppable core push"),
        HeroEquipmentDef("gw_rage_gem", "grand_warden", "Rage Gem", EquipmentRarity.COMMON, false, "Passive attack speed & damage aura", "Strong with Dragon Rider spam + Totem"),
        HeroEquipmentDef("gw_fireball", "grand_warden", "Fireball", EquipmentRarity.EPIC, true, "Catastrophic ranged nuke on farthest defense cluster", "Drop on tight Monolith/Scatter/Revenge hub"),
        HeroEquipmentDef("gw_life_gem", "grand_warden", "Life Gem", EquipmentRarity.COMMON, false, "Boosts max HP of nearby Balloons", "Great when bringing 14+ Balloons"),
        HeroEquipmentDef("gw_lavaloon_puppet", "grand_warden", "Lavaloon Puppet", EquipmentRarity.EPIC, true, "Spawns aerial Lavaloon reinforcements", "Pop mid-push to absorb air mines"),
        HeroEquipmentDef("gw_heroic_torch", "grand_warden", "Heroic Torch", EquipmentRarity.EPIC, true, "Speed & survivability aura push", "Trigger during late core transition"),

        // Royal Champion
        HeroEquipmentDef("rc_electro_boots", "royal_champion", "Electro Boots", EquipmentRarity.EPIC, false, "Passive shock aura clearing skellies & chip-damaging defenses", "Best-in-slot for backend RC walks"),
        HeroEquipmentDef("rc_rocket_spear", "royal_champion", "Rocket Spear", EquipmentRarity.EPIC, true, "Converts next shots into long-range sniper strikes", "Trigger from edge to pick off AD/Monolith safely"),
        HeroEquipmentDef("rc_haste_vial", "royal_champion", "Haste Vial", EquipmentRarity.COMMON, true, "Blistering attack speed burst", "Pop when entering high-HP backend core"),
        HeroEquipmentDef("rc_seeking_shield", "royal_champion", "Seeking Shield", EquipmentRarity.COMMON, true, "Bounces shield across 4 defenses", "Finish weakened backend defenses"),
        HeroEquipmentDef("rc_hog_puppet", "royal_champion", "Hog Rider Puppet", EquipmentRarity.COMMON, true, "Spawns Hogs + brief stealth reset", "Use to force Single Inferno/Monolith retarget"),
        HeroEquipmentDef("rc_frost_flake", "royal_champion", "Frost Flake", EquipmentRarity.EPIC, true, "Slows enemy heroes & fast defenses", "Save for Guardian Smasher or Revenge Tower"),
        HeroEquipmentDef("rc_royal_gem", "royal_champion", "Royal Gem", EquipmentRarity.COMMON, true, "Flat heal + DPS buff", "Emergency sustain"),

        // Minion Prince
        HeroEquipmentDef("mp_dark_orb", "minion_prince", "Dark Orb", EquipmentRarity.EPIC, true, "Massive AoE slow + damage wave across air path", "Fire at 0:28 across TH18/Sweeper/Scatter zone"),
        HeroEquipmentDef("mp_dark_crown", "minion_prince", "Dark Crown", EquipmentRarity.EPIC, false, "Stacks huge DPS & HP as army dies/progresses", "Shines in late-raid Dragon Rider finish"),
        HeroEquipmentDef("mp_meteor_staff", "minion_prince", "Meteor Staff", EquipmentRarity.EPIC, true, "Infinite-range strike + slowdown", "Snipe Revenge Tower or far Air Defense"),
        HeroEquipmentDef("mp_henchmen_puppet", "minion_prince", "Henchmen Puppet", EquipmentRarity.COMMON, true, "Spawns tanking Henchmen absorbing black mines", "Use right before Balloons enter core"),
        HeroEquipmentDef("mp_metal_pants", "minion_prince", "Metal Pants", EquipmentRarity.COMMON, true, "Heavy shield damage reduction", "Trigger through Inferno/Light Beam lock"),
        HeroEquipmentDef("mp_noble_iron", "minion_prince", "Noble Iron", EquipmentRarity.COMMON, true, "Opening long-range high-damage shots", "Instant value right at deployment"),
        HeroEquipmentDef("mp_portal_pendant", "minion_prince", "Portal Pendant", EquipmentRarity.EPIC, true, "Tactical reposition utility", "Escape Revenge Tower lock"),

        // Dragon Duke (TH18 6th Hero!)
        HeroEquipmentDef("dd_fire_heart", "dragon_duke", "Fire Heart", EquipmentRarity.EPIC, false, "Self-sustaining solo regen & survivability aura", "Core gear: fly Duke AWAY from main air pack!"),
        HeroEquipmentDef("dd_stun_blaster", "dragon_duke", "Stun Blaster", EquipmentRarity.EPIC, true, "Stuns critical air defenses & Guardian", "Fire on Revenge Tower / Monolith when solo"),
        HeroEquipmentDef("dd_flame_blower", "dragon_duke", "Flame Blower", EquipmentRarity.EPIC, true, "Sweeping cone fire across clustered defenses", "Pop along compact corner funnel"),
        HeroEquipmentDef("dd_revenge_deck", "dragon_duke", "Revenge Deck", EquipmentRarity.EPIC, true, "Turns incoming burst into explosive counter-damage", "Trigger below 55% HP against TH18 core"),
        HeroEquipmentDef("dd_electro_fangs", "dragon_duke", "Electro Fangs", EquipmentRarity.COMMON, false, "Adds chain-zap bonus to solo aerial strikes", "Great vs dense trash & skeleton traps")
    )

    val pets: List<HeroPetDef> = listOf(
        HeroPetDef("spirit_fox", "Spirit Fox", "royal_champion", "Periodic invisibility — #1 backend RC pet"),
        HeroPetDef("phoenix", "Phoenix", "minion_prince", "Revives fallen hero with invulnerable rage"),
        HeroPetDef("sneezy", "Sneezy", "grand_warden", "Spawns aerial snotties absorbing black mines"),
        HeroPetDef("angry_jelly", "Angry Jelly", "dragon_duke", "Locks hero onto defenses for fast flank clear"),
        HeroPetDef("diggy", "Diggy", "royal_champion", "Stuns nearby defenses underground"),
        HeroPetDef("frosty", "Frosty", "archer_queen", "Frostmites slow defenses & distract X-Bows"),
        HeroPetDef("owl", "Electro Owl", "grand_warden", "Chain-lightning aerial DPS with Warden"),
        HeroPetDef("unicorn", "Unicorn", "archer_queen", "Personal healer for Queen flank walks"),
        HeroPetDef("yak", "Mighty Yak", "barbarian_king", "Breaks walls fast for King entry"),
        HeroPetDef("poison_lizard", "Poison Lizard", "barbarian_king", "Melts enemy Heroes & Guardian"),
        HeroPetDef("lassi", "L.A.S.S.I", "barbarian_king", "Jumps walls to distract single targets"),
        HeroPetDef("warden_fox_alt", "Scorpion / Seasonal", "dragon_duke", "Flex pet slot for seasonal updates")
    )

    val recommendedPresets: List<ArmyPreset> = listOf(
        ArmyPreset(
            id = "preset_loon_dr_totem",
            name = "TH18 Dragon Rider Balloon Totem",
            tag = "META #1",
            difficulty = "Medium",
            summary = "Flagship TH18 air smash: 14 Balloons sweep traps while 8 Dragon Riders shred defenses, backed by Totem decoy drops & Revive.",
            troops = mapOf(
                "balloon" to 14,
                "dragon_rider" to 8,
                "dragon" to 3,
                "baby_dragon" to 1,
                "minion" to 6
            ),
            spells = mapOf(
                "rage" to 2,
                "totem" to 3,
                "freeze" to 2,
                "haste" to 1,
                "revive" to 1
            ),
            ccTroops = mapOf(
                "dragon_rider" to 2,
                "balloon" to 1
            ),
            ccSpells = mapOf(
                "totem" to 2,
                "rage" to 1
            ),
            siegeId = "stone_slammer",
            ccSiegeId = "battle_blimp",
            recommendedHeroIds = listOf("grand_warden", "minion_prince", "dragon_duke", "royal_champion")
        ),
        ArmyPreset(
            id = "preset_blimp_clone_dr",
            name = "Blimp Clone + Dragon Rider Sweep",
            tag = "TH18 CORE",
            difficulty = "Hard",
            summary = "Blimp + Clone/Rage deletes the TH18 Meteorite & Revenge Tower early; Dragon Riders + Loons cruise through the remaining ring.",
            troops = mapOf(
                "balloon" to 16,
                "dragon_rider" to 9,
                "baby_dragon" to 2,
                "minion" to 8,
                "headhunter" to 1,
                "archer" to 5
            ),
            spells = mapOf(
                "clone" to 1,
                "rage" to 2,
                "freeze" to 2,
                "invisibility" to 1,
                "revive" to 1
            ),
            ccTroops = mapOf(
                "yeti" to 1,
                "balloon" to 7,
                "archer" to 2
            ),
            ccSpells = mapOf(
                "rage" to 1,
                "freeze" to 2
            ),
            siegeId = "battle_blimp",
            ccSiegeId = "stone_slammer",
            recommendedHeroIds = listOf("grand_warden", "minion_prince", "archer_queen", "royal_champion")
        ),
        ArmyPreset(
            id = "preset_solo_duke_air",
            name = "Solo Dragon Duke Split-Air",
            tag = "HIGH SKILL",
            difficulty = "Expert",
            summary = "Flies Dragon Duke isolated on the opposite flank for 3× Royal Rampage DPS while Main Balloons + Riders crush the core.",
            troops = mapOf(
                "balloon" to 12,
                "dragon_rider" to 10,
                "baby_dragon" to 1,
                "minion" to 6,
                "headhunter" to 2,
                "super_minion" to 1
            ),
            spells = mapOf(
                "rage" to 2,
                "freeze" to 3,
                "totem" to 2,
                "overgrowth" to 1
            ),
            ccTroops = mapOf(
                "dragon_rider" to 2,
                "balloon" to 1
            ),
            ccSpells = mapOf(
                "totem" to 2,
                "revive" to 1,
                "poison" to 1
            ),
            siegeId = "sky_wagon",
            ccSiegeId = "flame_flinger",
            recommendedHeroIds = listOf("dragon_duke", "grand_warden", "minion_prince", "royal_champion")
        ),
        ArmyPreset(
            id = "preset_hydraloon_easy",
            name = "Balanced Hydra Loon Safe 3★",
            tag = "CONSISTENT",
            difficulty = "Easy",
            summary = "Super forgiving ladder/war army mixing Dragons to absorb splash while Balloons & Dragon Riders lock onto key defenses.",
            troops = mapOf(
                "balloon" to 10,
                "dragon_rider" to 6,
                "dragon" to 6,
                "baby_dragon" to 2,
                "minion" to 6
            ),
            spells = mapOf(
                "rage" to 2,
                "freeze" to 3,
                "totem" to 2,
                "healing" to 1
            ),
            ccTroops = mapOf(
                "dragon_rider" to 2,
                "balloon" to 1
            ),
            ccSpells = mapOf(
                "rage" to 1,
                "freeze" to 2
            ),
            siegeId = "stone_slammer",
            ccSiegeId = "battle_blimp",
            recommendedHeroIds = listOf("grand_warden", "minion_prince", "archer_queen", "royal_champion")
        )
    )

    fun troopById(id: String): TroopDef? = troops.find { it.id == id }
    fun spellById(id: String): SpellDef? = spells.find { it.id == id }
    fun siegeById(id: String): SiegeDef? = sieges.find { it.id == id }
    fun heroById(id: String): HeroDef? = heroes.find { it.id == id }
    fun equipmentById(id: String): HeroEquipmentDef? = equipment.find { it.id == id }
    fun equipmentForHero(heroId: String): List<HeroEquipmentDef> = equipment.filter { it.heroId == heroId }
    fun petById(id: String): HeroPetDef? = pets.find { it.id == id }

    fun calculateTroopSpace(counts: Map<String, Int>): Int =
        counts.entries.sumOf { (id, qty) -> (troopById(id)?.housingSpace ?: 0) * qty }

    fun calculateSpellSpace(counts: Map<String, Int>): Int =
        counts.entries.sumOf { (id, qty) -> (spellById(id)?.housingSpace ?: 0) * qty }
}
