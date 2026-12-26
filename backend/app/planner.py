"""AI Farming Planner, Resource Tracker, Wall Progress & Attack Strategy Engines."""
from __future__ import annotations

from typing import Any, Dict, List, Optional

from .config import (
    DEFAULT_SCORING_CONFIG,
    DEFENSE_THREAT_WEIGHTS,
    DISCLAIMER,
    SUPPORTED_HEROES,
    TH18_CAPACITIES,
    ScoringConfig,
)
from .vision import compute_entry_points


def score_village(
    estimated_gold: int,
    estimated_elixir: int,
    structures: List[Dict[str, Any]],
    army_replacement_cost: Optional[int] = None,
    spell_replacement_cost: Optional[int] = None,
    config: ScoringConfig = DEFAULT_SCORING_CONFIG,
) -> Dict[str, Any]:
    """Configurable Village Score Formula:
    Village Score =
        (Estimated Gold + Estimated Elixir)
        - Estimated Army Replacement Cost
        - Estimated Spell Replacement Cost
        - Risk Penalty
    """
    army_cost = config.estimated_army_replacement_cost if army_replacement_cost is None else army_replacement_cost
    spell_cost = config.estimated_spell_replacement_cost if spell_replacement_cost is None else spell_replacement_cost

    threat_total = sum(DEFENSE_THREAT_WEIGHTS.get(s.get("type", ""), 0) for s in structures)
    difficulty_score = round(min(100.0, max(5.0, threat_total * 1.15)), 1)
    if difficulty_score < 32:
        difficulty_label = "Easy"
    elif difficulty_score < 58:
        difficulty_label = "Medium"
    elif difficulty_score < 80:
        difficulty_label = "Hard"
    else:
        difficulty_label = "Very Hard"

    risk_penalty = threat_total * config.risk_penalty_per_threat_point
    gross_loot = estimated_gold + estimated_elixir
    village_score = gross_loot - army_cost - spell_cost - risk_penalty
    recommendation = "CONSIDER" if village_score >= config.min_consider_score else "SKIP"

    reasons: List[str] = []
    if recommendation == "CONSIDER":
        reasons.append(f"Net score {village_score:,} meets minimum threshold ({config.min_consider_score:,}).")
    else:
        reasons.append(f"Net score {village_score:,} is below minimum threshold ({config.min_consider_score:,}).")
    if difficulty_score >= 70:
        reasons.append("High defensive density raises risk penalty; consider skipping unless storages are exposed.")
    if gross_loot >= 1_200_000:
        reasons.append("Strong combined Gold + Elixir estimate.")

    return {
        "gross_loot_estimate": gross_loot,
        "army_replacement_cost": army_cost,
        "spell_replacement_cost": spell_cost,
        "threat_points": threat_total,
        "risk_penalty": risk_penalty,
        "difficulty_score": difficulty_score,
        "difficulty_label": difficulty_label,
        "village_score": village_score,
        "recommendation": recommendation,
        "reasons": reasons,
        "formula": "(Gold + Elixir) - Army Cost - Spell Cost - Risk Penalty",
    }


def compute_farming_statistics(sessions: List[Dict[str, Any]]) -> Dict[str, Any]:
    total = len(sessions)
    if total == 0:
        return {
            "total_sessions": 0,
            "total_gold_gained": 0,
            "total_elixir_gained": 0,
            "total_dark_gained": 0,
            "total_army_cost": 0,
            "total_spell_cost": 0,
            "net_farming_profit": 0,
            "avg_gold_per_attack": 0,
            "avg_elixir_per_attack": 0,
            "avg_dark_per_attack": 0,
            "avg_net_profit_per_attack": 0,
            "avg_destruction_pct": 0.0,
            "three_star_rate": 0.0,
        }

    total_gold = sum(s["gold_gained"] for s in sessions)
    total_elixir = sum(s["elixir_gained"] for s in sessions)
    total_dark = sum(s["dark_gained"] for s in sessions)
    total_army = sum(s["army_cost"] for s in sessions)
    total_spell = sum(s["spell_cost"] for s in sessions)
    net_profit = (total_gold + total_elixir) - (total_army + total_spell)
    three_stars = sum(1 for s in sessions if s["stars"] == 3)

    return {
        "total_sessions": total,
        "total_gold_gained": total_gold,
        "total_elixir_gained": total_elixir,
        "total_dark_gained": total_dark,
        "total_army_cost": total_army,
        "total_spell_cost": total_spell,
        "net_farming_profit": net_profit,
        "avg_gold_per_attack": round(total_gold / total),
        "avg_elixir_per_attack": round(total_elixir / total),
        "avg_dark_per_attack": round(total_dark / total),
        "avg_net_profit_per_attack": round(net_profit / total),
        "avg_destruction_pct": round(sum(s["destruction_pct"] for s in sessions) / total, 1),
        "three_star_rate": round((three_stars / total) * 100.0, 1),
    }


def compute_wall_progress_report(
    wall_row: Dict[str, Any],
    stats: Dict[str, Any],
) -> Dict[str, Any]:
    total_walls = wall_row["total_walls"]
    maxed = wall_row["max_level_walls"]
    remaining = max(0, total_walls - maxed)
    cost_each = wall_row["cost_per_wall_upgrade"]
    required_resources = remaining * cost_each
    progress_pct = round((maxed / total_walls) * 100.0, 1) if total_walls > 0 else 0.0

    # Average Gold + Elixir earned per session powers estimated sessions required
    avg_combined = stats.get("avg_net_profit_per_attack", 0)
    if avg_combined <= 0:
        avg_combined = stats.get("avg_gold_per_attack", 0) + stats.get("avg_elixir_per_attack", 0)
    if avg_combined > 0 and remaining > 0:
        est_sessions = (required_resources + avg_combined - 1) // avg_combined
        sessions_basis = "based on your recorded farming average"
    elif remaining == 0:
        est_sessions = 0
        sessions_basis = "all walls maxed"
    else:
        # Fallback nominal estimate clearly labeled
        nominal_per_attack = 1_200_000
        est_sessions = (required_resources + nominal_per_attack - 1) // nominal_per_attack
        sessions_basis = "nominal 1.2M Gold+Elixir estimate (record attacks to personalize)"

    return {
        "total_walls": total_walls,
        "max_level_walls": maxed,
        "remaining_walls": remaining,
        "current_wall_level": wall_row["current_wall_level"],
        "max_wall_level": wall_row["max_wall_level"],
        "cost_per_wall_upgrade": cost_each,
        "required_resources": required_resources,
        "progress_pct": progress_pct,
        "estimated_sessions_required": est_sessions,
        "sessions_basis": sessions_basis,
        "data_source": wall_row.get("data_source", "configurable"),
        "farming_avg_net_profit": stats.get("avg_net_profit_per_attack", 0),
        "total_farming_sessions": stats.get("total_sessions", 0),
    }


def generate_attack_strategy(
    village: Optional[Dict[str, Any]] = None,
    balloons: int = 14,
    dragon_riders: int = 8,
    siege: str = "Stone Slammer",
) -> Dict[str, Any]:
    """Generate a configurable Balloon + Dragon Rider TH18 attack strategy.
    Uses no fabricated troop DPS/HP stats; relies on spatial layout heuristics.
    """
    structures = village["structures"] if village else [
        {"id": "town_hall_1", "type": "town_hall", "label": "TH18 Core", "x": 0.50, "y": 0.48, "confidence": 0.5},
        {"id": "defense_1", "type": "defense", "label": "North-East Cluster", "x": 0.65, "y": 0.34, "confidence": 0.5},
        {"id": "defense_2", "type": "defense", "label": "South-West Cluster", "x": 0.34, "y": 0.62, "confidence": 0.5},
    ]
    entries = village["entry_points"] if village and village.get("entry_points") else compute_entry_points(structures)
    best = entries[0]

    return {
        "strategy_name": "TH18 Dragon Rider + Balloon Air Push",
        "source_village_id": village["id"] if village else None,
        "army_summary": {
            "balloons": balloons,
            "dragon_riders": dragon_riders,
            "recommended_spells": "2 Rage, 3 Totem, 2 Freeze, 1 Haste, 1 Revive (11 space) + CC: 2 Totem, 1 Rage",
            "siege_machine": siege,
            "clan_castle": "2 Dragon Riders + 1 Balloon (55 space)",
            "capacities": TH18_CAPACITIES,
        },
        "recommended_entry": best,
        "alternative_entries": entries[1:],
        "heroes": SUPPORTED_HEROES,
        "funneling": [
            "Deploy Baby Dragon or Hero pair on the left corner outside the main defense ring.",
            "If using Dragon Duke, fly him isolated on the OPPOSITE flank to preserve his solo damage boost.",
            "Launch the Siege Machine slightly behind the Balloon screen toward the Town Hall path.",
        ],
        "troop_placement": [
            {"unit": "Balloons (Wave 1)", "count": max(4, balloons // 2), "zone": best["label"], "role": "Front-line trap/mine sweep"},
            {"unit": "Dragon Riders", "count": dragon_riders, "zone": f"{best['label']} core line", "role": "Defense-targeting push behind Balloons"},
            {"unit": "Balloons (Wave 2)", "count": max(0, balloons - max(4, balloons // 2)), "zone": "Backend flank", "role": "Reinforce pathing after core breaks"},
        ],
        "spell_timing": [
            {"time_sec": 18, "spell": "Rage", "instruction": "Drop across opening layer once Balloons contact outer defenses."},
            {"time_sec": 28, "spell": "Totem", "instruction": "Drop ahead of TH18 / heavy defense hub to pull targeting away from Riders."},
            {"time_sec": 35, "spell": "Freeze", "instruction": "Pause single-target core threats or Revenge Tower spike."},
            {"time_sec": 55, "spell": "Haste / Revive", "instruction": "Accelerate remaining Balloons or revive Royal Champion / Dragon Duke."},
        ],
        "hero_ability_timing": [
            {"time_sec": 3, "hero": "Archer Queen (if equipped)", "cue": "Align Giant Arrow through key air threats."},
            {"time_sec": 26, "hero": "Minion Prince", "cue": "Trigger Dark Orb across core splash zone."},
            {"time_sec": 32, "hero": "Grand Warden", "cue": "Activate Eternal Tome / Healing Tome as Balloons absorb peak burst."},
            {"time_sec": 62, "hero": "Royal Champion / Dragon Duke", "cue": "Pop backend ability to secure remaining key defenses."},
        ],
        "risk_notes": [
            "Verify exact Air Sweeper facing direction before deploying.",
            "Keep Dragon Duke separated from main air pack if relying on isolated passive.",
            "Manual play companion only — execute all deployments directly in Clash of Clans.",
        ],
        "disclaimer": DISCLAIMER,
    }
