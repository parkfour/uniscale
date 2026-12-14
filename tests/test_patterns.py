import json
import os
from datetime import date, timedelta

from uniscale import ai
from uniscale.counter import set_counter
from uniscale.patterns import build_patterns, patterns_prompt
from uniscale.readings import load_vault

TODAY = date(2026, 11, 18)


def _vault(tmp_path, days=20):
    """D(out) taps of 0-2 a day; next-morning systolic goes up 6 per tap. Brewery visits every 4th day."""
    vault = str(tmp_path / "measurements.jsonl")
    with open(tmp_path / "profile.json", "w") as f:
        json.dump({"counter": {"title": "D Tracker", "elements": ["D(out)", "D(in)"]}}, f)
    records, stays = [], []
    for i in range(days):
        d = TODAY - timedelta(days=days - 1 - i)
        taps = i % 3
        set_counter({"D(out)": taps}, db_path=vault, target_date=d.isoformat())
        nxt = d + timedelta(days=1)
        records.append({"type": "blood_pressure", "timestamp": f"{nxt}T07:00:00", "systolic": 120 + 6 * taps,
                        "diastolic": 80, "pulse": 60})
        records.append({"type": "activity", "date": d.isoformat(), "steps": 5000 + 10 * i, "resting_heart_rate": 58})
        stays.append({"id": f"h{i}", "date": d.isoformat(), "avg_lat": 30.0, "avg_lon": -86.0, "name": "Home",
                      "duration_seconds": 50000})
        if i % 4 == 0:
            stays.append({"id": f"b{i}", "date": d.isoformat(), "avg_lat": 30.3, "avg_lon": -86.3,
                          "name": "Between Brewery", "duration_seconds": 7200})
    with open(vault, "w") as f:
        f.writelines(json.dumps(r) + "\n" for r in records)
    with open(tmp_path / "places.json", "w") as f:
        json.dump({"places": stays, "known": []}, f)
    return vault


def test_daily_log_and_next_day_pattern(tmp_path, monkeypatch):
    vault = _vault(tmp_path)
    monkeypatch.setattr("uniscale.patterns.local_today", lambda db_path=None: TODAY)
    data = build_patterns(vault, load_vault(vault))

    first = data["rows"][-1]
    assert first["date"] == TODAY.isoformat() and first["c:d_out"] == 19 % 3 and first["c:d_in"] == 0
    brewery_day = next(r for r in data["rows"] if r.get("places"))
    assert brewery_day["places"] == ["Between Brewery"] and brewery_day["away_h"] == 2.0  # Home isn't "away"

    top = data["patterns"][0]
    assert (top["driver"], top["metric"], top["when"]) == ("D(out)", "systolic BP", "next day")
    assert top["r"] == 1.0 and top["days"] >= 8
    assert not any(p["driver"] == "D(in)" for p in data["patterns"])  # never changes, so no correlation

    text = patterns_prompt(data)
    assert "D(out) vs next day systolic BP: r=+1.00" in text
    assert "date,D(out),D(in),away_h,places" in text and "Between Brewery" in text
    assert 'D(out), D(in) are how many times a day the person tapped each counter of their "D Tracker"' in text


def test_patterns_endpoint_gives_plain_lines(tmp_path, monkeypatch):
    from fastapi.testclient import TestClient
    import uniscale.server as server
    vault = _vault(tmp_path)
    monkeypatch.setattr("uniscale.patterns.local_today", lambda db_path=None: TODAY)
    monkeypatch.setattr(server, "get_db_path", lambda: vault)
    body = TestClient(server.app).get("/api/patterns").json()
    assert body["days"] == 90 and body["logged_days"] == 20
    assert body["patterns"][0]["text"] == "On days with more D(out), your top blood-pressure number the next day was higher: 132 vs 123 (strong link, 19 days)"


def test_log_days_trims_the_table_but_not_the_patterns(tmp_path, monkeypatch):
    vault = _vault(tmp_path, days=40)
    monkeypatch.setattr("uniscale.patterns.local_today", lambda db_path=None: TODAY)
    data = build_patterns(vault, load_vault(vault))
    short = patterns_prompt(data, log_days=10)
    assert (TODAY - timedelta(days=9)).isoformat() in short and (TODAY - timedelta(days=10)).isoformat() not in short
    assert "r=+1.00" in short


def test_no_counter_or_places_still_builds(tmp_path):
    vault = str(tmp_path / "measurements.jsonl")
    open(vault, "w").close()
    data = build_patterns(vault, [])
    assert data == {"title": None, "counters": {}, "rows": [], "formula": None, "patterns": []}
    assert patterns_prompt(data) == ""


def test_dossier_carries_the_patterns_and_context_follows_config(tmp_path, monkeypatch):
    vault = _vault(tmp_path)
    monkeypatch.setattr("uniscale.patterns.local_today", lambda db_path=None: TODAY)
    sent = {}

    def fake_query(chat, **kw):
        sent["system"] = chat[0]["content"]
        return "ok", False
    monkeypatch.setattr(ai, "query_chat", fake_query)

    ai.chat_with_agent([{"role": "user", "content": "hi"}], db_path=vault, context_tokens=32768)
    assert "Daily Log (last 90 days" in sent["system"] and "D(out) vs next day systolic BP" in sent["system"]
    ai.chat_with_agent([{"role": "user", "content": "hi"}], db_path=vault)
    assert "Daily Log (last 30 days" in sent["system"]

    big = [{"role": "system", "content": "s"}] + [{"role": r, "content": "x" * 3000}
                                                    for r in ("user", "assistant") * 20]
    assert len(ai._fit_context(big, 32768)) > len(ai._fit_context(big))


def test_bins_show_the_shape_and_the_prompt_forbids_invented_ones():
    from uniscale.patterns import find_patterns
    # Sleep score flat at 70 up to 3 h away, then 50: a step a straight line can't show
    rows = [{"date": (TODAY - timedelta(days=40 - i)).isoformat(), "away_h": i % 5 + 0.5, "places": [],
             "sleep_score": None} for i in range(40)]
    for prev, row in zip(rows, rows[1:]):
        row["sleep_score"] = 70.0 if prev["away_h"] < 3 else 50.0
    pats = [p for p in find_patterns({"rows": rows, "counters": {}})
            if p["metric"] == "sleep score" and p["when"] == "next day"]
    bins = pats[0]["bins"]
    assert [b["avg"] for b in bins][0] == 70.0 and bins[-1]["avg"] == 50.0
    assert sum(b["days"] for b in bins) == pats[0]["days"]
    text = patterns_prompt({"rows": rows, "counters": {}, "patterns": pats})
    assert "by hours away from home: 0.5-" in text and "Never state a threshold" in text


def test_workouts_are_drivers(tmp_path, monkeypatch):
    """Runs every other day; the next morning's resting HR drops 1 bpm per km. Pace and peak HR land in the log."""
    vault = str(tmp_path / "measurements.jsonl")
    records = []
    for i in range(20):
        d = TODAY - timedelta(days=19 - i)
        km = 5 + i % 3 if i % 2 else 0
        if km:
            records.append({"type": "workout", "sport": "running", "timestamp": f"{d}T08:00:00",
                            "duration_seconds": km * 330, "distance_km": km, "max_heart_rate": 160 + km})
        records.append({"type": "activity", "date": (d + timedelta(days=1)).isoformat(),
                        "resting_heart_rate": 60 - km})
    with open(vault, "w") as f:
        f.writelines(json.dumps(r) + "\n" for r in records)
    monkeypatch.setattr("uniscale.patterns.local_today", lambda db_path=None: TODAY)
    data = build_patterns(vault, load_vault(vault))

    run_day = next(r for r in data["rows"] if r.get("run_km"))
    assert run_day["run_pace"] == 5.5 and run_day["peak_hr"] == 160 + run_day["run_km"]
    rest_day = next(r for r in data["rows"] if r["date"] > data["rows"][1]["date"] and r.get("run_km") == 0)
    assert rest_day["workout_min"] == 0 and "run_pace" not in rest_day
    assert any((p["driver"], p["metric"], p["when"]) == ("run distance (km)", "resting HR", "next day")
               and p["r"] < -0.9 for p in data["patterns"])
    assert ",workout_min,run_km,run_pace,peak_hr," in patterns_prompt(data)


def test_describe_reads_as_plain_sentences():
    from uniscale.patterns import describe
    assert describe({"driver": "run pace (min/km, higher = slower)", "metric": "weight (lb)", "when": "next day",
                     "avg_high": 139.04, "avg_low": 138.62, "r": 0.45, "days": 8}) == \
        "On days with a slower run pace, your weight the next day was higher: 139.0 lb vs 138.6 lb (moderate link, 8 days)"
    assert describe({"driver": "going to Gym", "metric": "resting HR", "when": "same day",
                     "avg_high": 58.2, "avg_low": 61.9, "r": -0.62, "days": 12}) == \
        "On days you went to Gym, your resting heart rate that day was lower: 58 bpm vs 62 bpm (strong link, 12 days)"


def test_describe_plural_metric_takes_were():
    from uniscale.patterns import describe
    assert describe({"driver": "workout minutes", "metric": "steps", "when": "same day",
                     "avg_high": 19368, "avg_low": 11003, "r": 0.8, "days": 90}) == \
        "On days with more workout minutes, your steps that day were higher: 19,368 vs 11,003 (strong link, 90 days)"
