"""Reference theater expansion cash-flow model."""
from math import isfinite
import unittest

def expansion(mode, start_day, setup_days, price, cash, loan=0, annual_rate=0, months=120, monthly_rent=0):
    if mode not in ("build","purchase","lease"): raise ValueError("Unknown acquisition mode")
    if any(not isfinite(v) or v<0 for v in (setup_days,price,cash,loan,annual_rate,monthly_rent)) or months<=0 or loan>price:
        raise ValueError("Invalid terms")
    if mode!="lease" and monthly_rent: raise ValueError("Rent requires lease")
    equity=price-loan
    if equity>cash: raise ValueError("Insufficient cash")
    rate=annual_rate/12
    payment=loan*rate/(1-(1+rate)**(-months)) if rate else loan/months
    return dict(mode=mode,opening_day=start_day+setup_days,cash_remaining=cash-equity,
                loan_balance=loan,monthly_payment=payment,monthly_rent=monthly_rent,
                monthly_commitment=payment+monthly_rent,owns_property=mode!="lease")

def resale(mode, market_value, loan_balance, selling_cost=0):
    if mode not in ("build","purchase"): raise ValueError("Leased property cannot be sold")
    if any(not isfinite(v) or v<0 for v in (market_value,loan_balance,selling_cost)):
        raise ValueError("Invalid resale terms")
    return market_value-loan_balance-selling_cost

class Tests(unittest.TestCase):
    def test_build(self):
        r=expansion("build",10,180,100,50,60)
        self.assertEqual(r["opening_day"],190)
        self.assertEqual(r["cash_remaining"],10)
    def test_lease(self):
        self.assertFalse(expansion("lease",0,10,5,20,monthly_rent=2)["owns_property"])
    def test_resale(self):
        self.assertEqual(resale("purchase",100,40,5),55)
if __name__=="__main__":
    unittest.main()
