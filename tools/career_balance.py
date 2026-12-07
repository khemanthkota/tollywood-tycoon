"""Reference career balancing model; money in lakh INR."""
import math
import random
import unittest

def clamp(x, lo, hi):
    return max(lo, min(hi, x))

def box_office(market_gross, quality, demand, star_draw, competition, marketing_reach, difficulty, seed):
    if market_gross < 0 or not 0 <= quality <= 100 or any(not 0 <= x <= 1 for x in (demand, star_draw, competition, marketing_reach)):
        raise ValueError("Invalid market input")
    scale, volatility = {"easy": (1.15,.12), "normal": (1,.22), "expert": (.85,.32)}[difficulty]
    rng = random.Random(seed)
    reception = .25 + 1.5*(quality/100)**2
    reach = .35 + .35*star_draw + .30*marketing_reach
    uncertainty = math.exp(rng.gauss(-volatility**2/2, volatility))
    return market_gross * reception * reach * (.4+.6*demand) * (1-.5*competition) * scale * uncertainty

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
    def test_salary(self):
        self.assertLess(next_salary(100,-1,.5),100)
    def test_distress(self):
        self.assertEqual(solvency(10,100,20,80),"restructuring_required")
    def test_insolvency(self):
        self.assertEqual(solvency(10,100,20,30),"insolvency_risk")

if __name__ == "__main__":
    unittest.main()
