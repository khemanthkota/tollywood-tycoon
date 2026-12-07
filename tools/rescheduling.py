"""Reference scheduler using exclusive end dates."""
from decimal import Decimal
import unittest

def suggest(bookings, movie, resources, start, duration, horizon=90):
    if duration<=0 or horizon<0 or not resources:
        raise ValueError("Invalid scheduling request")
    if any(e<=s for r,m,s,e in bookings):
        raise ValueError("Invalid booking")
    for day in range(start,start+horizon+1):
        if not any(r in resources and m!=movie and max(s,day)<min(e,day+duration) for r,m,s,e in bookings):
            return {"start":day,"end":day+duration,"delay":day-start}
    return None

def alternatives(bookings,movie,candidates,start,duration,horizon=90):
    results=[]
    for resource in candidates:
        slot=suggest(bookings,movie,{resource},start,duration,horizon)
        if slot is not None:
            results.append(dict(slot,resource=resource))
    return sorted(results,key=lambda x:(x["delay"],x["resource"]))

def delay_cost(days,daily_overhead,extension_fees=0):
    values=[Decimal(str(x)) for x in (days,daily_overhead,extension_fees)]
    if any(not x.is_finite() or x<0 for x in values):
        raise ValueError("Invalid cost")
    return values[0]*values[1]+values[2]

class Tests(unittest.TestCase):
    def test_schedule(self):
        b=[("actor","other",2,5),("camera","other",5,7)]
        self.assertEqual(suggest(b,"mine",{"actor","camera"},2,2)["start"],7)
    def test_alternative(self):
        self.assertEqual(alternatives([("a","other",1,5)],"mine",["a","b"],1,2)[0]["resource"],"b")
    def test_cost(self):
        self.assertEqual(delay_cost(3,10,5),35)
if __name__=="__main__":
    unittest.main()
