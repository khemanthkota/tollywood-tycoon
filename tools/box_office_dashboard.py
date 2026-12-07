"""Reference reporting; monetary values already converted to studio currency."""
from collections import defaultdict
import unittest

def dashboard(rows, release_days):
    seen=set()
    films={}
    for r in rows:
        key=(r["movie"],r["territory"],r["day"])
        if key in seen: raise ValueError("Duplicate daily settlement")
        seen.add(key)
        f=films.setdefault(r["movie"],dict(gross=0,receipts=0,expenses=0,opening=0,opening_weekend=0,domestic=0,overseas=0))
        start=release_days[(r["movie"],r["territory"])]
        for k in ("gross","receipts","expenses"): f[k]+=r[k]
        f["domestic" if r["domestic"] else "overseas"]+=r["gross"]
        if r["day"]==start: f["opening"]+=r["gross"]
        if start<=r["day"]<start+3: f["opening_weekend"]+=r["gross"]
    for f in films.values(): f["distribution_net"]=f["receipts"]-f["expenses"]
    rankings={k:sorted(films,key=lambda m:(-films[m][k],m)) for k in ("gross","opening","opening_weekend","distribution_net")}
    return dict(films=films,rankings=rankings)

class Tests(unittest.TestCase):
    def test_staggered(self):
        rows=[dict(movie="a",territory=t,day=d,gross=100,receipts=50,expenses=10,domestic=t=="home") for t,d in [("home",1),("USA",5)]]
        r=dashboard(rows,{("a","home"):1,("a","USA"):5})["films"]["a"]
        self.assertEqual(r["opening"],200)
        self.assertEqual(r["distribution_net"],80)
    def test_duplicate(self):
        r=dict(movie="a",territory="home",day=1,gross=100,receipts=50,expenses=0,domestic=True)
        with self.assertRaises(ValueError): dashboard([r,r],{("a","home"):1})
if __name__=="__main__":
    unittest.main()
