"""SQLite persistence layer for TH18 Dragon Balloon AI backend."""
from __future__ import annotations

import json
import sqlite3
import time
from contextlib import contextmanager
from pathlib import Path
from typing import Any, Dict, Iterator, List, Optional

from .config import DEFAULT_WALL_CONFIG

DEFAULT_DB_PATH = Path(__file__).resolve().parent.parent / "data" / "th18_ai.db"


class Database:
    def __init__(self, db_path: Path | str = DEFAULT_DB_PATH) -> None:
        self.db_path = Path(db_path)
        self.db_path.parent.mkdir(parents=True, exist_ok=True)
        self._init_schema()

    @contextmanager
    def connect(self) -> Iterator[sqlite3.Connection]:
        conn = sqlite3.connect(str(self.db_path))
        conn.row_factory = sqlite3.Row
        try:
            yield conn
            conn.commit()
        finally:
            conn.close()

    def _init_schema(self) -> None:
        with self.connect() as conn:
            conn.executescript(
                """
                CREATE TABLE IF NOT EXISTS analyzed_villages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    label TEXT NOT NULL,
                    engine_used TEXT NOT NULL,
                    image_width INTEGER NOT NULL,
                    image_height INTEGER NOT NULL,
                    structures_json TEXT NOT NULL,
                    estimated_gold INTEGER NOT NULL,
                    estimated_elixir INTEGER NOT NULL,
                    estimated_dark_elixir INTEGER NOT NULL,
                    is_verified INTEGER NOT NULL DEFAULT 0,
                    detection_confidence REAL NOT NULL,
                    difficulty_score REAL NOT NULL,
                    difficulty_label TEXT NOT NULL,
                    risk_penalty INTEGER NOT NULL,
                    army_replacement_cost INTEGER NOT NULL DEFAULT 0,
                    spell_replacement_cost INTEGER NOT NULL DEFAULT 0,
                    village_score INTEGER NOT NULL,
                    recommendation TEXT NOT NULL,
                    entry_points_json TEXT NOT NULL,
                    notes TEXT NOT NULL DEFAULT '',
                    created_at INTEGER NOT NULL
                );

                CREATE TABLE IF NOT EXISTS farming_sessions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    village_id INTEGER,
                    village_label TEXT NOT NULL DEFAULT '',
                    gold_before INTEGER NOT NULL,
                    gold_after INTEGER NOT NULL,
                    elixir_before INTEGER NOT NULL,
                    elixir_after INTEGER NOT NULL,
                    dark_before INTEGER NOT NULL,
                    dark_after INTEGER NOT NULL,
                    army_cost INTEGER NOT NULL DEFAULT 0,
                    spell_cost INTEGER NOT NULL DEFAULT 0,
                    stars INTEGER NOT NULL DEFAULT 0,
                    destruction_pct INTEGER NOT NULL DEFAULT 0,
                    army_used TEXT NOT NULL DEFAULT 'Balloon + Dragon Rider',
                    notes TEXT NOT NULL DEFAULT '',
                    created_at INTEGER NOT NULL,
                    FOREIGN KEY (village_id) REFERENCES analyzed_villages (id)
                );

                CREATE TABLE IF NOT EXISTS wall_progress (
                    id INTEGER PRIMARY KEY CHECK (id = 1),
                    total_walls INTEGER NOT NULL,
                    max_level_walls INTEGER NOT NULL,
                    current_wall_level INTEGER NOT NULL,
                    max_wall_level INTEGER NOT NULL,
                    cost_per_wall_upgrade INTEGER NOT NULL,
                    data_source TEXT NOT NULL DEFAULT 'configurable',
                    updated_at INTEGER NOT NULL
                );
                """
            )
            cur = conn.execute("SELECT COUNT(*) FROM wall_progress WHERE id = 1")
            if cur.fetchone()[0] == 0:
                conn.execute(
                    """
                    INSERT INTO wall_progress
                    (id, total_walls, max_level_walls, current_wall_level, max_wall_level, cost_per_wall_upgrade, data_source, updated_at)
                    VALUES (1, ?, 140, ?, ?, ?, 'configurable', ?)
                    """,
                    (
                        DEFAULT_WALL_CONFIG.total_walls,
                        DEFAULT_WALL_CONFIG.default_current_wall_level,
                        DEFAULT_WALL_CONFIG.max_wall_level,
                        DEFAULT_WALL_CONFIG.cost_per_wall_upgrade,
                        int(time.time() * 1000),
                    ),
                )

    def insert_village(self, data: Dict[str, Any]) -> Dict[str, Any]:
        now = int(time.time() * 1000)
        with self.connect() as conn:
            cur = conn.execute(
                """
                INSERT INTO analyzed_villages (
                    label, engine_used, image_width, image_height,
                    structures_json, estimated_gold, estimated_elixir, estimated_dark_elixir,
                    is_verified, detection_confidence, difficulty_score, difficulty_label,
                    risk_penalty, army_replacement_cost, spell_replacement_cost,
                    village_score, recommendation, entry_points_json, notes, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    data["label"],
                    data["engine_used"],
                    data["image_width"],
                    data["image_height"],
                    json.dumps(data["structures"]),
                    data["estimated_gold"],
                    data["estimated_elixir"],
                    data["estimated_dark_elixir"],
                    1 if data.get("is_verified") else 0,
                    data["detection_confidence"],
                    data["difficulty_score"],
                    data["difficulty_label"],
                    data["risk_penalty"],
                    data.get("army_replacement_cost", 0),
                    data.get("spell_replacement_cost", 0),
                    data["village_score"],
                    data["recommendation"],
                    json.dumps(data["entry_points"]),
                    data.get("notes", ""),
                    now,
                ),
            )
            vid = cur.lastrowid
        return self.get_village(vid)  # type: ignore[return-value]

    def get_village(self, village_id: int) -> Optional[Dict[str, Any]]:
        with self.connect() as conn:
            row = conn.execute("SELECT * FROM analyzed_villages WHERE id = ?", (village_id,)).fetchone()
        return self._row_to_village(row) if row else None

    def list_villages(self, order_by_score: bool = True) -> List[Dict[str, Any]]:
        order_clause = "village_score DESC, created_at DESC" if order_by_score else "created_at DESC"
        with self.connect() as conn:
            rows = conn.execute(f"SELECT * FROM analyzed_villages ORDER BY {order_clause}").fetchall()
        return [self._row_to_village(r) for r in rows]

    def update_village_corrections(
        self,
        village_id: int,
        structures: List[Dict[str, Any]],
        estimated_gold: int,
        estimated_elixir: int,
        estimated_dark_elixir: int,
        difficulty_score: float,
        difficulty_label: str,
        risk_penalty: int,
        village_score: int,
        recommendation: str,
        is_verified: bool = True,
        notes: Optional[str] = None,
    ) -> Optional[Dict[str, Any]]:
        with self.connect() as conn:
            existing = conn.execute("SELECT notes FROM analyzed_villages WHERE id = ?", (village_id,)).fetchone()
            if not existing:
                return None
            conn.execute(
                """
                UPDATE analyzed_villages
                SET structures_json = ?, estimated_gold = ?, estimated_elixir = ?,
                    estimated_dark_elixir = ?, is_verified = ?, difficulty_score = ?,
                    difficulty_label = ?, risk_penalty = ?, village_score = ?,
                    recommendation = ?, notes = ?
                WHERE id = ?
                """,
                (
                    json.dumps(structures),
                    estimated_gold,
                    estimated_elixir,
                    estimated_dark_elixir,
                    1 if is_verified else 0,
                    difficulty_score,
                    difficulty_label,
                    risk_penalty,
                    village_score,
                    recommendation,
                    notes if notes is not None else existing["notes"],
                    village_id,
                ),
            )
        return self.get_village(village_id)

    def insert_farming_session(self, data: Dict[str, Any]) -> Dict[str, Any]:
        now = int(time.time() * 1000)
        with self.connect() as conn:
            cur = conn.execute(
                """
                INSERT INTO farming_sessions (
                    village_id, village_label,
                    gold_before, gold_after, elixir_before, elixir_after, dark_before, dark_after,
                    army_cost, spell_cost, stars, destruction_pct, army_used, notes, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    data.get("village_id"),
                    data.get("village_label", ""),
                    data["gold_before"],
                    data["gold_after"],
                    data["elixir_before"],
                    data["elixir_after"],
                    data["dark_before"],
                    data["dark_after"],
                    data.get("army_cost", 0),
                    data.get("spell_cost", 0),
                    data.get("stars", 0),
                    data.get("destruction_pct", 0),
                    data.get("army_used", "Balloon + Dragon Rider"),
                    data.get("notes", ""),
                    now,
                ),
            )
            sid = cur.lastrowid
            row = conn.execute("SELECT * FROM farming_sessions WHERE id = ?", (sid,)).fetchone()
        return self._row_to_session(row)

    def list_farming_sessions(self) -> List[Dict[str, Any]]:
        with self.connect() as conn:
            rows = conn.execute("SELECT * FROM farming_sessions ORDER BY created_at DESC").fetchall()
        return [self._row_to_session(r) for r in rows]

    def get_wall_progress(self) -> Dict[str, Any]:
        with self.connect() as conn:
            row = conn.execute("SELECT * FROM wall_progress WHERE id = 1").fetchone()
        return dict(row)

    def update_wall_progress(
        self,
        total_walls: Optional[int] = None,
        max_level_walls: Optional[int] = None,
        current_wall_level: Optional[int] = None,
        cost_per_wall_upgrade: Optional[int] = None,
        data_source: str = "player_verified",
    ) -> Dict[str, Any]:
        cur_row = self.get_wall_progress()
        total = max(1, total_walls if total_walls is not None else cur_row["total_walls"])
        max_done = max(0, min(total, max_level_walls if max_level_walls is not None else cur_row["max_level_walls"]))
        lvl = max(1, min(cur_row["max_wall_level"], current_wall_level if current_wall_level is not None else cur_row["current_wall_level"]))
        cost = max(0, cost_per_wall_upgrade if cost_per_wall_upgrade is not None else cur_row["cost_per_wall_upgrade"])
        now = int(time.time() * 1000)
        with self.connect() as conn:
            conn.execute(
                """
                UPDATE wall_progress
                SET total_walls = ?, max_level_walls = ?, current_wall_level = ?,
                    cost_per_wall_upgrade = ?, data_source = ?, updated_at = ?
                WHERE id = 1
                """,
                (total, max_done, lvl, cost, data_source, now),
            )
        return self.get_wall_progress()

    @staticmethod
    def _row_to_village(row: sqlite3.Row) -> Dict[str, Any]:
        return {
            "id": row["id"],
            "label": row["label"],
            "engine_used": row["engine_used"],
            "image_width": row["image_width"],
            "image_height": row["image_height"],
            "structures": json.loads(row["structures_json"]),
            "estimated_gold": row["estimated_gold"],
            "estimated_elixir": row["estimated_elixir"],
            "estimated_dark_elixir": row["estimated_dark_elixir"],
            "is_verified": bool(row["is_verified"]),
            "data_status": "verified" if row["is_verified"] else "estimated",
            "detection_confidence": row["detection_confidence"],
            "difficulty_score": row["difficulty_score"],
            "difficulty_label": row["difficulty_label"],
            "risk_penalty": row["risk_penalty"],
            "army_replacement_cost": row["army_replacement_cost"],
            "spell_replacement_cost": row["spell_replacement_cost"],
            "village_score": row["village_score"],
            "recommendation": row["recommendation"],
            "entry_points": json.loads(row["entry_points_json"]),
            "notes": row["notes"],
            "created_at": row["created_at"],
        }

    @staticmethod
    def _row_to_session(row: sqlite3.Row) -> Dict[str, Any]:
        gold_gained = row["gold_after"] - row["gold_before"]
        elixir_gained = row["elixir_after"] - row["elixir_before"]
        dark_gained = row["dark_after"] - row["dark_before"]
        total_cost = row["army_cost"] + row["spell_cost"]
        net_profit = (gold_gained + elixir_gained) - total_cost
        return {
            "id": row["id"],
            "village_id": row["village_id"],
            "village_label": row["village_label"],
            "gold_before": row["gold_before"],
            "gold_after": row["gold_after"],
            "elixir_before": row["elixir_before"],
            "elixir_after": row["elixir_after"],
            "dark_before": row["dark_before"],
            "dark_after": row["dark_after"],
            "gold_gained": gold_gained,
            "elixir_gained": elixir_gained,
            "dark_gained": dark_gained,
            "army_cost": row["army_cost"],
            "spell_cost": row["spell_cost"],
            "net_profit": net_profit,
            "stars": row["stars"],
            "destruction_pct": row["destruction_pct"],
            "army_used": row["army_used"],
            "notes": row["notes"],
            "created_at": row["created_at"],
        }
