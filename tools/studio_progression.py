"""Reference progression rules; money in lakh INR."""
import unittest
from decimal import Decimal

def unlocked(releases, profitable_releases, cash):
    if not 0 <= profitable_releases <= releases:
        raise ValueError("Invalid release counts")
    features = ["basic_production", "rent_equipment", "hire_cast"]
    if releases >= 2:
        features += ["advanced_craft_management", "ott_negotiation"]
    if releases >= 4 and profitable_releases >= 2:
        features += ["parallel_productions", "equipment_purchase"]
    if releases >= 6 and profitable_releases >= 3:
        features += ["studio_expansion", "theater_investment"]
    return features

def investment_capacity(cash, committed_costs, monthly_overhead, reserve_months=3):
    values = [Decimal(str(x)) for x in (cash, committed_costs, monthly_overhead, reserve_months)]
    if any(not x.is_finite() for x in values) or min(values[1:]) < 0:
        raise ValueError("Invalid financial inputs")
    cash, committed, overhead, months = values
    return max(Decimal(0), cash-committed-overhead*months)

class Tests(unittest.TestCase):
    def test_reserve(self):
        self.assertEqual(investment_capacity(1000,400,100),300)
    def test_no_capacity(self):
        self.assertEqual(investment_capacity(100,80,20),0)
    def test_unlock(self):
        self.assertIn("studio_expansion",unlocked(6,3,1000))
        self.assertNotIn("studio_expansion",unlocked(5,3,1000))

if __name__ == "__main__":
    unittest.main()
