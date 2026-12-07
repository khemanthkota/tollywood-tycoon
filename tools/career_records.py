"""Reference career records. CPI values and achievement thresholds are game inputs."""
import math
import unittest

def records(movies, cpi, base_year, thresholds):
    if base_year not in cpi or any(not math.isfinite(v) or v<=0 for v in cpi.values()):
        raise ValueError("Invalid price index")
    seen=set()
    rows=[]
    for m in movies:
        if m["id"] in seen: raise ValueError("Duplicate movie")
        seen.add(m["id"])
        if m["year"] not in cpi or m["gross"]<0 or m["cost"]<=0: raise ValueError("Invalid movie")
        rows.append(dict(m,real_gross=m["gross"]*cpi[base_year]/cpi[m["year"]],
                         roi=(m["receipts"]-m["cost"])/m["cost"]))
    rankings={}
    for industry in sorted({m["industry"] for m in rows}):
        subset=[m for m in rows if m["industry"]==industry]
        rankings[industry]={k:[m["id"] for m in sorted(subset,key=lambda m:(-m[k],m["id"]))] for k in ("gross","real_gross","roi")}
    producers={}
    for p in sorted({m["producer"] for m in rows}):
        own=[m for m in rows if m["producer"]==p]
        metrics=dict(movies=len(own),hits=sum(m["roi"]>=.25 for m in own),
                     blockbusters=sum(m["roi"]>=1 for m in own),
                     real_gross=sum(m["real_gross"] for m in own))
        achievements=[name for name,(metric,target) in thresholds.items() if metrics[metric]>=target]
        producers[p]=dict(metrics,achievements=achievements)
    return dict(movies=rows,rankings=rankings,producers=producers)

def reputation(previous, quality, fulfilled, alpha=.1):
    if not all(0<=v<=1 for v in (previous,quality,fulfilled,alpha)): raise ValueError("Invalid reputation input")
    return (1-alpha)*previous+alpha*(.7*quality+.3*fulfilled)

class Tests(unittest.TestCase):
    def test_inflation(self):
        a=dict(id="a",year=1,gross=100,cost=40,receipts=80,industry="T",producer="P")
        b=dict(a,id="b",year=2,gross=150)
        r=records([a,b],{1:100,2:200},1,{"first":("movies",1)})
        self.assertEqual(r["rankings"]["T"]["real_gross"],["a","b"])
        self.assertEqual(r["producers"]["P"]["achievements"],["first"])
    def test_reputation(self):
        self.assertGreater(reputation(.5,.9,1),.5)
if __name__=="__main__":
    unittest.main()
