"""Provisional shared economics model; no producer strategy input."""
import math
import random
import unittest

def movie_result(crafts, story_quality, market, demand, competition, other_revenue, seed):
    # crafts: (story importance, recommended spend, actual spend, talent quality 0..1)
    if not crafts or not all(math.isfinite(x) and x>=0 for x in (story_quality,market,demand,competition,other_revenue)):
        raise ValueError("Invalid inputs")
    if story_quality>1 or demand>1 or competition>1: raise ValueError("Invalid normalized input")
    weighted=weight=cost=0
    for w,target,spend,talent in crafts:
        if not all(math.isfinite(x) and x>=0 for x in (w,target,spend,talent)) or target<=0 or talent>1:
            raise ValueError("Invalid craft")
        weighted+=w*talent*(1-math.exp(-2*spend/target))
        weight+=w
        cost+=spend
    if weight<=0 or cost<=0: raise ValueError("Positive weight and cost required")
    quality=.4*story_quality+.6*weighted/weight
    rng=random.Random(seed)
    reception=math.exp(rng.gauss(-.125,.5))
    breakout=rng.random()<.12*quality*demand
    if breakout: reception*=rng.uniform(1.5,3)
    reach=quality**2 * (0.35 + 0.65/(1+math.exp(-12*(quality-.72))))
    revenue=market*demand*(1-.5*competition)*reach*reception+other_revenue
    roi=(revenue-cost)/cost
    return dict(quality=quality,audience_reach=reach,revenue=revenue,cost=cost,profit=revenue-cost,roi=roi,
                outcome="flop" if roi<0 else "average" if roi<.25 else "hit" if roi<1 else "blockbuster")

class Tests(unittest.TestCase):
    def test_diminishing_returns(self):
        def q(s): return movie_result([(1,100,s,1)],1,100,1,0,0,1)["quality"]
        self.assertGreater(q(100)-q(50),q(150)-q(100))
    def test_irrelevant_spending(self):
        a=movie_result([(1,100,100,1),(0,100,10,1)],1,100,1,0,0,1)
        b=movie_result([(1,100,100,1),(0,100,100,1)],1,100,1,0,0,1)
        self.assertEqual(a["revenue"],b["revenue"])
        self.assertGreater(a["profit"],b["profit"])
if __name__=="__main__":
    unittest.main()
