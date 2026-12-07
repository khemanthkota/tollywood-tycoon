"""Reference territory release scheduling and collection forecasting."""
import math
import unittest

def forecast(ready_day, release_day, premiere_day, capacity, demand, quality, marketing, marketing_scale, ticket_price, exchange_rate):
    if not ready_day<=premiere_day<=release_day or not 0<=quality<=1:
        raise ValueError("Invalid dates or quality")
    if any(not math.isfinite(v) or v<0 for v in (capacity,demand,marketing,ticket_price)) or marketing_scale<=0 or exchange_rate<=0:
        raise ValueError("Invalid economics")
    lift=1+.4*(1-math.exp(-marketing/marketing_scale))
    daily=min(capacity,demand*(.3+.7*quality)*lift)
    premiere=min(capacity,daily*.6) if premiere_day<release_day else 0
    return dict(release_day=release_day,premiere_day=premiere_day,premiere_admissions=premiere,
                opening_admissions=daily,premiere_gross=premiere*ticket_price*exchange_rate,
                opening_gross=daily*ticket_price*exchange_rate,marketing_cost=marketing)

def report(rows):
    rows=list(rows)
    if len({r["territory"] for r in rows})!=len(rows): raise ValueError("Duplicate territory")
    return dict(premiere_gross=sum(r["premiere_gross"] for r in rows),
                opening_gross=sum(r["opening_gross"] for r in rows),
                marketing_cost=sum(r["marketing_cost"] for r in rows),
                calendar=sorted(rows,key=lambda r:r["release_day"]))

class Tests(unittest.TestCase):
    def test_no_double_count(self):
        self.assertEqual(forecast(1,3,3,100,100,.5,0,10,10,1)["premiere_gross"],0)
    def test_capacity(self):
        self.assertEqual(forecast(1,3,2,100,1000,1,10,10,10,1)["opening_admissions"],100)
    def test_marketing(self):
        a=forecast(1,3,2,100,50,.5,0,10,10,1)
        b=forecast(1,3,2,100,50,.5,10,10,10,1)
        self.assertGreater(b["opening_gross"],a["opening_gross"])
if __name__=="__main__":
    unittest.main()
