"""Synthetic stress test of reference economics, not Android gameplay."""
import random
import statistics
from career_balance import box_office
from finance_balance import film_result

STRATEGIES = {
    "careful": (75, .8, .4, .2, .65, .30),
    "balanced": (80, .7, .6, .35, .7, .40),
    "aggressive": (85, .6, .85, .5, .8, .65),
}

def simulate(strategy, difficulty, seed, movies=20):
    quality, demand, stars, competition, marketing, spending = STRATEGIES[strategy]
    rng = random.Random(seed)
    cash = 1000
    profits = []
    for _ in range(movies):
        market = rng.uniform(500, 1500)
        cost = market * spending
        if cost > cash:
            return cash, profits, True
        gross = box_office(market, quality, demand, stars, competition, marketing, difficulty, rng.randrange(2**32))
        result = film_result(cost*.85, cost*.15, 0, gross, .5, cost*.25)
        cash += result["profit"]
        profits.append(result["profit"])
    return cash, profits, False

if __name__ == "__main__":
    for strategy in STRATEGIES:
        for difficulty in ("easy", "normal", "expert"):
            runs = [simulate(strategy, difficulty, seed) for seed in range(1000)]
            profits = [p for _, ps, _ in runs for p in ps]
            print(strategy, difficulty, "median cash", round(statistics.median(r[0] for r in runs),2),
                  "profitable share", round(sum(p>0 for p in profits)/len(profits),3),
                  "funding shortfall share", sum(r[2] for r in runs)/len(runs))
        assert all(simulate(strategy,"easy",s)==simulate(strategy,"expert",s) for s in range(1000))
