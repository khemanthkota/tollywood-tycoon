"""Reference career balancing model; money in lakh INR."""
import math
import random
import unittest

def clamp(x, lo, hi):
    return max(lo, min(hi, x))

def box_office(market_gross, quality, demand, star_draw, competition, marketing_reach, difficulty, seed):
    if market_gross < 0 or not 0 <= quality <= 100 or any(not 0 <= x <= 1 for x in (demand, star_draw, competition, marketing_reach)):
        raise ValueError("Invalid market input")
    if difficulty not in ("easy", "normal", "expert"):
        raise ValueError("Unknown difficulty")
    # Difficulty changes information and guidance, never the underlying market.
    volatility = .48
    rng = random.Random(seed)
    reception = .12 + 3.6*(quality/100)**3
    reach = .35 + .35*star_draw + .30*marketing_reach
    uncertainty = math.exp(rng.gauss(-volatility**2/2, volatility))
    breakout_probability = .18 * (quality/100)**2 * demand
    breakout = rng.uniform(1.8, 3.5) if rng.random() < breakout_probability else 1.0
    return market_gross * reception * reach * (.4+.6*demand) * (1-.5*competition) * uncertainty * breakout

def next_salary(current, recent_roi, popularity):
    if current < 0 or not 0 <= popularity <= 1:
        raise ValueError("Invalid salary input")
    return current * clamp(1 + .15*clamp(recent_roi,-1,2) + .1*(popularity-.5), .8, 1.35)

def solvency(cash, due, available_credit, saleable_assets):
    if min(due, available_credit, saleable_assets) < 0:
        raise ValueError("Invalid obligations")
    if cash >= due:
        return "healthy"
    if cash + available_credit >= due:
        return "credit_required"
    if cash + available_credit + saleable_assets >= due:
        return "restructuring_required"
    return "insolvency_risk"

class Tests(unittest.TestCase):
    def test_quality(self):
        args = (1000, .8,.5,.2,.7,"normal",42)
        self.assertGreater(box_office(args[0],90,*args[1:]),box_office(args[0],40,*args[1:]))
    def test_equal_profit_potential(self):
        for seed in range(100):
            results = [box_office(1000,85,.8,.5,.2,.7,d,seed) for d in ("easy","normal","expert")]
            self.assertEqual(results[0], results[1])
            self.assertEqual(results[1], results[2])
    def test_salary(self):
        self.assertLess(next_salary(100,-1,.5),100)
    def test_distress(self):
        self.assertEqual(solvency(10,100,20,80),"restructuring_required")
    def test_insolvency(self):
        self.assertEqual(solvency(10,100,20,30),"insolvency_risk")

if __name__ == "__main__":
    unittest.main()
