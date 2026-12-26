"""Village Screen & Wall Analyzer.

Uses OpenCV (cv2 + numpy) automatically when installed; falls back cleanly to a
deterministic Pillow HSV grid-clustering heuristic when native OpenCV is unavailable.

NO untested accuracy claims are made. Every structure detection returns a heuristic
confidence score and is tagged "estimated" until manually confirmed by the player.
"""
from __future__ import annotations

import colorsys
import io
import math
from typing import Any, Dict, List, Tuple

from PIL import Image

from .config import DISCLAIMER, ESTIMATED_LOOT_PER_STRUCTURE

try:
    import cv2  # type: ignore
    import numpy as np  # type: ignore

    HAS_OPENCV = True
except Exception:
    HAS_OPENCV = False


def detect_engine_name() -> str:
    return "opencv-hsv-contours" if HAS_OPENCV else "pillow-hsv-heuristic"


def analyze_village_image(image_bytes: bytes) -> Dict[str, Any]:
    """Analyze a Clash of Clans village screenshot and return detected structures,
    estimated loot, confidence, and candidate entry points.
    """
    img = Image.open(io.BytesIO(image_bytes)).convert("RGB")
    orig_w, orig_h = img.size

    if HAS_OPENCV:
        structures, wall_density = _analyze_with_opencv(img)
    else:
        structures, wall_density = _analyze_with_pillow(img)

    loot = estimate_loot_from_structures(structures)
    avg_conf = (
        round(sum(s["confidence"] for s in structures) / len(structures), 3)
        if structures
        else 0.0
    )
    entry_points = compute_entry_points(structures)

    return {
        "engine_used": detect_engine_name(),
        "image_width": orig_w,
        "image_height": orig_h,
        "structures": structures,
        "wall_coverage_ratio": round(wall_density, 3),
        "estimated_gold": loot["gold"],
        "estimated_elixir": loot["elixir"],
        "estimated_dark_elixir": loot["dark_elixir"],
        "data_status": "estimated",
        "detection_confidence": avg_conf,
        "entry_points": entry_points,
        "disclaimer": DISCLAIMER,
    }


def analyze_wall_image(image_bytes: bytes, total_walls: int = 325) -> Dict[str, Any]:
    """Estimate wall ring saturation & approximate maxed-segment ratio from a screenshot."""
    img = Image.open(io.BytesIO(image_bytes)).convert("RGB")
    orig_w, orig_h = img.size
    small = img.resize((120, 80))
    pixels = list(small.get_flattened_data() if hasattr(small, "get_flattened_data") else small.getdata())

    # TH18 wall heuristic: high-value cool/metallic/blue-cyan/gold trims vs lower dark/stone segments
    high_tier_px = 0
    mid_tier_px = 0
    total_px = len(pixels)
    for r, g, b in pixels:
        h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
        deg = h * 360.0
        # Bright metallic / cyan-white / blue meteorite trim (TH18 wall style)
        if (185 <= deg <= 235 and s > 0.22 and v > 0.45) or (v > 0.72 and s < 0.25):
            high_tier_px += 1
        # Gold / bronze / stone wall bands
        elif (28 <= deg <= 58 and s > 0.25 and v > 0.38) or (0.12 <= v <= 0.35 and s < 0.25):
            mid_tier_px += 1

    wall_signal = high_tier_px + mid_tier_px
    ratio = high_tier_px / wall_signal if wall_signal > 0 else 0.0
    estimated_maxed = int(round(max(0.0, min(1.0, ratio)) * total_walls))
    confidence = round(min(0.62, 0.22 + (wall_signal / max(1, total_px)) * 0.9), 3)

    return {
        "engine_used": detect_engine_name(),
        "image_width": orig_w,
        "image_height": orig_h,
        "total_walls": total_walls,
        "estimated_max_level_walls": estimated_maxed,
        "estimated_remaining_walls": max(0, total_walls - estimated_maxed),
        "high_tier_wall_ratio": round(ratio, 3),
        "detection_confidence": confidence,
        "data_status": "estimated",
        "note": (
            "Heuristic color/segment estimate only. Always verify and adjust your exact "
            "wall counts manually inside Wall Manager."
        ),
    }


def estimate_loot_from_structures(structures: List[Dict[str, Any]]) -> Dict[str, int]:
    """Sum configurable heuristic loot estimates from detected or corrected structures."""
    gold = 0
    elixir = 0
    dark = 0
    for s in structures:
        stype = s.get("type", "")
        contrib = ESTIMATED_LOOT_PER_STRUCTURE.get(stype)
        if not contrib:
            continue
        # Manual overrides take precedence if player set custom loot on a building
        if "custom_gold" in s and s["custom_gold"] is not None:
            gold += int(s["custom_gold"])
        else:
            gold += contrib["gold"]
        if "custom_elixir" in s and s["custom_elixir"] is not None:
            elixir += int(s["custom_elixir"])
        else:
            elixir += contrib["elixir"]
        if "custom_dark_elixir" in s and s["custom_dark_elixir"] is not None:
            dark += int(s["custom_dark_elixir"])
        else:
            dark += contrib["dark_elixir"]
    return {"gold": gold, "elixir": elixir, "dark_elixir": dark}


def compute_entry_points(structures: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
    """Compute top 3 candidate attack entry points around the perimeter using
    defense threat distance and storage accessibility.
    """
    candidates = [
        ("North (12 o'clock)", 0.50, 0.14),
        ("North-East (1–2 o'clock)", 0.80, 0.24),
        ("East (3 o'clock)", 0.86, 0.50),
        ("South-East (4–5 o'clock)", 0.78, 0.78),
        ("South (6 o'clock)", 0.50, 0.86),
        ("South-West (7–8 o'clock)", 0.22, 0.78),
        ("West (9 o'clock)", 0.14, 0.50),
        ("North-West (10–11 o'clock)", 0.20, 0.24),
    ]

    th = next((s for s in structures if s["type"] == "town_hall"), None)
    defenses = [s for s in structures if s["type"] == "defense"]
    loot_nodes = [
        s for s in structures if s["type"] in ("gold_storage", "elixir_storage", "collector_mine")
    ]

    scored: List[Dict[str, Any]] = []
    for label, cx, cy in candidates:
        th_dist = math.hypot(cx - th["x"], cy - th["y"]) if th else 0.5
        # Prefer close enough to secure TH18 safely, not buried under every defense
        th_bonus = max(0.0, 1.0 - th_dist * 1.15) * 40.0
        # Penalize dense defense wall right at entry
        nearby_defs = sum(1 for d in defenses if math.hypot(cx - d["x"], cy - d["y"]) < 0.28)
        def_penalty = nearby_defs * 8.5
        # Reward accessible loot clusters
        nearby_loot = sum(1 for l in loot_nodes if math.hypot(cx - l["x"], cy - l["y"]) < 0.34)
        loot_bonus = nearby_loot * 10.0
        score = round(max(10.0, min(98.0, 50.0 + th_bonus + loot_bonus - def_penalty)), 1)
        reason_parts = []
        if nearby_loot >= 2:
            reason_parts.append(f"{nearby_loot} nearby loot structures")
        if nearby_defs <= 2:
            reason_parts.append("lighter outer defense screen")
        else:
            reason_parts.append(f"{nearby_defs} close defenses (bring Freeze/Totem)")
        if th and th_dist < 0.48:
            reason_parts.append("direct Town Hall access")

        scored.append(
            {
                "label": label,
                "x": cx,
                "y": cy,
                "score": score,
                "reason": ", ".join(reason_parts) or "Balanced perimeter entry",
            }
        )

    scored.sort(key=lambda item: item["score"], reverse=True)
    return scored[:3]


def _analyze_with_pillow(img: Image.Image) -> Tuple[List[Dict[str, Any]], float]:
    """Portable 16×10 spatial grid HSV analyzer (zero native dependencies)."""
    grid_w, grid_h = 16, 10
    small = img.resize((grid_w * 4, grid_h * 4))
    w, h = small.size
    cell_w, cell_h = w // grid_w, h // grid_h

    structures: List[Dict[str, Any]] = []
    wall_cells = 0
    th_candidate: Tuple[float, float, float] | None = None

    counters: Dict[str, int] = {
        "gold_storage": 0,
        "elixir_storage": 0,
        "collector_mine": 0,
        "defense": 0,
        "wall": 0,
        "resource_building": 0,
    }

    for gy in range(grid_h):
        for gx in range(grid_w):
            # Ignore extreme UI HUD borders (top bar / bottom troop bar)
            if gy == 0 or gy == grid_h - 1:
                continue
            cx = (gx + 0.5) / grid_w
            cy = (gy + 0.5) / grid_h

            gold_votes = elixir_votes = red_def_votes = cyan_th_votes = green_votes = wall_votes = 0
            total = 0
            for py in range(gy * cell_h, (gy + 1) * cell_h):
                for px in range(gx * cell_w, (gx + 1) * cell_w):
                    r, g, b = small.getpixel((px, py))
                    hh, ss, vv = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
                    deg = hh * 360.0
                    total += 1
                    if 72 <= deg <= 145 and ss > 0.25 and vv > 0.25:
                        green_votes += 1
                    elif 34 <= deg <= 58 and ss > 0.55 and vv > 0.58:
                        gold_votes += 1
                    elif 265 <= deg <= 325 and ss > 0.42 and vv > 0.42:
                        elixir_votes += 1
                    elif (deg <= 18 or deg >= 342) and ss > 0.50 and vv > 0.40:
                        red_def_votes += 1
                    elif 185 <= deg <= 232 and ss > 0.35 and vv > 0.50:
                        cyan_th_votes += 1
                    elif ss < 0.20 and 0.26 <= vv <= 0.72:
                        wall_votes += 1

            # Skip pure grass tiles
            if green_votes / max(1, total) > 0.68:
                continue

            if wall_votes / total > 0.38:
                wall_cells += 1

            dist_center = math.hypot(cx - 0.5, cy - 0.5)
            # Track strongest TH18 meteorite/blue-gold core near middle
            th_score = (cyan_th_votes / total) * (1.2 - dist_center)
            if th_score > 0.16 and dist_center < 0.34:
                if th_candidate is None or th_score > th_candidate[2]:
                    th_candidate = (cx, cy, th_score)

            if gold_votes / total > 0.24 and counters["gold_storage"] < 4:
                counters["gold_storage"] += 1
                structures.append(_mk_structure("gold_storage", counters["gold_storage"], cx, cy, min(0.76, 0.38 + gold_votes / total)))
            elif elixir_votes / total > 0.24 and counters["elixir_storage"] < 4:
                counters["elixir_storage"] += 1
                structures.append(_mk_structure("elixir_storage", counters["elixir_storage"], cx, cy, min(0.76, 0.38 + elixir_votes / total)))
            elif red_def_votes / total > 0.20 and counters["defense"] < 12:
                counters["defense"] += 1
                structures.append(_mk_structure("defense", counters["defense"], cx, cy, min(0.72, 0.35 + red_def_votes / total)))
            elif dist_center > 0.24 and (gold_votes + elixir_votes) / total > 0.18 and counters["collector_mine"] < 8:
                counters["collector_mine"] += 1
                structures.append(_mk_structure("collector_mine", counters["collector_mine"], cx, cy, 0.42))
            elif wall_votes / total > 0.44 and counters["wall"] < 8:
                counters["wall"] += 1
                structures.append(_mk_structure("wall", counters["wall"], cx, cy, 0.36))

    # Ensure Town Hall is represented (fallback center estimate clearly marked low-confidence)
    if th_candidate is not None:
        structures.insert(
            0,
            {
                "id": "town_hall_1",
                "type": "town_hall",
                "label": "Town Hall (Estimated)",
                "x": round(th_candidate[0], 3),
                "y": round(th_candidate[1], 3),
                "confidence": round(min(0.78, 0.40 + th_candidate[2]), 3),
                "verified": False,
                "source": "heuristic",
            },
        )
    else:
        structures.insert(
            0,
            {
                "id": "town_hall_1",
                "type": "town_hall",
                "label": "Town Hall (Center Guess — Verify!)",
                "x": 0.50,
                "y": 0.48,
                "confidence": 0.28,
                "verified": False,
                "source": "fallback",
            },
        )

    wall_density = wall_cells / float(grid_w * (grid_h - 2))
    return structures, wall_density


def _analyze_with_opencv(img: Image.Image) -> Tuple[List[Dict[str, Any]], float]:
    """OpenCV HSV mask + contour detection pipeline (active when cv2 + numpy installed)."""
    rgb = np.array(img)
    bgr = cv2.cvtColor(rgb, cv2.COLOR_RGB2BGR)
    h, w = bgr.shape[:2]
    hsv = cv2.cvtColor(bgr, cv2.COLOR_BGR2HSV)

    masks = {
        "gold_storage": cv2.inRange(hsv, np.array([18, 125, 135]), np.array([34, 255, 255])),
        "elixir_storage": cv2.inRange(hsv, np.array([132, 95, 105]), np.array([162, 255, 255])),
        "defense": cv2.bitwise_or(
            cv2.inRange(hsv, np.array([0, 125, 95]), np.array([12, 255, 255])),
            cv2.inRange(hsv, np.array([168, 125, 95]), np.array([180, 255, 255])),
        ),
        "town_hall": cv2.inRange(hsv, np.array([92, 85, 125]), np.array([118, 255, 255])),
        "wall": cv2.inRange(hsv, np.array([0, 0, 70]), np.array([180, 50, 185])),
    }

    kernel = np.ones((5, 5), np.uint8)
    structures: List[Dict[str, Any]] = []
    min_area = max(120, int(w * h * 0.0022))

    # Town Hall — pick contour closest to center
    th_mask = cv2.morphologyEx(masks["town_hall"], cv2.MORPH_CLOSE, kernel)
    th_contours, _ = cv2.findContours(th_mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
    best_th = None
    for c in th_contours:
        area = cv2.contourArea(c)
        if area < min_area * 1.4:
            continue
        x, y, bw, bh = cv2.boundingRect(c)
        cx, cy = (x + bw / 2.0) / w, (y + bh / 2.0) / h
        if cy < 0.1 or cy > 0.9:
            continue
        score = area * (1.2 - math.hypot(cx - 0.5, cy - 0.5))
        if best_th is None or score > best_th[0]:
            best_th = (score, cx, cy)
    if best_th:
        structures.append(_mk_structure("town_hall", 1, best_th[1], best_th[2], 0.68))

    for stype, limit in [("gold_storage", 4), ("elixir_storage", 4), ("defense", 12)]:
        clean = cv2.morphologyEx(masks[stype], cv2.MORPH_OPEN, kernel)
        contours, _ = cv2.findContours(clean, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
        contours = sorted(contours, key=cv2.contourArea, reverse=True)
        idx = 0
        for c in contours:
            if idx >= limit:
                break
            area = cv2.contourArea(c)
            if area < min_area:
                continue
            x, y, bw, bh = cv2.boundingRect(c)
            cx, cy = (x + bw / 2.0) / w, (y + bh / 2.0) / h
            if cy < 0.1 or cy > 0.9:
                continue
            idx += 1
            conf = round(min(0.80, 0.42 + (area / (w * h)) * 8.0), 3)
            structures.append(_mk_structure(stype, idx, cx, cy, conf))

    wall_density = float(np.count_nonzero(masks["wall"])) / float(w * h)
    if not any(s["type"] == "town_hall" for s in structures):
        structures.insert(0, _mk_structure("town_hall", 1, 0.50, 0.48, 0.30))
    return structures, wall_density


def _mk_structure(stype: str, index: int, x: float, y: float, confidence: float) -> Dict[str, Any]:
    labels = {
        "town_hall": "Town Hall",
        "gold_storage": "Gold Storage",
        "elixir_storage": "Elixir Storage",
        "collector_mine": "Collector / Mine",
        "defense": "Defense Cluster",
        "wall": "Wall Segment",
        "resource_building": "Resource Building",
    }
    return {
        "id": f"{stype}_{index}",
        "type": stype,
        "label": f"{labels.get(stype, stype)} #{index}",
        "x": round(x, 3),
        "y": round(y, 3),
        "confidence": round(confidence, 3),
        "verified": False,
        "source": detect_engine_name(),
    }
