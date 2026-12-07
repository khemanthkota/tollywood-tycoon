"""Reference asset economics in lakh INR; not connected to Android."""
from decimal import Decimal
import unittest

def money(x):
    x = Decimal(str(x))
    if not x.is_finite() or x < 0:
        raise ValueError("Invalid amount")
    return x

def monthly_result(cash, assets, overhead, movie_cashflow=0):
    cash = Decimal(str(cash))
    flow = Decimal(str(movie_cashflow))
    if not cash.is_finite() or not flow.is_finite():
        raise ValueError("Invalid cash flow")
    income = maintenance = Decimal(0)
    for asset in assets:
        days = asset["rented_days"]
        own = asset["own_use_days"]
        if not 0 <= days <= 30 or not 0 <= own <= 30 or days + own > 30:
            raise ValueError("Asset double booked")
        income += money(asset["daily_rent"]) * days
        maintenance += money(asset["monthly_maintenance"])
    return {"cash": cash + flow + income - maintenance - money(overhead),
            "rental_income": income, "maintenance": maintenance}

def upgrade(cash, asset, cost, new_daily_rent, new_maintenance, reserve):
    cost, reserve = money(cost), money(reserve)
    cash = money(cash)
    if cash-cost < reserve:
        raise ValueError("Insufficient cash after reserve")
    updated = dict(asset, daily_rent=money(new_daily_rent),
                   monthly_maintenance=money(new_maintenance),
                   level=asset.get("level",1)+1)
    return cash-cost, updated

class Tests(unittest.TestCase):
    def test_income(self):
        a = dict(rented_days=10,own_use_days=20,daily_rent=2,monthly_maintenance=5)
        self.assertEqual(monthly_result(100,[a],10)["cash"],105)
    def test_double_booking(self):
        with self.assertRaises(ValueError):
            monthly_result(100,[dict(rented_days=20,own_use_days=20,daily_rent=2,monthly_maintenance=5)],0)
    def test_upgrade_reserve(self):
        with self.assertRaises(ValueError):
            upgrade(100,{},80,3,5,30)
    def test_upgrade(self):
        cash, asset = upgrade(100,{},50,3,5,30)
        self.assertEqual(cash,50)
        self.assertEqual(asset["level"],2)

if __name__ == "__main__":
    unittest.main()
