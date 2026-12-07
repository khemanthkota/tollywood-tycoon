"""Synthetic accounting stress test, not a calibrated gameplay forecast."""
from annual_close import ClosingLedger
from accounting_events import record,pay_tax
from decimal import Decimal as D
import random

def simulate(seed,years=50):
    rng=random.Random(seed)
    l=ClosingLedger()
    record(l,"capital",1,"capital",1000)
    for y in range(1,years+1):
        if y>1: pay_tax(l,y-1,y)
        cash=l.report(y)["cash"]
        if cash<=0: return {"years":y-1,"distress":True}
        budget=max(1,int(cash*D(".35")))
        record(l,f"{y}:cost",y,"production_cost",budget)
        revenue=max(1,int(budget*rng.uniform(.3,2.5)))
        record(l,f"{y}:revenue",y,"movie_income",revenue)
        record(l,f"{y}:payroll",y,"salary",max(1,budget//10))
        r=l.close(y)
        assert r["assets"]-r["liabilities"]==r["net_worth"]
        assert r["opening_cash"]+sum(r["cash_flow"].values())==r["cash"]
        assert r["revenue"]-r["expenses"]-r["tax"]==r["net_profit"]
        if y>1:
            assert r["net_worth"]-l.report(y-1)["net_worth"]==r["net_profit"]
    return {"years":years,"distress":False,"net_worth":str(l.report(years)["net_worth"])}

if __name__=="__main__":
    results=[simulate(i) for i in range(1000)]
    print({"careers":len(results),"distressed":sum(r["distress"] for r in results),"completed":sum(not r["distress"] for r in results)})
