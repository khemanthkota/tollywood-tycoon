"""Reference settlement ledger. Persist ledger and cash atomically in the game."""
from beginner_protection import protection
from decimal import Decimal
import unittest

def settle(ledger, movie_id, profit, difficulty):
    if not isinstance(movie_id,str) or not movie_id.strip():
        raise ValueError("Movie ID required")
    if movie_id in ledger:
        return ledger, Decimal(0)
    result = protection(profit, len(ledger)+1, difficulty)
    updated = dict(ledger)
    updated[movie_id] = {"release_number":len(ledger)+1,
                         "assistance":str(result["assistance"])}
    return updated, result["assistance"]

class Tests(unittest.TestCase):
    def test_duplicate(self):
        ledger, credit = settle({}, "movie1", -100, "easy")
        self.assertEqual(credit,60)
        same, credit = settle(ledger,"movie1",-100,"easy")
        self.assertEqual(credit,0)
        self.assertEqual(same,ledger)
    def test_profitable_release_counts(self):
        ledger = {}
        for i in range(10):
            ledger, credit = settle(ledger,str(i),100,"easy")
            self.assertEqual(credit,0)
        ledger, credit = settle(ledger,"11",-100,"easy")
        self.assertEqual(credit,0)

if __name__ == "__main__":
    unittest.main()
