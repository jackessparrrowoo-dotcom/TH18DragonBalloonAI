"""FastAPI backend for TH18 Dragon Balloon AI — Village Scanner, Farming Planner,
Wall Manager & Attack Strategy API.

Endpoints:
- POST /analyze-village
- POST /analyze-wall
- POST /farming/record
- POST /farming/recommend
- GET  /farming/statistics
- GET  /attack/strategy
- GET  /wall-progress  (plus PUT /wall-progress)
- GET  /resource-estimate
- GET  /health
- GET  /villages  &  PUT /villages/{village_id}/structures (manual corrections)
"""
from __future__ import annotations

import base64
import io
from typing import Any, Dict, List, Optional

from fastapi import FastAPI, HTTPException, Query, Request
from fastapi.middleware.cors import CORSMiddleware
from PIL import Image, ImageDraw
from pydantic import BaseModel, Field

from .config import (
    DEFAULT_SCORING_CONFIG,
    DISCLAIMER,
    ESTIMATED_LOOT_PER_STRUCTURE,
    SUPPORTED_STRUCTURE_TYPES,
    TH18_CAPACITIES,
    ScoringConfig,
)
from .database import Database
from .planner import (
    compute_farming_statistics,
    compute_wall_progress_report,
    generate_attack_strategy,
    score_village,
)
from .vision import (
    HAS_OPENCV,
    analyze_village_image,
    analyze_wall_image,
    detect_engine_name,
    estimate_loot_from_structures,
)

app = FastAPI(
    title="TH18 Dragon Balloon AI Backend",
    version="1.0.0",
    description="Companion computer-vision & farming planner API for Clash of Clans TH18 (no gameplay automation).",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

db = Database()


class StructureCorrection(BaseModel):
    id: str
    type: str
    label: str
    x: float = Field(ge=0.0, le=1.0)
    y: float = Field(ge=0.0, le=1.0)
    confidence: float = Field(default=1.0, ge=0.0, le=1.0)
    verified: bool = True
    custom_gold: Optional[int] = Field(default=None, ge=0)
    custom_elixir: Optional[int] = Field(default=None, ge=0)
    custom_dark_elixir: Optional[int] = Field(default=None, ge=0)


class VillageCorrectionRequest(BaseModel):
    structures: List[StructureCorrection]
    override_gold: Optional[int] = Field(default=None, ge=0)
    override_elixir: Optional[int] = Field(default=None, ge=0)
    override_dark_elixir: Optional[int] = Field(default=None, ge=0)
    army_replacement_cost: int = Field(default=0, ge=0)
    spell_replacement_cost: int = Field(default=0, ge=0)
    min_consider_score: int = Field(default=450_000, ge=0)
    notes: Optional[str] = None


class FarmingRecordRequest(BaseModel):
    village_id: Optional[int] = None
    village_label: str = ""
    gold_before: int = Field(ge=0)
    gold_after: int = Field(ge=0)
    elixir_before: int = Field(ge=0)
    elixir_after: int = Field(ge=0)
    dark_before: int = Field(ge=0)
    dark_after: int = Field(ge=0)
    army_cost: int = Field(default=0, ge=0)
    spell_cost: int = Field(default=0, ge=0)
    stars: int = Field(default=0, ge=0, le=3)
    destruction_pct: int = Field(default=0, ge=0, le=100)
    army_used: str = "Balloon + Dragon Rider"
    notes: str = ""


class FarmingRecommendRequest(BaseModel):
    army_replacement_cost: int = Field(default=0, ge=0)
    spell_replacement_cost: int = Field(default=0, ge=0)
    risk_penalty_per_threat_point: int = Field(default=4_500, ge=0)
    min_consider_score: int = Field(default=450_000, ge=0)


class WallProgressUpdateRequest(BaseModel):
    total_walls: Optional[int] = Field(default=None, ge=1)
    max_level_walls: Optional[int] = Field(default=None, ge=0)
    current_wall_level: Optional[int] = Field(default=None, ge=1)
    cost_per_wall_upgrade: Optional[int] = Field(default=None, ge=0)


@app.get("/health")
def health() -> Dict[str, Any]:
    return {
        "status": "ok",
        "service": "TH18 Dragon Balloon AI Backend",
        "vision_engine": detect_engine_name(),
        "opencv_available": HAS_OPENCV,
        "supported_structure_types": SUPPORTED_STRUCTURE_TYPES,
        "capacities": TH18_CAPACITIES,
        "disclaimer": DISCLAIMER,
    }


@app.post("/analyze-village")
async def analyze_village(request: Request) -> Dict[str, Any]:
    """Analyze a village screenshot upload (multipart 'file' or JSON 'image_base64'),
    save to SQLite, and score it. Works even if python-multipart is not installed for JSON mode.
    """
    content_type = request.headers.get("content-type", "")
    image_bytes: Optional[bytes] = None
    label = "Scanned Village"
    army_replacement_cost = 0
    spell_replacement_cost = 0
    min_consider_score = DEFAULT_SCORING_CONFIG.min_consider_score

    if "multipart/form-data" in content_type or "application/x-www-form-urlencoded" in content_type:
        try:
            form = await request.form()
        except Exception as exc:
            raise HTTPException(
                status_code=400,
                detail=f"Multipart upload requires python-multipart installed ({exc}). Or send JSON with image_base64.",
            ) from exc
        upload = form.get("file")
        if upload is not None and hasattr(upload, "read"):
            image_bytes = await upload.read()
        elif form.get("image_base64"):
            payload = str(form.get("image_base64")).split(",", 1)[-1]
            image_bytes = base64.b64decode(payload)
        label = str(form.get("label") or label)
        army_replacement_cost = int(form.get("army_replacement_cost") or 0)
        spell_replacement_cost = int(form.get("spell_replacement_cost") or 0)
        min_consider_score = int(form.get("min_consider_score") or min_consider_score)
    else:
        body = await request.json()
        if not isinstance(body, dict) or not body.get("image_base64"):
            raise HTTPException(status_code=400, detail="Provide multipart 'file' or JSON {'image_base64': '...'}.")
        try:
            payload = str(body["image_base64"]).split(",", 1)[-1]
            image_bytes = base64.b64decode(payload)
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Invalid base64 image: {exc}") from exc
        label = str(body.get("label") or label)
        army_replacement_cost = int(body.get("army_replacement_cost") or 0)
        spell_replacement_cost = int(body.get("spell_replacement_cost") or 0)
        min_consider_score = int(body.get("min_consider_score") or min_consider_score)

    if not image_bytes:
        raise HTTPException(status_code=400, detail="Screenshot payload is empty.")

    try:
        analysis = analyze_village_image(image_bytes)
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Could not decode image: {exc}") from exc

    cfg = ScoringConfig(
        estimated_army_replacement_cost=army_replacement_cost,
        estimated_spell_replacement_cost=spell_replacement_cost,
        min_consider_score=min_consider_score,
    )
    score_info = score_village(
        estimated_gold=analysis["estimated_gold"],
        estimated_elixir=analysis["estimated_elixir"],
        structures=analysis["structures"],
        config=cfg,
    )

    stored = db.insert_village(
        {
            **analysis,
            "label": label,
            "difficulty_score": score_info["difficulty_score"],
            "difficulty_label": score_info["difficulty_label"],
            "risk_penalty": score_info["risk_penalty"],
            "army_replacement_cost": score_info["army_replacement_cost"],
            "spell_replacement_cost": score_info["spell_replacement_cost"],
            "village_score": score_info["village_score"],
            "recommendation": score_info["recommendation"],
        }
    )
    return {
        "village": stored,
        "scoring": score_info,
        "wall_coverage_ratio": analysis["wall_coverage_ratio"],
        "disclaimer": DISCLAIMER,
    }


@app.post("/analyze-wall")
async def analyze_wall(request: Request) -> Dict[str, Any]:
    """Analyze a base screenshot (multipart 'file' or JSON 'image_base64') to estimate TH18 wall progress."""
    content_type = request.headers.get("content-type", "")
    image_bytes: Optional[bytes] = None
    apply_estimate = False

    if "multipart/form-data" in content_type or "application/x-www-form-urlencoded" in content_type:
        try:
            form = await request.form()
        except Exception as exc:
            raise HTTPException(
                status_code=400,
                detail=f"Multipart upload requires python-multipart installed ({exc}). Or send JSON with image_base64.",
            ) from exc
        upload = form.get("file")
        if upload is not None and hasattr(upload, "read"):
            image_bytes = await upload.read()
        elif form.get("image_base64"):
            payload = str(form.get("image_base64")).split(",", 1)[-1]
            image_bytes = base64.b64decode(payload)
        apply_estimate = str(form.get("apply_estimate", "false")).lower() == "true"
    else:
        body = await request.json()
        if not isinstance(body, dict) or not body.get("image_base64"):
            raise HTTPException(status_code=400, detail="Provide multipart 'file' or JSON {'image_base64': '...'}.")
        try:
            payload = str(body["image_base64"]).split(",", 1)[-1]
            image_bytes = base64.b64decode(payload)
        except Exception as exc:
            raise HTTPException(status_code=400, detail=f"Invalid base64 image: {exc}") from exc
        apply_estimate = bool(body.get("apply_estimate", False))

    if not image_bytes:
        raise HTTPException(status_code=400, detail="Screenshot payload is empty.")

    wall_row = db.get_wall_progress()
    try:
        result = analyze_wall_image(image_bytes, total_walls=wall_row["total_walls"])
    except Exception as exc:
        raise HTTPException(status_code=400, detail=f"Could not decode image: {exc}") from exc

    if apply_estimate:
        wall_row = db.update_wall_progress(
            max_level_walls=result["estimated_max_level_walls"],
            data_source="estimated_cv",
        )
    stats = compute_farming_statistics(db.list_farming_sessions())
    return {
        "wall_analysis": result,
        "wall_progress": compute_wall_progress_report(wall_row, stats),
    }


@app.get("/villages")
def list_villages(order_by_score: bool = Query(default=True)) -> Dict[str, Any]:
    return {"villages": db.list_villages(order_by_score=order_by_score)}


@app.put("/villages/{village_id}/structures")
def correct_village_structures(village_id: int, req: VillageCorrectionRequest) -> Dict[str, Any]:
    """Allow manual correction of incorrect CV structure detections & re-score village."""
    raw_structures = [s.model_dump() for s in req.structures]
    loot = estimate_loot_from_structures(raw_structures)
    gold = req.override_gold if req.override_gold is not None else loot["gold"]
    elixir = req.override_elixir if req.override_elixir is not None else loot["elixir"]
    dark = req.override_dark_elixir if req.override_dark_elixir is not None else loot["dark_elixir"]

    cfg = ScoringConfig(
        estimated_army_replacement_cost=req.army_replacement_cost,
        estimated_spell_replacement_cost=req.spell_replacement_cost,
        min_consider_score=req.min_consider_score,
    )
    score_info = score_village(gold, elixir, raw_structures, config=cfg)

    updated = db.update_village_corrections(
        village_id=village_id,
        structures=raw_structures,
        estimated_gold=gold,
        estimated_elixir=elixir,
        estimated_dark_elixir=dark,
        difficulty_score=score_info["difficulty_score"],
        difficulty_label=score_info["difficulty_label"],
        risk_penalty=score_info["risk_penalty"],
        village_score=score_info["village_score"],
        recommendation=score_info["recommendation"],
        is_verified=True,
        notes=req.notes,
    )
    if not updated:
        raise HTTPException(status_code=404, detail=f"Village {village_id} not found.")
    return {"village": updated, "scoring": score_info}


@app.post("/farming/record")
def record_farming_session(req: FarmingRecordRequest) -> Dict[str, Any]:
    session = db.insert_farming_session(req.model_dump())
    sessions = db.list_farming_sessions()
    stats = compute_farming_statistics(sessions)
    wall_report = compute_wall_progress_report(db.get_wall_progress(), stats)
    return {
        "session": session,
        "statistics": stats,
        "wall_progress": wall_report,
    }


@app.post("/farming/recommend")
def recommend_villages(req: FarmingRecommendRequest) -> Dict[str, Any]:
    villages = db.list_villages(order_by_score=False)
    cfg = ScoringConfig(
        estimated_army_replacement_cost=req.army_replacement_cost,
        estimated_spell_replacement_cost=req.spell_replacement_cost,
        risk_penalty_per_threat_point=req.risk_penalty_per_threat_point,
        min_consider_score=req.min_consider_score,
    )
    ranked: List[Dict[str, Any]] = []
    for v in villages:
        scoring = score_village(
            estimated_gold=v["estimated_gold"],
            estimated_elixir=v["estimated_elixir"],
            structures=v["structures"],
            config=cfg,
        )
        ranked.append(
            {
                "village_id": v["id"],
                "label": v["label"],
                "data_status": v["data_status"],
                "estimated_gold": v["estimated_gold"],
                "estimated_elixir": v["estimated_elixir"],
                "estimated_dark_elixir": v["estimated_dark_elixir"],
                "detection_confidence": v["detection_confidence"],
                **scoring,
            }
        )
    ranked.sort(key=lambda item: item["village_score"], reverse=True)
    return {
        "formula": "(Estimated Gold + Estimated Elixir) - Army Replacement Cost - Spell Replacement Cost - Risk Penalty",
        "config": req.model_dump(),
        "recommendations": ranked,
        "disclaimer": DISCLAIMER,
    }


@app.get("/farming/statistics")
def get_farming_statistics() -> Dict[str, Any]:
    sessions = db.list_farming_sessions()
    return {
        "statistics": compute_farming_statistics(sessions),
        "recent_sessions": sessions[:25],
    }


@app.get("/attack/strategy")
def get_attack_strategy(
    village_id: Optional[int] = Query(default=None),
    balloons: int = Query(default=14, ge=0, le=70),
    dragon_riders: int = Query(default=8, ge=0, le=14),
    siege: str = Query(default="Stone Slammer"),
) -> Dict[str, Any]:
    village = db.get_village(village_id) if village_id is not None else None
    if village_id is not None and village is None:
        raise HTTPException(status_code=404, detail=f"Village {village_id} not found.")
    return generate_attack_strategy(village=village, balloons=balloons, dragon_riders=dragon_riders, siege=siege)


@app.get("/wall-progress")
def get_wall_progress() -> Dict[str, Any]:
    stats = compute_farming_statistics(db.list_farming_sessions())
    return compute_wall_progress_report(db.get_wall_progress(), stats)


@app.put("/wall-progress")
def update_wall_progress(req: WallProgressUpdateRequest) -> Dict[str, Any]:
    row = db.update_wall_progress(
        total_walls=req.total_walls,
        max_level_walls=req.max_level_walls,
        current_wall_level=req.current_wall_level,
        cost_per_wall_upgrade=req.cost_per_wall_upgrade,
    )
    stats = compute_farming_statistics(db.list_farming_sessions())
    return compute_wall_progress_report(row, stats)


@app.get("/resource-estimate")
def get_resource_estimate(
    gold_storages: int = Query(default=4, ge=0, le=4),
    elixir_storages: int = Query(default=4, ge=0, le=4),
    collectors_mines: int = Query(default=6, ge=0, le=14),
    include_town_hall: bool = Query(default=True),
    army_cost: int = Query(default=0, ge=0),
    spell_cost: int = Query(default=0, ge=0),
) -> Dict[str, Any]:
    structures: List[Dict[str, Any]] = []
    if include_town_hall:
        structures.append({"type": "town_hall"})
    structures.extend({"type": "gold_storage"} for _ in range(gold_storages))
    structures.extend({"type": "elixir_storage"} for _ in range(elixir_storages))
    structures.extend({"type": "collector_mine"} for _ in range(collectors_mines))
    loot = estimate_loot_from_structures(structures)
    net_est = (loot["gold"] + loot["elixir"]) - army_cost - spell_cost
    return {
        "data_status": "estimated",
        "estimated_gold": loot["gold"],
        "estimated_elixir": loot["elixir"],
        "estimated_dark_elixir": loot["dark_elixir"],
        "combined_gold_elixir": loot["gold"] + loot["elixir"],
        "estimated_army_cost": army_cost,
        "estimated_spell_cost": spell_cost,
        "estimated_net_before_risk": net_est,
        "per_structure_defaults": ESTIMATED_LOOT_PER_STRUCTURE,
        "disclaimer": DISCLAIMER,
    }


def make_synthetic_sample_village_bytes(width: int = 640, height: int = 400) -> bytes:
    """Utility used by tests & quick demos to generate a clean synthetic village screenshot."""
    img = Image.new("RGB", (width, height), (76, 148, 62))
    draw = ImageDraw.Draw(img)
    # Stone wall perimeter ring
    draw.rectangle([120, 75, 520, 325], outline=(135, 140, 152), width=12)
    # Town Hall 18 meteorite blue/cyan center
    draw.rectangle([288, 168, 352, 232], fill=(42, 165, 224))
    # Gold storages (bright gold)
    draw.ellipse([180, 130, 228, 178], fill=(248, 210, 42))
    draw.ellipse([412, 222, 460, 270], fill=(248, 210, 42))
    # Elixir storages (vivid purple/magenta)
    draw.ellipse([412, 130, 460, 178], fill=(198, 68, 214))
    draw.ellipse([180, 222, 228, 270], fill=(198, 68, 214))
    # Defense clusters (red/crimson)
    for dx, dy in [(250, 120), (380, 120), (250, 270), (380, 270), (320, 105)]:
        draw.rectangle([dx - 16, dy - 16, dx + 16, dy + 16], fill=(212, 52, 48))
    buf = io.BytesIO()
    img.save(buf, format="PNG")
    return buf.getvalue()
