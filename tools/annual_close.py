from studio_accounting import Ledger
from decimal import Decimal
import unittest

class ClosingLedger(Ledger):
    def __init__(self):
        super().__init__()
        self.closed={}
    def post(self,id,year,lines,cash_category=None):
        if year in self.closed:
            raise ValueError("Financial year closed")
        return super().post(id,year,lines,cash_category)
    def close(self,year,rate=".25"):
        if year in self.closed:
            return self.closed[year].copy()
        if any(y<year and y not in self.closed for y,_,_ in self.entries.values()):
            raise ValueError("Close earlier years first")
        self.settle_tax(year,rate)
        self.closed[year]=self.report(year)
        return self.closed[year].copy()
    def comparison(self,year):
        current=self.report(year)
        previous=self.report(year-1)
        return {k:{"current":current[k],"previous":previous[k],"change":current[k]-previous[k]}
                for k in ("cash","assets","liabilities","net_worth","revenue","expenses","net_profit","tax")}

class Tests(unittest.TestCase):
    def test_close(self):
        l=ClosingLedger()
        l.post("sale",1,[("cash",100),("movie_revenue",-100)],"operating")
        self.assertEqual(l.close(1)["net_profit"],75)
        self.assertEqual(l.close(1)["tax"],25)
        with self.assertRaises(ValueError):
            l.post("late",1,[("cash",1),("movie_revenue",-1)],"operating")
        self.assertEqual(l.comparison(1)["net_worth"]["change"],75)

if __name__=="__main__":
    unittest.main()
