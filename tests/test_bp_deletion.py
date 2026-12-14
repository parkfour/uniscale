"""Tests for deleting individual blood-pressure / weight readings from the hub vault."""
import json

import pytest
from fastapi.testclient import TestClient

from uniscale import server
from uniscale.readings import delete_reading, load_vault


def _write_lines(path, records):
    path.write_text("".join(json.dumps(r) + "\n" for r in records), encoding="utf-8")


def test_delete_reading_removes_target_and_near_duplicates_only(tmp_path):
    db = tmp_path / "measurements.jsonl"
    _write_lines(db, [
        {"type": "blood_pressure", "timestamp": "2026-11-08T12:24:29Z", "systolic": 142, "diastolic": 92, "pulse": 78},
        {"type": "blood_pressure", "timestamp": "2026-11-08T12:25:28+00:00", "systolic": 142, "diastolic": 92, "pulse": 78},
        {"type": "blood_pressure", "timestamp": "2026-11-08T12:26:00Z", "systolic": 118, "diastolic": 76, "pulse": 64},
        {"type": "blood_pressure", "timestamp": "2026-11-08T06:24:29Z", "systolic": 142, "diastolic": 92, "pulse": 78},
        {"type": "weight", "timestamp": "2026-11-08T12:25:00Z", "weight_kg": 80.0},
    ])

    # Deleting the 12:24:29Z reading also removes its 12:25:28 near-duplicate,
    # leaves the distinct 118/76 reading taken right after, leaves the 6h-shifted copy, and leaves weight untouched.
    removed = delete_reading("blood_pressure", "2026-11-08T12:24:29+00:00", str(db), systolic=142, diastolic=92)
    assert removed == 2

    remaining = load_vault(str(db))
    bps = [r for r in remaining if r["type"] == "blood_pressure"]
    weights = [r for r in remaining if r["type"] == "weight"]
    assert [(b["timestamp"], b["systolic"], b["diastolic"]) for b in bps] == [
        ("2026-11-08T06:24:29Z", 142, 92),
        ("2026-11-08T12:26:00Z", 118, 76),
    ]
    assert len(weights) == 1


@pytest.fixture
def client(tmp_path, monkeypatch):
    monkeypatch.setenv("UNISCALE_DB_PATH", str(tmp_path / "measurements.jsonl"))
    monkeypatch.setattr(server.config.server, "api_token", None)
    return TestClient(server.app)


def test_history_delete_endpoint(client, tmp_path):
    db = tmp_path / "measurements.jsonl"
    _write_lines(db, [
        {"type": "blood_pressure", "timestamp": "2026-11-08T12:25:28Z", "systolic": 142, "diastolic": 92, "pulse": 78, "device_name": "BP2"},
        {"type": "blood_pressure", "timestamp": "2026-11-09T08:00:00Z", "systolic": 120, "diastolic": 78, "pulse": 62, "device_name": "BP2"},
    ])

    res = client.post("/api/history/delete", json={
        "type": "blood_pressure",
        "timestamp": "2026-11-08T12:25:28Z",
        "systolic": 142,
        "diastolic": 92,
    })
    assert res.status_code == 200
    assert res.json() == {"status": "deleted", "success": True, "removed": 1}

    hist = client.get("/api/history?record_type=bp").json()["records"]
    assert len(hist) == 1
    assert hist[0]["systolic"] == 120

    missing = client.post("/api/history/delete", json={
        "type": "blood_pressure",
        "timestamp": "2026-11-08T12:25:28Z",
    })
    assert missing.status_code == 200
    assert missing.json()["status"] == "not_found"

    bad = client.post("/api/history/delete", json={"type": "ecg", "timestamp": "2026-11-08T12:25:28Z"})
    assert bad.status_code == 400
