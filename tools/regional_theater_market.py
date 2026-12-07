"""Reference regional market model with capacity-constrained audience allocation."""
import math
import unittest

def regional_market(demand, theaters):
    if not math.isfinite(demand) or demand<0: raise ValueError("Invalid demand")
    if len({t["id"] for t in theaters})!=len(theaters): raise ValueError("Duplicate theater")
    for t in theaters:
        if any(not math.isfinite(t[k]) or t[k]<0 for k in ("capacity","appeal")): raise ValueError("Invalid theater")
    remaining=demand
    admissions={t["id"]:0.0 for t in theaters}
    active=[t for t in theaters if t["capacity"]>0 and t["appeal"]>0]
    while active and remaining>1e-8:
        weight=sum(t["capacity"]*t["appeal"] for t in active)
        used=0
        for t in active:
            k=t["id"]
            a=min(t["capacity"]-admissions[k],remaining*t["capacity"]*t["appeal"]/weight)
            admissions[k]+=a
            used+=a
        remaining=max(0,remaining-used)
        active=[t for t in active if t["capacity"]-admissions[t["id"]]>1e-8]
        if used<=1e-8: break
    chains={}
    for t in theaters:
        chains[t["owner"]]=chains.get(t["owner"],0)+admissions[t["id"]]
    capacity=sum(t["capacity"] for t in theaters)
    return dict(admissions=admissions,chain_admissions=chains,unserved=remaining,
                occupancy=sum(admissions.values())/capacity if capacity else 0,
                saturation=capacity/demand if demand else None)

def property_value(initial, annual_growth, years):
    if not all(math.isfinite(v) for v in (initial,annual_growth,years)) or initial<0 or annual_growth<=-1 or years<0:
        raise ValueError("Invalid valuation")
    return initial*(1+annual_growth)**years

class Tests(unittest.TestCase):
    def test_saturation(self):
        a=dict(id="a",owner="player",capacity=100,appeal=1)
        b=dict(a,id="b",owner="rival")
        self.assertEqual(regional_market(100,[a,b])["admissions"]["a"],50)
    def test_capacity(self):
        a=dict(id="a",owner="player",capacity=100,appeal=1)
        self.assertEqual(regional_market(150,[a])["unserved"],50)
    def test_value(self):
        self.assertAlmostEqual(property_value(100,.05,2),110.25)
if __name__=="__main__":
    unittest.main()
