"""Reference daily theater economics. Monetary values use consistent units."""
import math
import unittest

def market_day(films, screens, seats, shows, ticket_price, seasonal_demand, producer_share=.5, operating_cost=0):
    if min(screens,seats,shows,ticket_price,seasonal_demand,operating_cost)<0 or not 0<=producer_share<=1:
        raise ValueError("Invalid market inputs")
    if len({f["id"] for f in films})!=len(films): raise ValueError("Duplicate film")
    if any(not 0<=f["quality"]<=1 or min(f["owned_screens"],f["external_screens"])<0 for f in films):
        raise ValueError("Invalid film")
    if sum(f["owned_screens"]+f["external_screens"] for f in films)>screens:
        raise ValueError("Screen capacity exceeded")
    pressure=1+.15*max(0,len(films)-4)
    capacity=screens*seats*shows
    demand=min(capacity,capacity*seasonal_demand)
    weights=[(.2+.8*f["quality"]**2)*max(0,f["owned_screens"]+f["external_screens"]) for f in films]
    total=sum(weights)
    results=[]
    for f,w in zip(films,weights):
        allocated=f["owned_screens"]+f["external_screens"]
        cap=allocated*seats*shows
        admissions=min(cap,demand*w/total/pressure if total else 0)
        gross=admissions*ticket_price
        owned_fraction=f["owned_screens"]/allocated if allocated else 0
        producer=gross*producer_share
        exhibitor=gross*(1-producer_share)*owned_fraction
        results.append(dict(id=f["id"],occupancy=admissions/cap if cap else 0,gross=gross,
                            producer_revenue=producer,owned_exhibitor_revenue=exhibitor,
                            owned_exhibitor_profit=exhibitor-f["owned_screens"]*operating_cost,
                            studio_revenue=producer+exhibitor))
    return results

class Tests(unittest.TestCase):
    def test_festival(self):
        f=[dict(id="a",quality=.5,owned_screens=1,external_screens=0)]
        normal=market_day(f,1,100,4,100,.45)[0]
        festival=market_day(f,1,100,4,100,.75)[0]
        self.assertGreater(festival["gross"],normal["gross"])
        self.assertAlmostEqual(festival["occupancy"],.75)
        self.assertAlmostEqual(festival["studio_revenue"],festival["gross"])
    def test_external(self):
        f=[dict(id="a",quality=.5,owned_screens=0,external_screens=1)]
        r=market_day(f,1,100,4,100,.75)[0]
        self.assertEqual(r["owned_exhibitor_revenue"],0)
        self.assertEqual(r["studio_revenue"],r["gross"]*.5)
if __name__=="__main__":
    unittest.main()
