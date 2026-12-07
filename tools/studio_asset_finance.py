"""Standalone reference economics; all amounts in lakh INR."""
from decimal import Decimal as D
import unittest

def amount(x):
    x=D(str(x))
    if not x.is_finite() or x<0:
        raise ValueError("Invalid amount")
    return x

def fraction(x):
    x=amount(x)
    if x>1:
        raise ValueError("Invalid fraction")
    return x

def asset_value(purchase_price, age_months, monthly_depreciation, residual_fraction=".15"):
    price=amount(purchase_price)
    if type(age_months) is not int or age_months<0:
        raise ValueError("Invalid age")
    return max(price*fraction(residual_fraction),price*(1-fraction(monthly_depreciation))**age_months)

def resale(value, outstanding_debt, transaction_fee):
    return amount(value)-amount(outstanding_debt)-amount(transaction_fee)

def secured_loan_capacity(value, outstanding_debt, ltv=".65"):
    return max(D(0),amount(value)*fraction(ltv)-amount(outstanding_debt))

def lease_result(monthly_rent, months, setup_cost=0):
    if type(months) is not int or months<0:
        raise ValueError("Invalid duration")
    return amount(monthly_rent)*months+amount(setup_cost)

def theater_result(ticket_gross, exhibitor_share, concession_revenue, concession_cost, operating_cost, rent=0, debt_payment=0):
    ticket_income=amount(ticket_gross)*fraction(exhibitor_share)
    revenue=ticket_income+amount(concession_revenue)
    costs=sum(map(amount,(concession_cost,operating_cost,rent,debt_payment)))
    return {"ticket_income":ticket_income,"revenue":revenue,"cashflow":revenue-costs}

class Tests(unittest.TestCase):
    def test_depreciation(self):
        self.assertEqual(asset_value(100,1,".1"),90)
    def test_resale_debt(self):
        self.assertEqual(resale(100,60,5),35)
    def test_loan(self):
        self.assertEqual(secured_loan_capacity(100,20),45)
    def test_lease(self):
        self.assertEqual(lease_result(10,12,5),125)
    def test_theater(self):
        self.assertEqual(theater_result(100,".5",20,10,30)["cashflow"],30)

if __name__=="__main__":
    unittest.main()
