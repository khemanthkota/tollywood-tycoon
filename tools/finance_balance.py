"""Reference accounting model. All monetary inputs are lakh INR."""
import math
import unittest

def film_result(production, marketing, delay_cost, gross, producer_share, ott, other_rights=0):
    values = (production, marketing, delay_cost, gross, ott, other_rights)
    if any(not math.isfinite(x) or x < 0 for x in values) or not 0 <= producer_share <= 1:
        raise ValueError("Invalid financial input")
    cost = production + marketing + delay_cost
    revenue = gross * producer_share + ott + other_rights
    return {"cost": cost, "revenue": revenue, "profit": revenue-cost,
            "roi": (revenue-cost)/cost if cost else None,
            "break_even_gross": max(0, cost-ott-other_rights)/producer_share if producer_share else None}

class Tests(unittest.TestCase):
    def test_profitable(self):
        self.assertEqual(film_result(100,20,10,200,.5,50)["profit"],20)
    def test_loss(self):
        self.assertEqual(film_result(100,20,10,100,.5,0)["profit"],-80)
    def test_break_even(self):
        self.assertEqual(film_result(100,20,10,200,.5,30)["break_even_gross"],200)
    def test_invalid(self):
        with self.assertRaises(ValueError):
            film_result(100,20,10,200,1.2,30)

if __name__ == "__main__":
    unittest.main()
