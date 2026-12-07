"""Read Cinema Empire JSON and adapt story-specific spending to shared economics."""
import json
from common_movie_economics import movie_result

def adapt(story, spending=None, talent=None):
    importance={a["craft_id"]:a for a in story["craft_importance"]}
    allocation={a["craft_id"]:a["amount_lakhs"] for a in story["financials"]["budget_allocation"]}
    if set(importance)!=set(allocation) or len(importance)!=29:
        raise ValueError("Craft mismatch")
    total=sum(allocation.values())
    recommended=story["financials"]["recommended_budget"]
    if total<=0 or recommended<=0: raise ValueError("Invalid budget")
    targets={k:v*recommended/total for k,v in allocation.items()}
    spending=targets if spending is None else spending
    talent={} if talent is None else talent
    if set(spending)!=set(targets): raise ValueError("Missing craft spending")
    # Publicity and distribution are commercial costs, not artistic quality.
    # Zero allocation uses a small positive reference to satisfy model domain.
    crafts=[(0 if importance[k]["key"] in ("publicity","distribution") else importance[k]["importance"],
             max(.01,targets[k]),spending[k],talent.get(k,.9)) for k in sorted(targets)]
    return crafts,story["quality_scores"]["overall_story_quality"]/100

def evaluate(story, market, demand, competition, other_revenue, seed, spending=None,talent=None):
    crafts,quality=adapt(story,spending,talent)
    return movie_result(crafts,quality,market,demand,competition,other_revenue,seed)

if __name__=="__main__":
    import sys
    stories=json.load(open(sys.argv[1],encoding="utf-8"))["stories"]
    for story in stories:
        crafts,q=adapt(story)
        assert abs(sum(c[2] for c in crafts)-story["financials"]["recommended_budget"])<1e-6
        assert 0<=q<=1
    print("Validated",len(stories),"stories")
