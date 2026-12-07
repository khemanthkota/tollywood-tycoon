"""Dashboard data model for beginner and expert views."""
from decimal import Decimal as D
from annual_close import ClosingLedger
import unittest

def dashboard(ledger, year, expert=False):
    r=ledger.report(year)
    prev=ledger.report(year-1)
    keys=("cash","net_worth","liabilities","net_profit","tax")
    cards=[{"metric":k,"value":str(r[k]),"change":str(r[k]-prev[k])} for k in keys]
    result={"year":year,"closed":year in ledger.closed,"unit":"INR lakh","cards":cards,
            "cash_warning":r["cash"]<0,"debt_warning":r["net_worth"]<0,
            "tax_status":"assessed" if year in ledger.closed else "not finalized"}
    if expert:
        result["statements"]={k:str(r[k]) for k in ("assets","liabilities","revenue","expenses","pretax_profit","tax","net_profit","opening_cash","cash")}
        result["cash_flow"]={k:str(v) for k,v in r["cash_flow"].items()}
        result["history"]=[{"year":y,"net_worth":str(ledger.report(y)["net_worth"]),"net_profit":str(ledger.report(y)["net_profit"])} for y in sorted({y for y,_,_ in ledger.entries.values() if y<=year}|{year})]
    return result

class Tests(unittest.TestCase):
    def test_dashboard(self):
        l=ClosingLedger()
        l.post("capital",1,[("cash",100),("capital",-100)],"financing")
        l.post("sale",1,[("cash",50),("movie_revenue",-50)],"operating")
        l.close(1)
        d=dashboard(l,1,True)
        self.assertEqual(d["statements"]["net_profit"],"37.50")
        self.assertEqual(d["cash_flow"]["financing"],"100")
        self.assertTrue(d["closed"])
        self.assertNotIn("statements",dashboard(l,1))
if __name__=="__main__":
    unittest.main()
