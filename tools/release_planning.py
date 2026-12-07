"""Reference release planner. Demand and competitor strengths supplied by game calendar."""
import unittest

def release_options(ready_day, planned_day, demand_by_day, competitors, marketing, horizon=60):
    if horizon<0: raise ValueError("Invalid horizon")
    results=[]
    for day in range(max(ready_day,planned_day),max(ready_day,planned_day)+horizon+1):
        demand=demand_by_day.get(day,1.0)
        if demand<0: raise ValueError("Invalid demand")
        pressure=sum(strength*max(0,1-abs(day-date)/7) for date,strength in competitors)
        shift=day-planned_day
        extra=0
        actions=[]
        for campaign in marketing:
            if campaign["locked"]:
                if shift: extra+=campaign["rebooking_cost"]
                actions.append(dict(campaign,requires_rebooking=bool(shift)))
            else:
                actions.append(dict(campaign,day=campaign["day"]+shift))
        results.append(dict(day=day,demand=demand,competition=pressure,
                            opportunity=demand/(1+pressure),marketing_cost=extra,
                            marketing=actions,delay=shift))
    return sorted(results,key=lambda x:(-x["opportunity"],x["marketing_cost"],x["delay"]))

class Tests(unittest.TestCase):
    def test_festival(self):
        self.assertEqual(release_options(10,10,{12:2},[],[],3)[0]["day"],12)
    def test_competition(self):
        self.assertEqual(release_options(10,10,{},[(10,1)],[],7)[0]["day"],17)
    def test_delay(self):
        r=release_options(12,10,{},[],[dict(day=8,locked=True,rebooking_cost=5)],0)[0]
        self.assertEqual((r["day"],r["marketing_cost"]),(12,5))
if __name__=="__main__":
    unittest.main()
