"""Validate the supplied Cinema Empire JSON before importing it into the game."""
import json
import sys
from collections import Counter
from decimal import Decimal

CRAFT_KEYS = (
    "writing", "direction", "casting", "production_management", "art_direction",
    "costume", "location", "cinematography", "lighting", "acting", "makeup",
    "stunts", "choreography", "production_sound", "set_construction", "props",
    "editing", "visual_effects", "music", "sound_design", "dubbing",
    "color_grading", "publicity", "distribution", "camera_operations",
    "hair_styling", "singing", "practical_effects", "transportation",
)

def validate(data):
    stories = data["stories"]
    errors = []
    if len(stories) != 1000:
        errors.append("Expected 1000 stories")
    for field in ("story_id", "title", "synopsis"):
        if len({s[field] for s in stories}) != len(stories):
            errors.append("Duplicate " + field)
    for s in stories:
        sid = s["story_id"]
        crafts = s["craft_importance"]
        if {c["craft_id"]: c["key"] for c in crafts} != dict(enumerate(CRAFT_KEYS, 1)) or len(crafts) != 29:
            errors.append(sid + ": craft mapping")
        if any(not 0 <= c["importance"] <= 100 for c in crafts):
            errors.append(sid + ": craft importance")
        p = s["production_requirements"]
        if sum(p[k] for k in ("pre_production_days", "shooting_days", "post_production_days")) != p["total_schedule_days"]:
            errors.append(sid + ": schedule")
        f = s["financials"]
        a = f["budget_allocation"]
        if len(a) != 29 or {c["craft_id"] for c in a} != set(range(1,30)):
            errors.append(sid + ": budget craft mapping")
        if not 0 <= f["minimum_viable_budget"] <= f["recommended_budget"] <= f["premium_budget"]:
            errors.append(sid + ": budget ordering")
        total = sum(Decimal(str(c["amount_lakhs"])) for c in a)
        if abs(total - Decimal(str(f["recommended_budget"]))) > Decimal("0.15"):
            errors.append(sid + ": budget allocation mismatch")
    return errors

if __name__ == "__main__":
    with open(sys.argv[1], encoding="utf-8") as f:
        data = json.load(f)
    errors = validate(data)
    print("Stories:", len(data["stories"]))
    print("Genres:", dict(Counter(s["primary_genre"] for s in data["stories"])))
    print("Errors:", len(errors))
    for error in errors:
        print(error)
    sys.exit(bool(errors))
