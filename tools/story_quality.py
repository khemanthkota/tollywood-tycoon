"""Standalone reference model; quality weights are provisional gameplay tuning."""
import math

def quality(story, ratings, incident_delta=0):
    weights = {c["craft_id"]: c["importance"] for c in story["craft_importance"]}
    if set(ratings) != set(weights):
        raise ValueError("All story crafts require a rating")
    if any(not math.isfinite(v) or not 0 <= v <= 100 for v in ratings.values()):
        raise ValueError("Invalid rating")
    execution = sum(weights[k]*ratings[k] for k in weights)/sum(weights.values())
    base = story["quality_scores"]["overall_story_quality"]
    return max(0, min(100, 0.4*base + 0.6*execution + incident_delta))

def resolve_incident(incident, solution_id):
    options = {s["solution_id"]: s for s in incident["solutions"]}
    if solution_id not in options:
        raise ValueError("Unknown solution")
    # Conservative temporary gate until individual options have explicit safety metadata.
    if incident["safety_critical"] and solution_id != incident["recommended_solution_id"]:
        raise ValueError("Safety review required")
    s = options[solution_id]
    return {"cost_lakhs": s["additional_cost_lakhs"],
            "days": s["additional_days"], "quality_delta": s["quality_impact"]}
