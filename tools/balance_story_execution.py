"""Provisional balancing model, separate from the playable Android engine."""
import math

def balanced_quality(story, ratings, incident_delta=0):
    crafts = story["craft_importance"]
    if set(ratings) != {c["craft_id"] for c in crafts}:
        raise ValueError("Missing or unknown craft")
    if any(not math.isfinite(v) or not 0 <= v <= 100 for v in ratings.values()):
        raise ValueError("Invalid rating")
    # Marketing and distribution affect commercial reach, not artistic quality.
    creative = [c for c in crafts if c["key"] not in ("publicity", "distribution")]
    weighted = sum(c["importance"] * ratings[c["craft_id"]] for c in creative) / sum(c["importance"] for c in creative)
    critical = [ratings[c["craft_id"]] for c in creative if c["level"] == "critical"]
    bottleneck = max(0, 65 - min(critical)) * 0.25 if critical else 0
    return max(0, min(100, 0.4 * story["quality_scores"]["overall_story_quality"] + 0.6 * weighted - bottleneck + incident_delta))

def expected_incidents(story):
    return sum(i["probability"] for i in story["production_incidents"])
