"""Reference theater investment evaluation; all cash flows use consistent currency."""
import math
import unittest

def evaluate(capex, annual_cashflows, discount_rate, terminal_value=0):
    flows=list(annual_cashflows)
    if not all(math.isfinite(x) for x in [capex,discount_rate,terminal_value,*flows]) or capex<0 or discount_rate<0 or terminal_value<0 or not flows:
        raise ValueError("Invalid investment")
    npv=-capex+sum(v/(1+discount_rate)**i for i,v in enumerate(flows,1))+terminal_value/(1+discount_rate)**len(flows)
    balance=-capex
    payback=0 if capex==0 else None
    for i,v in enumerate(flows,1):
        if payback is None and v>0 and balance+v>=0:
            payback=i-1-balance/v
        balance+=v
    return dict(npv=npv,payback_years=payback,net_cash=balance+terminal_value)

def project(screens,seats,shows,occupancy,ticket_price,exhibitor_share,ancillary_margin,annual_fixed,open_days=350):
    vals=[screens,seats,shows,occupancy,ticket_price,exhibitor_share,ancillary_margin,annual_fixed,open_days]
    if any(not math.isfinite(v) or v<0 for v in vals) or occupancy>1 or exhibitor_share>1 or open_days>366:
        raise ValueError("Invalid projection")
    admissions=screens*seats*shows*occupancy*open_days
    return dict(admissions=admissions,annual_cash=admissions*(ticket_price*exhibitor_share+ancillary_margin)-annual_fixed)

def upgrade(capex,before,after,years,discount_rate):
    if not isinstance(years,int) or years<=0: raise ValueError("Invalid horizon")
    return evaluate(capex,[after["annual_cash"]-before["annual_cash"]]*years,discount_rate)

class Tests(unittest.TestCase):
    def test_payback(self):
        self.assertAlmostEqual(evaluate(100,[40,40,40],0)["payback_years"],2.5)
    def test_no_payback(self):
        self.assertIsNone(evaluate(100,[10,10],.1)["payback_years"])
    def test_upgrade(self):
        self.assertEqual(upgrade(100,{"annual_cash":20},{"annual_cash":45},5,0)["payback_years"],4)
if __name__=="__main__":
    unittest.main()
