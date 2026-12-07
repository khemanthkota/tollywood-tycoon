"""Reference adapters for game financial events."""
from decimal import Decimal as D
from studio_accounting import Ledger
import unittest

EVENTS={
"movie_income":("cash","movie_revenue","operating"),
"rental_income":("cash","rental_revenue","operating"),
"theater_income":("cash","theater_revenue","operating"),
"production_cost":("production","cash","operating"),
"salary":("payroll","cash","operating"),
"maintenance":("maintenance","cash","operating"),
"interest":("interest","cash","operating"),
"asset_purchase":("equipment","cash","investing"),
"loan_draw":("cash","loans","financing"),
"principal_payment":("loans","cash","financing"),
"depreciation":("depreciation_expense","depreciation",None),
"capital":("cash","capital","financing")}

def record(ledger,id,year,event,value):
    value=D(str(value))
    if not value.is_finite() or value<=0: raise ValueError("Positive amount required")
    debit,credit,category=EVENTS[event]
    return ledger.post(id,year,[(debit,value),(credit,-value)],category)

def pay_tax(ledger,tax_year,payment_year):
    if payment_year<tax_year: raise ValueError("Invalid payment year")
    entry=ledger.entries.get("tax:"+str(tax_year))
    if entry is None: raise ValueError("Tax not assessed")
    value=sum(v for a,v in entry[1] if a=="tax")
    return ledger.post("tax-payment:"+str(tax_year),payment_year,[("payables",value),("cash",-value)],"operating")

class Tests(unittest.TestCase):
    def test_events(self):
        l=Ledger()
        record(l,"a",1,"capital",100)
        record(l,"b",1,"loan_draw",50)
        record(l,"c",1,"movie_income",80)
        record(l,"d",1,"production_cost",40)
        record(l,"e",1,"principal_payment",10)
        self.assertEqual(l.report(1)["pretax_profit"],40)
        self.assertEqual(l.report(1)["cash"],180)
        l.settle_tax(1)
        self.assertTrue(pay_tax(l,1,2))
        self.assertFalse(pay_tax(l,1,2))
        self.assertEqual(l.report(2)["cash"],170)
        self.assertEqual(l.report(2)["pretax_profit"],0)
if __name__=="__main__":
    unittest.main()
