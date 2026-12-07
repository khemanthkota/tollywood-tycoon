"""Reference loss assistance; amounts in lakh INR."""
from decimal import Decimal
import unittest

def protection(profit, release_number, difficulty):
    if type(release_number) is not int or release_number < 1:
        raise ValueError("Release number must be a positive integer")
    rates = {"easy": (60,40,20), "normal": (30,20,10), "medium": (30,20,10), "expert": (0,0,0)}
    if difficulty not in rates:
        raise ValueError("Unknown difficulty")
    profit = Decimal(str(profit))
    if not profit.is_finite():
        raise ValueError("Invalid profit")
    tier = 0 if release_number <= 3 else 1 if release_number <= 6 else 2
    rate = rates[difficulty][tier] if release_number <= 10 else 0
    assistance = max(Decimal(0), -profit) * Decimal(rate) / 100
    return {"original_profit": profit, "assistance": assistance, "adjusted_profit": profit + assistance}

class Tests(unittest.TestCase):
    def test_boundaries(self):
        for n, easy, medium in [(1,60,30),(3,60,30),(4,40,20),(6,40,20),(7,20,10),(10,20,10),(11,0,0)]:
            self.assertEqual(protection(-100,n,"easy")["assistance"],easy)
            self.assertEqual(protection(-100,n,"medium")["assistance"],medium)
            self.assertEqual(protection(-100,n,"expert")["assistance"],0)
    def test_profit_unchanged(self):
        for d in ("easy","normal","expert"):
            self.assertEqual(protection(100,1,d)["adjusted_profit"],100)
    def test_zero(self):
        self.assertEqual(protection(0,1,"easy")["assistance"],0)

if __name__ == "__main__":
    unittest.main()
