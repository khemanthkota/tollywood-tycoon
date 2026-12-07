"""Reference scheduler: incident delays on a stage overlap only when explicitly grouped."""
from incident_decisions import resolve
import unittest

def settle_stage(incidents):
    seen=set()
    delays={}
    cost=loss=0
    blocked=[]
    for item in incidents:
        key=item["id"]
        if key in seen: raise ValueError("Duplicate incident")
        seen.add(key)
        result=resolve(item["importance"],item["safety"],item["option"])
        if not result["allowed"]:
            blocked.append(key)
            continue
        cost+=result["extra_cost"]
        loss+=result["quality_loss"]
        group=item.get("parallel_group",key)
        delays[group]=max(delays.get(group,0),result["delay_days"])
    return dict(cost=cost,delay_days=sum(delays.values()),quality_loss=min(1,loss),
                blocked=blocked,production_paused=bool(blocked))

def conflicts(bookings):
    """Bookings: (resource ID, movie ID, start day, exclusive end day)."""
    found=[]
    for i,(r,m,s,e) in enumerate(bookings):
        if e<=s: raise ValueError("Invalid booking")
        for rr,mm,ss,ee in bookings[:i]:
            if r==rr and m!=mm and max(s,ss)<min(e,ee):
                found.append((r,mm,m,max(s,ss),min(e,ee)))
    return found

class Tests(unittest.TestCase):
    def test_parallel(self):
        from incident_decisions import Option
        a=dict(id="a",importance=.5,safety=False,option=Option(10,3,.1),parallel_group="repair")
        b=dict(a,id="b",option=Option(20,5,.1))
        result=settle_stage([a,b])
        self.assertEqual(result["delay_days"],5)
        self.assertEqual(result["cost"],30)
    def test_conflict(self):
        self.assertEqual(len(conflicts([("camera","a",1,5),("camera","b",4,7)])),1)
        self.assertEqual(conflicts([("camera","a",1,5),("camera","b",5,7)]),[])
if __name__=="__main__":
    unittest.main()
