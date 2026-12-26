"""Configurable game data & scoring parameters for TH18 Dragon Balloon AI backend.

IMPORTANT:
- Loot capacities, upgrade costs, and replacement costs are configurable estimates so
  users can align them with live Clash of Clans balance updates.
- Never treat heuristic loot or defense estimates as verified in-game values.
"""
from __future__ import annotations

from dataclasses import dataclass, field
from typing import Dict, List


@dataclass
class ScoringConfig:
    """Exact formula:
    Village Score = (Estimated Gold + Estimated Elixir)
                  - Estimated Army Replacement Cost
                  - Estimated Spell Replacement Cost
                  - Risk Penalty
    """
    estimated_army_replacement_cost: int = 0  # Configurable (0 in Clash Anytime, or custom cost)
    estimated_spell_replacement_cost: int = 0
    min_consider_score: int = 450_000
    risk_penalty_per_threat_point: int = 4_500
    dark_elixir_weight_to_score: float = 0.0  # Keep formula strictly matching spec by default


@dataclass
class WallGameConfig:
    total_walls: int = 325  # Verified TH18 segment cap
    max_wall_level: int = 19  # TH18 max wall level
    default_current_wall_level: int = 17
    # Configurable per-wall upgrade cost (Gold OR Elixir) — players can edit in UI/API
    cost_per_wall_upgrade: int = 8_000_000


DEFAULT_SCORING_CONFIG = ScoringConfig()
DEFAULT_WALL_CONFIG = WallGameConfig()

# Configurable per-structure heuristic loot contribution estimates (clearly labeled "estimated")
ESTIMATED_LOOT_PER_STRUCTURE: Dict[str, Dict[str, int]] = {
    "town_hall": {"gold": 120_000, "elixir": 120_000, "dark_elixir": 2_000},
    "gold_storage": {"gold": 165_000, "elixir": 0, "dark_elixir": 0},
    "elixir_storage": {"gold": 0, "elixir": 165_000, "dark_elixir": 0},
    "collector_mine": {"gold": 48_000, "elixir": 48_000, "dark_elixir": 450},
    "resource_building": {"gold": 35_000, "elixir": 35_000, "dark_elixir": 650},
}

# Relative defensive threat weight (used strictly for heuristic entry/risk scoring)
DEFENSE_THREAT_WEIGHTS: Dict[str, int] = {
    "town_hall": 10,
    "defense": 7,
    "wall": 2,
    "gold_storage": 0,
    "elixir_storage": 0,
    "collector_mine": 0,
    "resource_building": 0,
}

# Configurable TH18 capacity constraints (no invented troop DPS/HP stats)
TH18_CAPACITIES = {
    "army_camp_space": 352,
    "spell_space": 11,
    "cc_troop_space": 55,
    "cc_spell_space": 4,
    "cc_siege_capacity": 2,
    "max_active_heroes": 4,
    "total_walls": 325,
    "max_wall_level": 19,
}

SUPPORTED_HEROES: List[Dict[str, object]] = [
    {"id": "grand_warden", "name": "Grand Warden", "max_level": 85, "is_air": True},
    {"id": "minion_prince", "name": "Minion Prince", "max_level": 95, "is_air": True},
    {"id": "dragon_duke", "name": "Dragon Duke", "max_level": 25, "is_air": True},
    {"id": "royal_champion", "name": "Royal Champion", "max_level": 55, "is_air": False},
    {"id": "archer_queen", "name": "Archer Queen", "max_level": 110, "is_air": False},
    {"id": "barbarian_king", "name": "Barbarian King", "max_level": 110, "is_air": False},
]

SUPPORTED_STRUCTURE_TYPES = [
    "town_hall",
    "gold_storage",
    "elixir_storage",
    "collector_mine",
    "defense",
    "wall",
    "resource_building",
]

DISCLAIMER = (
    "Estimated computer-vision values only. Verify loot, defenses, and upgrade costs "
    "in-game before attacking. Companion tool only — zero gameplay automation."
)
