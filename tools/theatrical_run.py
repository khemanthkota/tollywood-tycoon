"""Reference daily theatrical run planner."""
import math
import unittest

def next_demand(previous, quality, occupancy, days, season_ratio=1):
    if not all(0<=x<=1 for x in (quality,occupancy)) or min(previous,days,season_ratio)<0:
        raise ValueError("Invalid demand inputs")
    return previous*season_ratio*math.exp(.35*(quality-.6)+.2*(occupancy-.5)-.025*days)

def allocate(films, owned, external, owner_override=None):
    """Allocate screens by expected exhibitor margin; overrides reserve owned screens."""
    if min(owned,external)<0 or len({f["id"] for f in films})!=len(films):
        raise ValueError("Invalid capacity or duplicate film")
    override=owner_override or {}
    result={f["id"]:dict(owned=0,external=0) for f in films}
    if any(k not in result or not isinstance(v,int) or v<0 for k,v in override.items()) or sum(override.values())>owned:
        raise ValueError("Invalid override")
    for k,v in override.items(): result[k]["owned"]=v
    for kind,count in (("owned",owned-sum(override.values())),("external",external)):
        for _ in range(count):
            def margin(f):
                n=sum(result[f["id"]].values())
                return min(f["screen_capacity"],max(0,f["expected_admissions"]-n*f["screen_capacity"]))*f["exhibitor_per_ticket"]-f["screen_cost"]
            best=max(films,key=margin,default=None)
            if best is None or margin(best)<=0: break
            result[best["id"]][kind]+=1
    return result

class Tests(unittest.TestCase):
    def test_override(self):
        f=[dict(id="a",screen_capacity=100,expected_admissions=10,exhibitor_per_ticket=5,screen_cost=100),dict(id="b",screen_capacity=100,expected_admissions=200,exhibitor_per_ticket=5,screen_cost=100)]
        r=allocate(f,1,1,{"a":1})
        self.assertEqual(r["a"]["owned"],1)
        self.assertEqual(r["b"]["external"],1)
    def test_word_of_mouth(self):
        self.assertGreater(next_demand(100,.9,.8,1),next_demand(100,.3,.8,1))
if __name__=="__main__":
    unittest.main()
