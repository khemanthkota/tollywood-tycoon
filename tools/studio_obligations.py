"""Simplified fictional game economics, amounts in lakh INR."""
from decimal import Decimal as D
import unittest

def amount(x):
    x=D(str(x))
    if not x.is_finite() or x<0:
        raise ValueError("Invalid amount")
    return x

def rate(x):
    x=amount(x)
    if x>1:
        raise ValueError("Invalid rate")
    return x

def annual_tax(revenue, deductible_expenses, prior_losses=0, tax_rate=".25"):
    net=amount(revenue)-amount(deductible_expenses)-amount(prior_losses)
    return {"tax":max(D(0),net)*rate(tax_rate),"loss_carryforward":max(D(0),-net)}

def payroll(employees):
    total=D(0)
    for e in employees:
        salary=amount(e["monthly_salary"])
        total+=salary*(1+rate(e.get("benefit_rate",0)))+amount(e.get("bonus",0))
    return total

def auction_settlement(winning_bid, secured_debt, auction_fee):
    proceeds=max(D(0),amount(winning_bid)-amount(auction_fee))
    debt=amount(secured_debt)
    return {"debt_repaid":min(debt,proceeds),"remaining_debt":max(D(0),debt-proceeds),
            "owner_cash":max(D(0),proceeds-debt)}

class Tests(unittest.TestCase):
    def test_tax(self):
        self.assertEqual(annual_tax(500,300,100)["tax"],25)
    def test_loss(self):
        self.assertEqual(annual_tax(100,200)["loss_carryforward"],100)
    def test_payroll(self):
        self.assertEqual(payroll([dict(monthly_salary=10,benefit_rate=".2",bonus=3)]),15)
    def test_auction_shortfall(self):
        self.assertEqual(auction_settlement(80,100,5)["remaining_debt"],25)
    def test_auction_surplus(self):
        self.assertEqual(auction_settlement(120,100,5)["owner_cash"],15)

if __name__=="__main__":
    unittest.main()
