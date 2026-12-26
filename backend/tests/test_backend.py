"""Comprehensive tests for TH18 Dragon Balloon AI Python backend."""
from __future__ import annotations

import base64
import sys
from pathlib import Path

import pytest

BACKEND_ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BACKEND_ROOT))

from app.config import ScoringConfig
from app.database import Database
from app.main import make_synthetic_sample_village_bytes
from app.planner import (
    compute_farming_statistics,
    compute_wall_progress_report,
    generate_attack_strategy,
    score_village,
)
from app.vision import analyze_village_image, analyze_wall_image, estimate_loot_from_structures


def test_screenshot_processing_and_structure_detection():
    img_bytes = make_synthetic_sample_village_bytes()
    result = analyze_village_image(img_bytes)

    assert result["image_width"] == 640
    assert result["image_height"] == 400
    assert result["data_status"] == "estimated"
    assert 0.0 <= result["detection_confidence"] <= 1.0
    assert len(result["structures"]) >= 4
    types_found = {s["type"] for s in result["structures"]}
    assert "town_hall" in types_found
    assert "gold_storage" in types_found
    assert "elixir_storage" in types_found
    assert "defense" in types_found
    assert len(result["entry_points"]) == 3


def test_wall_screenshot_analysis():
    img_bytes = make_synthetic_sample_village_bytes()
    wall_res = analyze_wall_image(img_bytes, total_walls=325)
    assert wall_res["total_walls"] == 325
    assert 0 <= wall_res["estimated_max_level_walls"] <= 325
    assert (
        wall_res["estimated_max_level_walls"] + wall_res["estimated_remaining_walls"] == 325
    )
    assert wall_res["data_status"] == "estimated"


def test_resource_calculation_and_custom_overrides():
    structures = [
        {"type": "town_hall"},
        {"type": "gold_storage"},
        {"type": "gold_storage", "custom_gold": 250_000},
        {"type": "elixir_storage"},
        {"type": "collector_mine"},
    ]
    loot = estimate_loot_from_structures(structures)
    # TH (120k) + Gold#1 (165k) + Custom Gold#2 (250k) + Collector (48k)
    assert loot["gold"] == 120_000 + 165_000 + 250_000 + 48_000
    # TH (120k) + Elixir (165k) + Collector (48k)
    assert loot["elixir"] == 120_000 + 165_000 + 48_000


def test_farming_score_formula_exact():
    structures = [
        {"type": "town_hall"},   # weight 10
        {"type": "defense"},     # weight 7
        {"type": "defense"},     # weight 7
    ]
    cfg = ScoringConfig(
        estimated_army_replacement_cost=50_000,
        estimated_spell_replacement_cost=25_000,
        risk_penalty_per_threat_point=4_000,
        min_consider_score=600_000,
    )
    res = score_village(
        estimated_gold=500_000,
        estimated_elixir=400_000,
        structures=structures,
        config=cfg,
    )
    # Threat = 10 + 7 + 7 = 24 -> Risk = 24 * 4000 = 96,000
    # Score = (500k + 400k) - 50k - 25k - 96k = 729,000
    assert res["threat_points"] == 24
    assert res["risk_penalty"] == 96_000
    assert res["village_score"] == 729_000
    assert res["recommendation"] == "CONSIDER"

    low_res = score_village(
        estimated_gold=200_000,
        estimated_elixir=200_000,
        structures=structures,
        config=cfg,
    )
    assert low_res["village_score"] == 229_000
    assert low_res["recommendation"] == "SKIP"


def test_attack_strategy_generation():
    img_bytes = make_synthetic_sample_village_bytes()
    analysis = analyze_village_image(img_bytes)
    village_stub = {"id": 1, **analysis}
    strat = generate_attack_strategy(village=village_stub, balloons=14, dragon_riders=8, siege="Stone Slammer")
    assert strat["army_summary"]["balloons"] == 14
    assert strat["army_summary"]["dragon_riders"] == 8
    assert strat["army_summary"]["siege_machine"] == "Stone Slammer"
    assert len(strat["funneling"]) >= 2
    assert len(strat["spell_timing"]) >= 3
    assert len(strat["hero_ability_timing"]) >= 3
    assert any(h["id"] == "dragon_duke" for h in strat["heroes"])


def test_sqlite_persistence_manual_correction_and_wall_progression(tmp_path: Path):
    test_db = Database(tmp_path / "test_th18.db")

    img_bytes = make_synthetic_sample_village_bytes()
    analysis = analyze_village_image(img_bytes)
    score_info = score_village(analysis["estimated_gold"], analysis["estimated_elixir"], analysis["structures"])

    saved = test_db.insert_village(
        {
            **analysis,
            "label": "Test Base Alpha",
            "difficulty_score": score_info["difficulty_score"],
            "difficulty_label": score_info["difficulty_label"],
            "risk_penalty": score_info["risk_penalty"],
            "village_score": score_info["village_score"],
            "recommendation": score_info["recommendation"],
        }
    )
    assert saved["data_status"] == "estimated"
    assert saved["is_verified"] is False

    # Manual correction flips village to verified
    corrected_structs = [
        {"id": "th_1", "type": "town_hall", "label": "TH18", "x": 0.5, "y": 0.5, "confidence": 1.0, "verified": True},
        {"id": "gs_1", "type": "gold_storage", "label": "Gold Storage", "x": 0.3, "y": 0.4, "confidence": 1.0, "verified": True, "custom_gold": 400_000},
    ]
    loot = estimate_loot_from_structures(corrected_structs)
    rescored = score_village(loot["gold"], loot["elixir"], corrected_structs)
    updated = test_db.update_village_corrections(
        village_id=saved["id"],
        structures=corrected_structs,
        estimated_gold=loot["gold"],
        estimated_elixir=loot["elixir"],
        estimated_dark_elixir=loot["dark_elixir"],
        difficulty_score=rescored["difficulty_score"],
        difficulty_label=rescored["difficulty_label"],
        risk_penalty=rescored["risk_penalty"],
        village_score=rescored["village_score"],
        recommendation=rescored["recommendation"],
        is_verified=True,
        notes="Player corrected gold storage.",
    )
    assert updated is not None
    assert updated["is_verified"] is True
    assert updated["data_status"] == "verified"
    assert updated["estimated_gold"] == 520_000

    # Record farming session and verify wall progression updates dynamically
    s1 = test_db.insert_farming_session(
        {
            "village_id": saved["id"],
            "village_label": "Test Base Alpha",
            "gold_before": 1_000_000,
            "gold_after": 1_800_000,
            "elixir_before": 2_000_000,
            "elixir_after": 2_700_000,
            "dark_before": 50_000,
            "dark_after": 56_000,
            "army_cost": 40_000,
            "spell_cost": 10_000,
            "stars": 3,
            "destruction_pct": 100,
        }
    )
    assert s1["gold_gained"] == 800_000
    assert s1["elixir_gained"] == 700_000
    assert s1["dark_gained"] == 6_000
    assert s1["net_profit"] == 1_450_000

    stats = compute_farming_statistics(test_db.list_farming_sessions())
    assert stats["total_sessions"] == 1
    assert stats["avg_net_profit_per_attack"] == 1_450_000
    assert stats["three_star_rate"] == 100.0

    wall_row = test_db.update_wall_progress(
        total_walls=325, max_level_walls=315, current_wall_level=18, cost_per_wall_upgrade=8_000_000
    )
    wall_report = compute_wall_progress_report(wall_row, stats)
    assert wall_report["remaining_walls"] == 10
    assert wall_report["required_resources"] == 80_000_000
    # ceil(80,000,000 / 1,450,000) = 56
    assert wall_report["estimated_sessions_required"] == 56


def test_fastapi_endpoints_end_to_end(tmp_path: Path):
    try:
        import multipart  # noqa: F401
        has_multipart = True
    except Exception:
        has_multipart = False

    from fastapi.testclient import TestClient
    import app.main as main_mod

    # Swap DB to isolated temporary file for test cleanliness
    orig_db = main_mod.db
    main_mod.db = Database(tmp_path / "api_test.db")
    try:
        client = TestClient(main_mod.app)

        # GET /health
        h = client.get("/health")
        assert h.status_code == 200
        assert h.json()["status"] == "ok"

        # GET /resource-estimate
        est = client.get("/resource-estimate?gold_storages=4&elixir_storages=4&collectors_mines=4")
        assert est.status_code == 200
        assert est.json()["data_status"] == "estimated"
        assert est.json()["combined_gold_elixir"] > 0

        # POST /farming/record
        rec = client.post(
            "/farming/record",
            json={
                "village_label": "API Test Base",
                "gold_before": 500_000,
                "gold_after": 1_200_000,
                "elixir_before": 500_000,
                "elixir_after": 1_100_000,
                "dark_before": 10_000,
                "dark_after": 15_000,
                "army_cost": 0,
                "spell_cost": 0,
                "stars": 3,
                "destruction_pct": 100,
            },
        )
        assert rec.status_code == 200
        assert rec.json()["session"]["net_profit"] == 1_300_000

        # GET /farming/statistics
        st = client.get("/farming/statistics")
        assert st.status_code == 200
        assert st.json()["statistics"]["total_sessions"] == 1

        # GET & PUT /wall-progress
        wp = client.put("/wall-progress", json={"max_level_walls": 300, "cost_per_wall_upgrade": 8_000_000})
        assert wp.status_code == 200
        assert wp.json()["remaining_walls"] == 25

        # GET /attack/strategy
        strat = client.get("/attack/strategy?balloons=14&dragon_riders=8")
        assert strat.status_code == 200
        assert strat.json()["army_summary"]["balloons"] == 14

        # POST /farming/recommend
        reco = client.post("/farming/recommend", json={"min_consider_score": 400_000})
        assert reco.status_code == 200
        assert "recommendations" in reco.json()

        # Multipart endpoints tested when python-multipart is installed
        if has_multipart:
            img_bytes = make_synthetic_sample_village_bytes()
            av = client.post(
                "/analyze-village",
                files={"file": ("sample.png", img_bytes, "image/png")},
                data={"label": "Multipart Base"},
            )
            assert av.status_code == 200
            vid = av.json()["village"]["id"]

            aw = client.post(
                "/analyze-wall",
                files={"file": ("walls.png", img_bytes, "image/png")},
            )
            assert aw.status_code == 200

            corr = client.put(
                f"/villages/{vid}/structures",
                json={
                    "structures": [
                        {"id": "th_1", "type": "town_hall", "label": "TH18", "x": 0.5, "y": 0.5, "verified": True}
                    ],
                    "override_gold": 650_000,
                    "override_elixir": 700_000,
                },
            )
            assert corr.status_code == 200
            assert corr.json()["village"]["is_verified"] is True
        else:
            # Verify JSON base64 upload path end-to-end when python-multipart is absent
            encoded = base64.b64encode(make_synthetic_sample_village_bytes()).decode("ascii")
            av = client.post(
                "/analyze-village",
                json={"image_base64": encoded, "label": "JSON Base64 Base"},
            )
            assert av.status_code == 200
            vid = av.json()["village"]["id"]

            aw = client.post(
                "/analyze-wall",
                json={"image_base64": encoded, "apply_estimate": False},
            )
            assert aw.status_code == 200

            corr = client.put(
                f"/villages/{vid}/structures",
                json={
                    "structures": [
                        {"id": "th_1", "type": "town_hall", "label": "TH18", "x": 0.5, "y": 0.5, "verified": True}
                    ],
                    "override_gold": 650_000,
                    "override_elixir": 700_000,
                },
            )
            assert corr.status_code == 200
            assert corr.json()["village"]["is_verified"] is True
    finally:
        main_mod.db = orig_db
