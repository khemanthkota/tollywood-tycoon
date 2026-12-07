"""Synthetic growth scenario; amounts in lakh INR."""
from annual_close import ClosingLedger
from accounting_events import record,pay_tax
from decimal import Decimal as D
import random

def simulate(seed,years=50):
    rng=random.Random(seed)
    l=ClosingLedger()
    record(l,"capital",1,"capital",1000)
    movies=0
    for y in range(1,years+1):
        if y>1: pay_tax(l,y-1,y)
        cash=l.report(y)["cash"]
        if cash<100: return movies,True,l.report(y)["net_worth"]
        cap=2 if movies<4 else 4 if movies<12 else 8 if movies<30 else 15 if movies<70 else 30
        budget=min(1500,max(100,int(cash*.25) if isinstance(cash,float) else int(cash*D(".25"))))
        count=min(cap,int(cash*D(".65")//budget),rng.randint(max(1,cap//2),cap))
        if count==0: return movies,True,l.report(y)["net_worth"]
        for i in range(count):
            record(l,f"{y}:{i}:cost",y,"production_cost",budget)
        for i in range(count):
            revenue=max(1,int(budget*rng.uniform(.15,2.7)))
            record(l,f"{y}:{i}:income",y,"movie_income",revenue)
        movies+=count
        record(l,f"{y}:payroll",y,"salary",max(1,count*budget//10))
        r=l.close(y)
        assert r["opening_cash"]+sum(r["cash_flow"].values())==r["cash"]
        assert r["revenue"]-r["expenses"]-r["tax"]==r["net_profit"]
        if y>1: assert r["net_worth"]-l.report(y-1)["net_worth"]==r["net_profit"]
    return movies,False,l.report(years)["net_worth"]

if __name__=="__main__":
    from statistics import median
    results=[simulate(i) for i in range(1000)]
    print({"careers":len(results),"movies":sum(r[0] for r in results),"median_movies":median(r[0] for r in results),"distressed":sum(r[1] for r in results),"median_net_worth_lakh":str(median(r[2] for r in results))})
