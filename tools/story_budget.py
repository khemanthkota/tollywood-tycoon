"""Reference budget calculation, in lakh INR; not yet wired to Android."""
from decimal import Decimal
import unittest

def revised_budget(story, replacements):
    """Replace complete craft allocations, not incremental or partial salaries."""
    financials = story["financials"]
    allocations = {row["craft_id"]: Decimal(str(row["amount_lakhs"]))
                   for row in financials["budget_allocation"]}
    if not set(replacements).issubset(allocations):
        raise ValueError("Unknown craft")
    delta = Decimal(0)
    for craft_id, amount in replacements.items():
        amount = Decimal(str(amount))
        if not amount.is_finite() or amount < 0:
            raise ValueError("Invalid replacement amount")
        delta += amount - allocations[craft_id]
    return Decimal(str(financials["recommended_budget"])) + delta

class BudgetTests(unittest.TestCase):
    def setUp(self):
        self.story = {"financials": {"recommended_budget": 100,
            "budget_allocation": [{"craft_id": 2, "amount_lakhs": 10},
                                  {"craft_id": 10, "amount_lakhs": 20}]}}
    def test_replace(self):
        self.assertEqual(revised_budget(self.story, {2: 15, 10: 25}), 110)
    def test_unchanged(self):
        self.assertEqual(revised_budget(self.story, {}), 100)
    def test_unknown(self):
        with self.assertRaises(ValueError):
            revised_budget(self.story, {99: 10})
    def test_negative(self):
        with self.assertRaises(ValueError):
            revised_budget(self.story, {2: -1})

if __name__ == "__main__":
    unittest.main()
